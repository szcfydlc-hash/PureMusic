package com.puremusic.player.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.puremusic.player.data.model.Album
import com.puremusic.player.data.model.AudioTechSpec
import com.puremusic.player.data.model.LyricLine
import com.puremusic.player.data.model.PlayerUiState
import com.puremusic.player.data.model.Song
import com.puremusic.player.data.model.SpectrumStyle
import com.puremusic.player.service.AudioSpectrumBus
import com.puremusic.player.ui.theme.LocalHapticEnabled
import com.puremusic.player.ui.theme.ModularThemeSpec
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private fun Modifier.modularInsetRecess(
    cornerRadius: Dp = 10.dp,
    topShadowAlpha: Float = 0.28f,
    sideShadowAlpha: Float = 0.14f,
    bottomChamferAlpha: Float = 0.40f,
): Modifier = drawWithContent {
    drawContent()
    val r = cornerRadius.toPx()
    val topDepth = (size.height * 0.22f).coerceIn(6.dp.toPx(), 20.dp.toPx())
    val bottomDepth = (size.height * 0.16f).coerceIn(4.dp.toPx(), 14.dp.toPx())

    drawRoundRect(
        brush = Brush.verticalGradient(
            0.0f to Color.Black.copy(alpha = topShadowAlpha),
            1.0f to Color.Transparent,
            startY = 0f,
            endY = topDepth,
        ),
        cornerRadius = CornerRadius(r, r),
    )
    drawRoundRect(
        brush = Brush.verticalGradient(
            0.0f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = topShadowAlpha * 0.55f),
            startY = size.height - bottomDepth,
            endY = size.height,
        ),
        cornerRadius = CornerRadius(r, r),
    )
    drawRoundRect(
        brush = Brush.horizontalGradient(
            0.0f to Color.Black.copy(alpha = sideShadowAlpha),
            0.08f to Color.Transparent,
            0.92f to Color.Transparent,
            1.0f to Color.Black.copy(alpha = sideShadowAlpha),
            startX = 0f,
            endX = size.width,
        ),
        cornerRadius = CornerRadius(r, r),
    )
    drawLine(
        color = Color.White.copy(alpha = bottomChamferAlpha),
        start = Offset(r * 0.5f, size.height - 0.8.dp.toPx()),
        end = Offset(size.width - r * 0.5f, size.height - 0.8.dp.toPx()),
        strokeWidth = 1.dp.toPx(),
    )
}

// Precomputed deterministic normalized grain coordinates (x, y, polarity) for bead-blasted aluminum texture
private val BeadBlastedGrainSamples: FloatArray = FloatArray(320 * 3) { idx ->
    val seed = (idx + 1) * 12.9898
    val raw = sin(seed) * 43758.5453
    val frac = (raw - kotlin.math.floor(raw)).toFloat()
    frac.coerceIn(0f, 1f)
}

private fun Modifier.modularBrushedMetal(spec: ModularThemeSpec): Modifier = drawBehind {
    val lightGrain = Color.White.copy(alpha = if (spec.isDark) 0.032f else 0.055f)
    val darkGrain = Color.Black.copy(alpha = if (spec.isDark) 0.065f else 0.026f)
    val dotR = 0.72.dp.toPx()
    var i = 0
    while (i + 2 < BeadBlastedGrainSamples.size) {
        val x = BeadBlastedGrainSamples[i] * size.width
        val y = BeadBlastedGrainSamples[i + 1] * size.height
        val bright = BeadBlastedGrainSamples[i + 2] > 0.5f
        drawCircle(
            color = if (bright) lightGrain else darkGrain,
            radius = dotR,
            center = Offset(x, y),
        )
        i += 3
    }
    drawLine(
        color = if (spec.isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.74f),
        start = Offset(0f, 0.75.dp.toPx()),
        end = Offset(size.width, 0.75.dp.toPx()),
        strokeWidth = 1.dp.toPx(),
    )
}

@Composable
fun ModularScrew(
    spec: ModularThemeSpec,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(8.5.dp)) {
        val r = size.minDimension / 2f
        drawCircle(
            color = spec.etchLight.copy(alpha = if (spec.isDark) 0.14f else 0.75f),
            radius = r,
            center = center + Offset(0f, 0.65.dp.toPx()),
        )
        drawCircle(
            color = spec.etchDark.copy(alpha = if (spec.isDark) 0.72f else 0.28f),
            radius = r,
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(spec.capTop, spec.capBot, spec.recess),
                center = Offset(size.width * 0.34f, size.height * 0.32f),
                radius = r * 0.96f,
            ),
            radius = r * 0.84f,
        )
        val dx = r * 0.45f
        val dy = dx * 0.70f // ~35 deg countersunk slot
        drawLine(
            color = Color.Black.copy(alpha = if (spec.isDark) 0.68f else 0.34f),
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = 1.35f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun ModularEtchDivider(
    spec: ModularThemeSpec,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.85.dp)
                .background(spec.etchDark),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.85.dp)
                .background(spec.etchLight),
        )
    }
}

@Composable
fun ModularRecessedToggle(
    checked: Boolean,
    onToggle: () -> Unit,
    spec: ModularThemeSpec,
    modifier: Modifier = Modifier,
) {
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(180),
        label = "modToggle",
    )
    Box(
        modifier = modifier
            .width(48.dp)
            .height(26.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(spec.recess)
            .modularInsetRecess(
                cornerRadius = 999.dp,
                topShadowAlpha = 0.42f,
                sideShadowAlpha = 0.25f,
                bottomChamferAlpha = if (spec.isDark) 0.16f else 0.52f,
            )
            .clickable(onClick = onToggle)
            .padding(3.5.dp),
    ) {
        val offsetPx = with(LocalDensity.current) { (22.dp * thumbProgress).toPx() }
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetPx.roundToInt(), 0) }
                .size(19.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(
                    Brush.verticalGradient(
                        if (checked) listOf(spec.orangeHi, spec.orange, spec.orangeLo)
                        else listOf(spec.capTop, spec.capBot),
                    ),
                )
                .border(0.7.dp, Color.White.copy(alpha = if (spec.isDark) 0.25f else 0.65f), CircleShape),
        )
    }
}

@Composable
fun ModularRoundButton(
    onClick: () -> Unit,
    spec: ModularThemeSpec,
    size: Dp = 36.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "roundKeyPress",
    )
    val dishColors = if (spec.isDark) {
        listOf(Color(0xFF34312C), Color(0xFF24221E), Color(0xFF181614))
    } else {
        listOf(Color(0xFFF2EFE9), Color(0xFFDFDBD2), Color(0xFFCCC8BE))
    }

    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (isPressed) 1.dp.toPx() else 0f
            }
            .shadow(
                elevation = if (isPressed) 1.5.dp else if (spec.isDark) 6.dp else 4.5.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (spec.isDark) 0.65f else 0.24f),
                spotColor = Color.Black.copy(alpha = if (spec.isDark) 0.70f else 0.26f),
            )
            .clip(CircleShape)
            .drawBehind {
                // Concave dished metallic key cap (highlight offset toward 65%, 65%)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to dishColors[0],
                            0.58f to dishColors[1],
                            1.00f to dishColors[2],
                        ),
                        center = Offset(this.size.width * 0.64f, this.size.height * 0.64f),
                        radius = this.size.minDimension * 0.78f,
                    ),
                )
                // Upper inner bezel catchlight
                drawCircle(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = if (spec.isDark) 0.15f else 0.82f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = if (spec.isDark) 0.42f else 0.10f),
                    ),
                    radius = this.size.minDimension / 2f - 0.8.dp.toPx(),
                    style = Stroke(width = 1.1.dp.toPx()),
                )
            }
            .border(
                width = 0.75.dp,
                color = if (spec.isDark) Color.Black.copy(alpha = 0.68f) else spec.etchDark,
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
private fun ModularMicroKey(
    onClick: () -> Unit,
    spec: ModularThemeSpec,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 75),
        label = "microKeyPress",
    )
    val keyBrush = if (spec.isDark) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF3A3732), Color(0xFF24221F), Color(0xFF1A1816)),
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFF5F3EE), Color(0xFFDDD9D0), Color(0xFFCECAC0)),
        )
    }
    Box(
        modifier = Modifier
            .size(29.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (isPressed) 0.8.dp.toPx() else 0f
            }
            .shadow(
                elevation = if (isPressed) 1.dp else 3.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = if (spec.isDark) 0.55f else 0.18f),
                spotColor = Color.Black.copy(alpha = if (spec.isDark) 0.60f else 0.20f),
            )
            .clip(CircleShape)
            .background(keyBrush)
            .border(
                width = 0.65.dp,
                color = if (spec.isDark) Color.Black.copy(alpha = 0.62f) else spec.etchDark,
                shape = CircleShape,
            )
            .drawWithContent {
                drawContent()
                drawCircle(
                    brush = Brush.verticalGradient(
                        0.0f to spec.etchLight.copy(alpha = if (spec.isDark) 0.16f else 0.80f),
                        0.45f to Color.Transparent,
                    ),
                    radius = size.minDimension / 2f - 0.6.dp.toPx(),
                    style = Stroke(width = 0.8.dp.toPx()),
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun ModularOrangePillButton(
    label: String,
    onClick: () -> Unit,
    spec: ModularThemeSpec,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = 80),
        label = "orangePillPress",
    )
    Box(
        modifier = modifier
            .height(32.dp)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
                translationY = if (isPressed) 1.dp.toPx() else 0f
            }
            .shadow(
                elevation = if (isPressed) 2.dp else 6.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = spec.orangeLo.copy(alpha = 0.45f),
                spotColor = spec.orangeLo.copy(alpha = 0.52f),
            )
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.verticalGradient(listOf(spec.orangeHi, spec.orange, spec.orangeLo)))
            .border(0.8.dp, Color.Black.copy(alpha = 0.24f), RoundedCornerShape(999.dp))
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color(0xFFFFE0D2).copy(alpha = 0.45f),
                        0.42f to Color.Transparent,
                    ),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.0.sp,
            color = Color(0xFFFFF9F5),
        )
    }
}

@Composable
fun ModularRotaryKnob(
    spec: ModularThemeSpec,
    size: Dp = 36.dp,
    angleDegrees: Float = 0f,
    onClick: () -> Unit,
) {
    val animatedAngle by animateFloatAsState(
        targetValue = angleDegrees,
        animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "cncKnobAngle",
    )
    val wellSize = size + 8.dp
    // Recessed machined knob well + CNC turned metallic knob
    Box(
        modifier = Modifier
            .size(wellSize)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(spec.recess, spec.slotBot)))
            .modularInsetRecess(
                cornerRadius = 999.dp,
                topShadowAlpha = if (spec.isDark) 0.62f else 0.30f,
                sideShadowAlpha = if (spec.isDark) 0.28f else 0.14f,
                bottomChamferAlpha = if (spec.isDark) 0.10f else 0.72f,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = if (spec.isDark) 7.dp else 5.dp,
                    shape = CircleShape,
                    ambientColor = Color.Black.copy(alpha = 0.45f),
                    spotColor = Color.Black.copy(alpha = 0.48f),
                )
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        if (spec.isDark) {
                            listOf(
                                Color(0xFF2B2926), Color(0xFF5A564F), Color(0xFF1A1816),
                                Color(0xFF494540), Color(0xFF23211E), Color(0xFF54504A), Color(0xFF2B2926),
                            )
                        } else {
                            listOf(
                                Color(0xFFC7C3BA), Color(0xFFF7F5F0), Color(0xFFA4A097),
                                Color(0xFFEAE7E0), Color(0xFFB5B1A8), Color(0xFFF4F2EC), Color(0xFFC7C3BA),
                            )
                        },
                    ),
                )
                .border(
                    width = 0.85.dp,
                    color = Color.Black.copy(alpha = if (spec.isDark) 0.56f else 0.34f),
                    shape = CircleShape,
                )
                .drawWithContent {
                    drawContent()
                    drawCircle(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = if (spec.isDark) 0.26f else 0.55f),
                            0.42f to Color.Transparent,
                        ),
                        radius = this.size.minDimension / 2f - 0.9.dp.toPx(),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
                .rotate(animatedAngle),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(2.3.dp)
                    .height(9.dp)
                    .shadow(1.5.dp, RoundedCornerShape(1.5.dp))
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(Color(0xFFDC5D35)),
            )
        }
    }
}

@Composable
fun ModularLinearFader(
    positionMs: Long,
    durationMs: Long,
    onSeekTo: (Long) -> Unit,
    spec: ModularThemeSpec,
    modifier: Modifier = Modifier,
) {
    val safeDuration = durationMs.coerceAtLeast(1L)
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    val liveFraction = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val fraction = if (isDragging) dragFraction else liveFraction

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // 9-point symmetric Braun precision fader scale (0, 4, 8 major ticks)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            repeat(9) { idx ->
                val isMajor = idx % 4 == 0
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(if (isMajor) 7.dp else 4.5.dp)
                        .background(
                            if (isMajor) spec.ink2.copy(alpha = 0.58f)
                            else spec.ink3.copy(alpha = if (spec.isDark) 0.34f else 0.42f),
                        ),
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .pointerInput(safeDuration) {
                    detectTapGestures { offset ->
                        val f = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onSeekTo((f * safeDuration).toLong())
                    }
                }
                .pointerInput(safeDuration) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            dragFraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        },
                        onDragEnd = {
                            onSeekTo((dragFraction * safeDuration).toLong())
                            isDragging = false
                        },
                        onDragCancel = { isDragging = false },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            dragFraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        },
                    )
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            val trackW = maxWidth
            val capW = 19.dp
            val capOffsetX = (trackW - capW) * fraction

            // Machined recessed fader slot
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.verticalGradient(listOf(spec.recess, spec.slotBot)))
                    .modularInsetRecess(
                        cornerRadius = 999.dp,
                        topShadowAlpha = if (spec.isDark) 0.72f else 0.32f,
                        sideShadowAlpha = if (spec.isDark) 0.28f else 0.16f,
                        bottomChamferAlpha = if (spec.isDark) 0.10f else 0.76f,
                    ),
            )
            // Enamel orange milled groove fill
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.01f))
                    .height(7.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFFBC4F2B), Color(0xFFE06B44)),
                        ),
                    ),
            )

            // Tactile machined aluminum fader cap with single Braun-orange index bar
            Box(
                modifier = Modifier
                    .offset(x = capOffsetX)
                    .width(capW)
                    .height(22.dp)
                    .shadow(
                        elevation = if (isDragging) 7.dp else 5.dp,
                        shape = RoundedCornerShape(5.dp),
                        ambientColor = Color.Black.copy(alpha = 0.34f),
                        spotColor = Color.Black.copy(alpha = 0.38f),
                    )
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        Brush.linearGradient(
                            if (spec.isDark) listOf(Color(0xFF3A3732), Color(0xFF24221F), Color(0xFF1A1816))
                            else listOf(Color(0xFFF5F3EE), Color(0xFFDDD9D0), Color(0xFFCECAC0)),
                        ),
                    )
                    .border(
                        width = 0.8.dp,
                        color = if (spec.isDark) Color.Black.copy(alpha = 0.68f) else spec.etchDark,
                        shape = RoundedCornerShape(5.dp),
                    )
                    .drawWithContent {
                        drawContent()
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0.0f to spec.etchLight.copy(alpha = if (spec.isDark) 0.18f else 0.82f),
                                0.38f to Color.Transparent,
                            ),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                            style = Stroke(width = 0.9.dp.toPx()),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(2.2.dp)
                        .height(11.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(Color(0xFFDC5D35)),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration((fraction * safeDuration).toLong()),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                color = spec.ink2,
            )
            Text(
                text = formatDuration(safeDuration),
                fontFamily = FontFamily.Monospace,
                fontSize = 9.5.sp,
                color = spec.ink2,
            )
        }
    }
}

/**
 * Rotating pressed vinyl base (micro-grooves + center album cover zoomed 1.24x to prevent
 * white pillarbox edges on portrait local artwork + brushed spindle).
 */
@Composable
private fun GlossyVinylDiscBody(
    albumArtUri: android.net.Uri,
    contentDescription: String,
    discSize: Dp,
    showGrooves: Boolean = true,
) {
    Box(
        modifier = Modifier
            .size(discSize)
            .clip(CircleShape)
            .background(Color(0xFF0C0C0B)),
        contentAlignment = Alignment.Center,
    ) {
        if (showGrooves) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val rMax = size.minDimension / 2f
                var r = rMax * 0.39f
                while (r < rMax * 0.97f) {
                    val band = ((r / rMax * 16f).toInt() % 3 == 0)
                    drawCircle(
                        color = Color.White.copy(alpha = if (band) 0.085f else 0.032f),
                        radius = r,
                        style = Stroke(width = 0.85f),
                    )
                    r += 2.3.dp.toPx()
                }
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = rMax * 0.39f,
                    style = Stroke(width = 2.2.dp.toPx()),
                )
            }
        }
        // Center label = real Album Artwork scaled 1.24x inside CircleShape to crop white margins cleanly
        Box(
            modifier = Modifier
                .size(discSize * 0.36f)
                .clip(CircleShape)
                .background(Color(0xFF1A1A18))
                .border(1.5.dp, Color(0xFF141413), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            coil.compose.AsyncImage(
                model = albumArtUri,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.24f
                        scaleY = 1.24f
                    },
            )
            // Subtle inner pressing shadow ring
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(1.dp, Color.Black.copy(alpha = 0.25f), CircleShape),
            )
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .shadow(3.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFFF3F2EC), Color(0xFF6B6A64))))
                    .border(1.dp, Color(0xFF232321), CircleShape),
            )
        }
    }
}

/**
 * Fixed top-layer anisotropic dual 45° light reflection over spinning vinyl.
 */
@Composable
private fun VinylStaticSpecularOverlay(discSize: Dp) {
    Box(
        modifier = Modifier
            .size(discSize)
            .clip(CircleShape)
            .background(
                Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.05f to Color.White.copy(alpha = 0.22f),
                    0.12f to Color.White.copy(alpha = 0.04f),
                    0.18f to Color.Transparent,
                    0.48f to Color.Transparent,
                    0.55f to Color.White.copy(alpha = 0.20f),
                    0.62f to Color.White.copy(alpha = 0.04f),
                    0.68f to Color.Transparent,
                    1.00f to Color.Transparent,
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
    )
}

@Composable
fun ModularTurntablePlayerScreen(
    spec: ModularThemeSpec,
    song: Song,
    allSongs: List<Song>,
    albums: List<Album> = emptyList(),
    playerState: PlayerUiState,
    audioSpec: AudioTechSpec,
    lyrics: List<LyricLine> = emptyList(),
    adjustedPosMs: Long = playerState.positionMs,
    spectrumStyle: SpectrumStyle = SpectrumStyle.SILK_RIBBON,
    dynamicAccent: Color = spec.orange,
    isFavorite: Boolean,
    showVinylSpectrum: Boolean,
    autoMatchSpectrum: Boolean,
    vinylAngleDegrees: Float,
    onClose: () -> Unit,
    onSelectSong: (Song) -> Unit,
    onPlayAlbum: (Album) -> Unit = {},
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onToggleShowVinylSpectrum: () -> Unit,
    onToggleAutoMatchSpectrum: () -> Unit,
    onOpenVisualSheet: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenMoreMenu: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled = LocalHapticEnabled.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Build full-library album crate (ALL albums with fallback to songs)
    val crateAlbums = remember(albums, allSongs, song) {
        if (albums.isNotEmpty()) albums
        else if (allSongs.isNotEmpty()) {
            allSongs.map { s ->
                Album(
                    id = s.id,
                    name = s.album.ifBlank { s.title },
                    artist = s.artist,
                    albumArtUri = s.albumArtUri,
                    songs = listOf(s),
                )
            }
        } else {
            listOf(
                Album(
                    id = song.id,
                    name = song.album.ifBlank { song.title },
                    artist = song.artist,
                    albumArtUri = song.albumArtUri,
                    songs = listOf(song),
                ),
            )
        }
    }

    val initialCrateIdx = remember(crateAlbums.size) {
        crateAlbums.indexOfFirst { alb -> alb.songs.any { it.id == song.id } || alb.id == song.albumId }
            .coerceAtLeast(0)
    }
    val bayListState = rememberLazyListState(initialFirstVisibleItemIndex = initialCrateIdx)
    val baySnapFling = rememberSnapFlingBehavior(lazyListState = bayListState)
    val bayContext = LocalContext.current
    val centeredBayIdx by remember(bayListState, crateAlbums.size) {
        derivedStateOf {
            val layoutInfo = bayListState.layoutInfo
            val visible = layoutInfo.visibleItemsInfo
            if (visible.isEmpty()) {
                initialCrateIdx.coerceIn(0, (crateAlbums.size - 1).coerceAtLeast(0))
            } else {
                val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
                visible.minByOrNull { item ->
                    abs((item.offset + item.size / 2) - viewportCenter)
                }?.index?.coerceIn(0, (crateAlbums.size - 1).coerceAtLeast(0)) ?: 0
            }
        }
    }
    var isMountingDisc by remember { mutableStateOf(false) }
    var mountingStage by remember { mutableIntStateOf(0) } // 0=idle, 1=retreating+pulling, 2=flying behind deck
    var mountingAlbum by remember { mutableStateOf<Album?>(null) }
    var showAlbumCrateDrawer by remember { mutableStateOf(false) }

    val flyProgress = remember { Animatable(0f) }
    val retreatProgress = remember { Animatable(0f) }
    val snapScale = remember { Animatable(1f) }
    val lockHaloProgress = remember { Animatable(0f) }

    var rootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var platterCenter by remember { mutableStateOf(Offset.Zero) }
    var platterWidthPx by remember { mutableFloatStateOf(400f) }
    var bayCenter by remember { mutableStateOf(Offset.Zero) }

    val tonearmAngle by animateFloatAsState(
        targetValue = if (playerState.isPlaying && !isMountingDisc) 23f else 3f,
        animationSpec = tween(durationMillis = 480, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
        label = "tonearmDrop",
    )

    val spectrumGain by animateFloatAsState(
        targetValue = if (playerState.isPlaying && !isMountingDisc) 1f else 0.08f,
        animationSpec = tween(durationMillis = 380),
        label = "spectrumBloom",
    )

    fun triggerMount(targetAlbum: Album) {
        if (isMountingDisc) return
        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        isMountingDisc = true
        mountingAlbum = targetAlbum
        scope.launch {
            // Stage 1: old disc retreats smoothly downward under control deck slit; sleeve recoils
            mountingStage = 1
            retreatProgress.snapTo(0f)
            retreatProgress.animateTo(1f, animationSpec = tween(170))

            // Stage 2: new vinyl glides behind control deck (zIndex 15 < 30) to platter
            mountingStage = 2
            flyProgress.snapTo(0f)
            flyProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 680, easing = CubicBezierEasing(0.16f, 1f, 0.30f, 1f)),
            )

            // Stage 3: magnetic lock bounce + halo ring
            mountingStage = 0
            isMountingDisc = false
            mountingAlbum = null
            retreatProgress.snapTo(0f)

            if (targetAlbum.songs.any { it.id == song.id } && targetAlbum.songs.size == 1) {
                if (!playerState.isPlaying) onTogglePlayPause()
            } else if (albums.isNotEmpty()) {
                onPlayAlbum(targetAlbum)
            } else {
                targetAlbum.songs.firstOrNull()?.let(onSelectSong)
            }

            launch {
                snapScale.snapTo(1.034f)
                snapScale.animateTo(1f, animationSpec = tween(240, easing = CubicBezierEasing(0.22f, 1.4f, 0.36f, 1f)))
            }
            launch {
                lockHaloProgress.snapTo(0.01f)
                lockHaloProgress.animateTo(1f, animationSpec = tween(480))
                lockHaloProgress.snapTo(0f)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(spec.chassisHi, spec.chassis, spec.chassisLo),
                    start = Offset(0f, 0f),
                    end = Offset(720f, 1600f),
                ),
            )
            .modularBrushedMetal(spec)
            .onGloballyPositioned { coords ->
                rootTopLeft = coords.boundsInRoot().topLeft
            },
    ) {
        ModularScrew(spec, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(10.dp))
        ModularScrew(spec, Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(10.dp))
        ModularScrew(spec, Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(10.dp))
        ModularScrew(spec, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(10.dp))

        // Flying vinyl strictly UNDER control-deck (zIndex 15f < 30f), ABOVE platter/bay
        if (mountingStage == 2 && platterCenter != Offset.Zero && bayCenter != Offset.Zero) {
            val t = flyProgress.value
            val pullOffset = with(density) { 28.dp.toPx() }
            val start = bayCenter - rootTopLeft + Offset(pullOffset, -with(density) { 10.dp.toPx() })
            val end = platterCenter - rootTopLeft
            val ctrl = Offset(
                x = end.x + (start.x - end.x) * 0.16f,
                y = (start.y + end.y) * 0.50f,
            )
            val inv = 1f - t
            val cx = inv * inv * start.x + 2f * inv * t * ctrl.x + t * t * end.x
            val cy = inv * inv * start.y + 2f * inv * t * ctrl.y + t * t * end.y
            val startSize = with(density) { 94.dp.toPx() }
            val discSize = startSize + (platterWidthPx - startSize) * t
            val discDp = with(density) { discSize.toDp() }
            val flyAlb = mountingAlbum

            Box(
                modifier = Modifier
                    .zIndex(15f)
                    .offset { IntOffset((cx - discSize / 2f).roundToInt(), (cy - discSize / 2f).roundToInt()) }
                    .size(discDp)
                    .rotate(36f + t * 300f)
                    .shadow(18.dp, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                GlossyVinylDiscBody(
                    albumArtUri = flyAlb?.albumArtUri ?: song.albumArtUri,
                    contentDescription = flyAlb?.name ?: song.album,
                    discSize = discDp,
                    showGrooves = true,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // 1. Minimalist Top Bar (Edge-to-Edge Unibody)
            val rateKhz = if (audioSpec.sampleRateHz > 0) {
                val khz = audioSpec.sampleRateHz / 1000f
                if (khz % 1f == 0f) "${khz.toInt()}kHz" else "${String.format("%.1f", khz)}kHz"
            } else {
                ""
            }
            val topSpecText = buildList {
                add(audioSpec.format.ifBlank { if (audioSpec.isHiRes) "HI-RES" else "AUDIO" })
                if (rateKhz.isNotBlank()) add(rateKhz)
            }.joinToString(" · ")

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(20f)
                    .padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
            ) {
                ModularRoundButton(
                    onClick = onClose,
                    spec = spec,
                    size = 34.dp,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "返回",
                        tint = spec.ink,
                        modifier = Modifier.size(18.dp),
                    )
                }

                // Recessed Display Window Pill with glowing Braun-orange status LED
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Brush.verticalGradient(listOf(spec.recess, spec.slotBot)))
                        .modularInsetRecess(
                            cornerRadius = 999.dp,
                            topShadowAlpha = if (spec.isDark) 0.72f else 0.28f,
                            sideShadowAlpha = if (spec.isDark) 0.28f else 0.14f,
                            bottomChamferAlpha = if (spec.isDark) 0.10f else 0.78f,
                        )
                        .padding(horizontal = 13.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    val ledAlpha = if (playerState.isPlaying) 1f else 0.42f
                    Canvas(modifier = Modifier.size(7.dp)) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        if (playerState.isPlaying) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(spec.ledGlow.copy(alpha = 0.65f), Color.Transparent),
                                    center = c,
                                    radius = size.minDimension * 0.95f,
                                ),
                                radius = size.minDimension * 0.95f,
                                center = c,
                            )
                        }
                        drawCircle(
                            color = spec.ledGlow.copy(alpha = ledAlpha),
                            radius = 2.75.dp.toPx(),
                            center = c,
                        )
                        drawCircle(
                            color = Color(0xFFFFEBDC).copy(alpha = 0.78f * ledAlpha),
                            radius = 0.9.dp.toPx(),
                            center = c + Offset(-0.6.dp.toPx(), -0.6.dp.toPx()),
                        )
                    }
                    Text(
                        text = topSpecText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        letterSpacing = 0.9.sp,
                        color = spec.ink2,
                        maxLines = 1,
                    )
                }

                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    ModularRoundButton(
                        onClick = onOpenMoreMenu,
                        spec = spec,
                        size = 34.dp,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "更多",
                            tint = spec.ink,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Edge-to-Edge Unibody Layout (Portrait vertical / Landscape-Tablet dual-column console)
            val seamDarkColor = if (spec.isDark) Color.Black.copy(alpha = 0.72f) else Color(0x241D1C1A)
            val seamHighlight = if (spec.isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.78f)
            val config = LocalConfiguration.current
            val isWideLandscape = config.screenWidthDp > config.screenHeightDp || config.screenWidthDp >= 600

            val platterStage: @Composable (Modifier) -> Unit = { stageModifier ->
                BoxWithConstraints(
                    modifier = stageModifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .zIndex(5f),
                    contentAlignment = Alignment.Center,
                ) {
                    val boxMaxWidth = maxWidth
                    val boxMaxHeight = maxHeight
                    val discDp = (minOf(boxMaxWidth, boxMaxHeight) * 0.62f).coerceIn(148.dp, 212.dp)
                    val wellRecessDp = (minOf(boxMaxWidth, boxMaxHeight) * 0.94f).coerceIn(discDp + 44.dp, 286.dp)
                    val discPx = with(density) { discDp.toPx() }
                    platterWidthPx = discPx

                        // Circular Recessed Platter Well + Machined Flange Ring
                        Canvas(
                            modifier = Modifier
                                .size(wellRecessDp)
                                .align(Alignment.Center),
                        ) {
                            val rWell = size.minDimension / 2f
                            // Subtle concave dish interior shadow (top-left depth, bottom-right catchlight)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Transparent,
                                        0.78f to Color.Transparent,
                                        0.94f to Color.Black.copy(alpha = if (spec.isDark) 0.34f else 0.085f),
                                        1.00f to Color.Black.copy(alpha = if (spec.isDark) 0.62f else 0.145f),
                                    ),
                                    center = center + Offset(rWell * 0.06f, rWell * 0.08f),
                                    radius = rWell * 1.04f,
                                ),
                                radius = rWell,
                                center = center,
                            )
                            // Bottom-right rim catchlight arc
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = if (spec.isDark) 0.56f else 0.14f),
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (spec.isDark) 0.08f else 0.86f),
                                    ),
                                    start = Offset(0f, 0f),
                                    end = Offset(size.width, size.height),
                                ),
                                radius = rWell - 0.8.dp.toPx(),
                                center = center,
                                style = Stroke(width = 1.6.dp.toPx()),
                            )
                            // Subtle metallic platter flange ring outside vinyl
                            val flangeR = (discPx / 2f) + 6.5.dp.toPx()
                            if (flangeR < rWell - 4.dp.toPx()) {
                                drawCircle(
                                    color = if (spec.isDark) Color.White.copy(alpha = 0.12f) else Color(0x291D1C1A),
                                    radius = flangeR,
                                    center = center,
                                    style = Stroke(width = 1.3.dp.toPx()),
                                )
                            }
                        }

                // Precision acoustic 4-style radial spectrum (matches dual-deck v4 mockup)
                if (showVinylSpectrum) {
                    val liveBands = remember { FloatArray(AudioSpectrumBus.BAND_COUNT) }
                    var timeSec by remember { mutableFloatStateOf(0f) }
                    var tick by remember { mutableIntStateOf(0) }
                    LaunchedEffect(playerState.isPlaying, spectrumStyle) {
                        var lastNanos = 0L
                        while (isActive) {
                            withFrameNanos { now ->
                                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                                lastNanos = now
                                val src = AudioSpectrumBus.bands.value
                                val n = minOf(src.size, liveBands.size)
                                for (k in 0 until n) {
                                    liveBands[k] = src[k]
                                }
                                if (playerState.isPlaying) {
                                    timeSec += dt
                                }
                                tick++
                            }
                        }
                    }
                    val accentLuma = 0.299f * dynamicAccent.red + 0.587f * dynamicAccent.green + 0.114f * dynamicAccent.blue
                    val spectrumAccent = when {
                        !spec.isDark -> toLightMineralAccent(dynamicAccent)
                        spec.isDark && accentLuma < 0.36f -> androidx.compose.ui.graphics.lerp(dynamicAccent, Color(0xFFEFECE6), 0.42f)
                        else -> dynamicAccent
                    }
                    if (spectrumStyle == SpectrumStyle.SILK_RIBBON) {
                        @Suppress("UNUSED_EXPRESSION")
                        tick
                        val (audioLevel, highFreqEnergy) = computeSeismographAudioLevels(
                            bands = liveBands,
                            isPlaying = playerState.isPlaying,
                            gain = spectrumGain,
                        )
                        VinylSeismographSpectrum(
                            audioLevel = audioLevel,
                            highFreqEnergy = highFreqEnergy,
                            isPlaying = playerState.isPlaying,
                            isDarkTheme = spec.isDark,
                            vinylRadiusPx = discPx / 2f,
                            accentColor = spectrumAccent,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (spectrumStyle == SpectrumStyle.INK_MOUNTAIN) {
                        @Suppress("UNUSED_EXPRESSION")
                        tick
                        VinylHorologyVernierSpectrum(
                            bands = liveBands,
                            beatEnergy = AudioSpectrumBus.beatEnergy.value,
                            isPlaying = playerState.isPlaying,
                            isDarkTheme = spec.isDark,
                            vinylRadiusPx = discPx / 2f,
                            gain = spectrumGain,
                            accentColor = spectrumAccent,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            @Suppress("UNUSED_EXPRESSION")
                            tick
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawPrecisionAcousticSpectrum(
                                style = spectrumStyle,
                                center = Offset(cx, cy),
                                discRadiusPx = discPx / 2f,
                                bands = liveBands,
                                isPlaying = playerState.isPlaying,
                                timeSec = timeSec,
                                inkColor = spec.ink,
                                accentColor = spectrumAccent,
                                isDark = spec.isDark,
                                gain = spectrumGain,
                            )
                        }
                    }
                }

                // Lock halo ring pulse when new disc snaps into platter
                if (lockHaloProgress.value > 0f) {
                    val hp = lockHaloProgress.value
                    Box(
                        modifier = Modifier
                            .size(discDp + 10.dp)
                            .graphicsLayer {
                                scaleX = 0.94f + hp * 0.20f
                                scaleY = 0.94f + hp * 0.20f
                                alpha = (1f - hp) * 0.75f
                            }
                            .border(1.5.dp, spec.ink2, CircleShape),
                    )
                }

                // Machined Aluminum Platter Ring + Active Glossy Vinyl Disc
                Box(
                    modifier = Modifier
                        .size(discDp + 8.dp)
                        .graphicsLayer {
                            scaleX = snapScale.value
                            scaleY = snapScale.value
                        }
                        .shadow(16.dp, CircleShape)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                if (spec.isDark) {
                                    listOf(
                                        Color(0xFF3A3A36), Color(0xFF8A8A82), Color(0xFF2B2B28),
                                        Color(0xFF75756E), Color(0xFF32322F), Color(0xFF8A8A82), Color(0xFF3A3A36),
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF9B9B94), Color(0xFFEFEFEA), Color(0xFF7D7D77),
                                        Color(0xFFE5E5DF), Color(0xFF8A8A83), Color(0xFFEFEFEA), Color(0xFF9B9B94),
                                    )
                                },
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val discVisible = mountingStage != 2
                    val retreatY = if (mountingStage == 1) with(density) { (150.dp * retreatProgress.value).toPx() } else 0f
                    val retreatScale = if (mountingStage == 1) 1f - 0.24f * retreatProgress.value else 1f
                    val retreatAlpha = if (mountingStage == 1) 1f - 0.85f * retreatProgress.value else if (discVisible) 1f else 0f

                    Box(
                        modifier = Modifier
                            .size(discDp)
                            .onGloballyPositioned { coords ->
                                val b = coords.boundsInRoot()
                                platterCenter = Offset(b.center.x, b.center.y)
                            }
                            .graphicsLayer {
                                translationY = retreatY
                                scaleX = retreatScale
                                scaleY = retreatScale
                                alpha = retreatAlpha
                                rotationZ = vinylAngleDegrees
                            },
                    ) {
                        GlossyVinylDiscBody(
                            albumArtUri = song.albumArtUri,
                            contentDescription = song.album,
                            discSize = discDp,
                            showGrooves = true,
                        )
                    }
                    // Fixed 45° anisotropic light cones stay stationary while vinyl rotates underneath
                    if (discVisible && mountingStage != 1) {
                        VinylStaticSpecularOverlay(discSize = discDp)
                    }
                }

                // Precision Gimbal Tonearm with Counterweight + Cast Shadow (strictly above spectrum dial ring)
                Canvas(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(12f)
                        .padding(top = 10.dp, end = 16.dp)
                        .size(width = 104.dp, height = 196.dp),
                ) {
                    val pivot = Offset(size.width - 26.dp.toPx(), 32.dp.toPx())
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.35f),
                        radius = 24.dp.toPx(),
                        center = pivot + Offset(0f, 3.dp.toPx()),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF4C4C47), Color(0xFF141413)),
                            center = pivot,
                            radius = 23.dp.toPx(),
                        ),
                        radius = 23.dp.toPx(),
                        center = pivot,
                    )
                    rotate(degrees = tonearmAngle, pivot = pivot) {
                        val armLen = 132.dp.toPx()
                        drawLine(
                            color = Color.Black.copy(alpha = 0.28f),
                            start = pivot + Offset(-5.dp.toPx(), -18.dp.toPx()),
                            end = pivot + Offset(-5.dp.toPx(), armLen + 8.dp.toPx()),
                            strokeWidth = 6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFF6A6A64), Color(0xFFE4E4DE), Color(0xFF565651)),
                                startX = pivot.x - 6.dp.toPx(),
                                endX = pivot.x + 6.dp.toPx(),
                            ),
                            topLeft = pivot + Offset(-6.dp.toPx(), -26.dp.toPx()),
                            size = Size(12.dp.toPx(), 16.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFF7D7D77), Color(0xFFFAFAFA), Color(0xFF666661)),
                                startX = pivot.x - 3.dp.toPx(),
                                endX = pivot.x + 3.dp.toPx(),
                            ),
                            start = pivot + Offset(0f, -10.dp.toPx()),
                            end = pivot + Offset(0f, armLen),
                            strokeWidth = 5.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawCircle(
                            brush = Brush.sweepGradient(
                                listOf(Color(0xFF787872), Color(0xFFF3F3EE), Color(0xFF6B6B66), Color(0xFFEAEAE4)),
                                center = pivot,
                            ),
                            radius = 10.dp.toPx(),
                            center = pivot,
                        )
                        rotate(degrees = -17f, pivot = pivot + Offset(0f, armLen)) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = listOf(Color(0xFFD2D2CC), Color(0xFF7A7A74)),
                                ),
                                topLeft = pivot + Offset(-7.5.dp.toPx(), armLen - 3.dp.toPx()),
                                size = Size(15.dp.toPx(), 23.dp.toPx()),
                                cornerRadius = CornerRadius(2.5.dp.toPx()),
                            )
                            drawLine(
                                color = spec.orange,
                                start = pivot + Offset(-2.dp.toPx(), armLen + 14.dp.toPx()),
                                end = pivot + Offset(3.dp.toPx(), armLen + 14.dp.toPx()),
                                strokeWidth = 2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                    }

            }

            // Seamless Inline 2-Line Synced Lyrics + Meta + CNC Seam + Controls
            val controlDeckSection: @Composable (Modifier) -> Unit = { deckModifier ->
                Column(
                    modifier = deckModifier,
                    verticalArrangement = if (isWideLandscape) Arrangement.Center else Arrangement.Bottom,
                ) {
                    val activeLyricIdx = remember(lyrics, adjustedPosMs) {
                        lyrics.indexOfLast { it.timeMs <= adjustedPosMs }
                    }
                    val currentLyricText = remember(lyrics, activeLyricIdx) {
                        if (lyrics.isEmpty()) ""
                        else if (activeLyricIdx >= 0) lyrics.getOrNull(activeLyricIdx)?.primaryText?.trim().orEmpty()
                        else lyrics.firstOrNull()?.primaryText?.trim().orEmpty()
                    }
                    val nextLyricText = remember(lyrics, activeLyricIdx) {
                        if (lyrics.isEmpty()) ""
                        else if (activeLyricIdx >= 0) lyrics.getOrNull(activeLyricIdx + 1)?.primaryText?.trim().orEmpty()
                        else lyrics.getOrNull(1)?.primaryText?.trim().orEmpty()
                    }
                    val lyricPrimaryColor = if (spec.isDark) spec.ink else Color(0xFF1E1D1B)
                    val lyricSecondaryColor = if (spec.isDark) spec.ink2 else Color(0xFF7E7A72)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onOpenLyrics,
                            )
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (lyrics.isEmpty()) {
                            Text(
                                text = "纯音乐 / 暂无歌词",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = lyricSecondaryColor.copy(alpha = 0.52f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            AnimatedContent(
                                targetState = Pair(currentLyricText, nextLyricText),
                                transitionSpec = {
                                    (slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(220)))
                                        .togetherWith(slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(180)))
                                },
                                label = "braunInlineLyrics",
                            ) { (curr, next) ->
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                                ) {
                                    Text(
                                        text = curr.ifBlank { "♪" },
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = lyricPrimaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    if (next.isNotBlank()) {
                                        Text(
                                            text = next,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = lyricSecondaryColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 18.dp, bottom = 12.dp, top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = song.title,
                                fontSize = 17.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.2.sp,
                                color = spec.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buildString {
                                    append(song.artist)
                                    if (song.album.isNotBlank() && !song.album.equals(song.title, ignoreCase = true)) {
                                        append(" · ")
                                        append(song.album)
                                    }
                                }.uppercase(),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                letterSpacing = 0.6.sp,
                                color = spec.ink2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            ModularMicroKey(
                                onClick = { onToggleFavorite(song) },
                                spec = spec,
                            ) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "收藏",
                                    tint = if (isFavorite) spec.orange else spec.ink2,
                                    modifier = Modifier.size(14.5.dp),
                                )
                            }
                            ModularMicroKey(
                                onClick = onOpenLyrics,
                                spec = spec,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lyrics,
                                    contentDescription = "歌词与样式",
                                    tint = spec.ink2,
                                    modifier = Modifier.size(14.5.dp),
                                )
                            }
                            ModularRotaryKnob(
                                spec = spec,
                                size = 36.dp,
                                angleDegrees = if (showVinylSpectrum) 32f else -45f,
                                onClick = onOpenVisualSheet,
                            )
                        }
                    }

                    // 100% Full-Width CNC Machined Groove Seam
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(seamDarkColor))
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(seamHighlight))
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(13.dp),
                    ) {
                        ModularLinearFader(
                            positionMs = playerState.positionMs,
                            durationMs = playerState.durationMs,
                            onSeekTo = onSeekTo,
                            spec = spec,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            ModularRoundButton(onClick = onToggleShuffle, spec = spec, size = 38.dp) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "随机播放",
                                    tint = if (playerState.shuffleEnabled) spec.orange else spec.ink,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            ModularRoundButton(onClick = onSkipPrevious, spec = spec, size = 38.dp) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "上一首",
                                    tint = spec.ink,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            ModularRoundButton(onClick = onTogglePlayPause, spec = spec, size = 46.dp) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = "播放/暂停",
                                    tint = spec.ink,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            ModularRoundButton(onClick = onSkipNext, spec = spec, size = 38.dp) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "下一首",
                                    tint = spec.ink,
                                    modifier = Modifier.size(17.dp),
                                )
                            }
                            ModularOrangePillButton(
                                label = "LOAD",
                                onClick = { showAlbumCrateDrawer = !showAlbumCrateDrawer },
                                spec = spec,
                            )
                        }
                    }
                }
            }

            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    platterStage(Modifier.fillMaxHeight().weight(1.05f))
                    Row(modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp)) {
                        Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(seamDarkColor))
                        Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(seamHighlight))
                    }
                    controlDeckSection(Modifier.fillMaxHeight().weight(1f))
                }
            } else {
                platterStage(Modifier.fillMaxWidth().weight(1f))
                controlDeckSection(Modifier.fillMaxWidth())
            }
        }

        // Tactile Machined Slide-Up Album Cartridge Drawer (triggered by LOAD)
        AnimatedVisibility(
            visible = showAlbumCrateDrawer,
            enter = fadeIn(animationSpec = tween(220)),
            exit = fadeOut(animationSpec = tween(180)),
            modifier = Modifier
                .fillMaxSize()
                .zIndex(40f),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { showAlbumCrateDrawer = false },
            )
        }

        AnimatedVisibility(
            visible = showAlbumCrateDrawer,
            enter = slideInVertically(
                initialOffsetY = { it },
                animationSpec = tween(durationMillis = 260, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
            ),
            exit = slideOutVertically(
                targetOffsetY = { it },
                animationSpec = tween(durationMillis = 210, easing = CubicBezierEasing(0.4f, 0f, 1f, 1f)),
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .zIndex(42f),
        ) {
            LaunchedEffect(song.id) {
                if (!bayListState.isScrollInProgress) {
                    val targetIdx = crateAlbums.indexOfFirst { alb ->
                        alb.songs.any { it.id == song.id } || alb.id == song.albumId
                    }
                    if (targetIdx >= 0 && targetIdx != centeredBayIdx) {
                        bayListState.animateScrollToItem(targetIdx)
                    }
                }
            }
            val drawerBrush = Brush.verticalGradient(listOf(spec.drawerTop, spec.drawerBot))
            val bayBrush = Brush.verticalGradient(listOf(spec.bayTop, spec.bayBot))
            val bayFadeColor = spec.bayTop
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(20.dp, RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(drawerBrush)
                    .modularBrushedMetal(spec)
                    .border(
                        width = 0.9.dp,
                        color = if (spec.isDark) Color.White.copy(alpha = 0.12f) else spec.etchLight,
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = true,
                    ) {}
                    .navigationBarsPadding()
                    .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
            ) {
                // Recessed milled drawer grip handle
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(spec.recess, spec.slotBot)))
                        .modularInsetRecess(
                            cornerRadius = 4.dp,
                            topShadowAlpha = if (spec.isDark) 0.72f else 0.30f,
                            sideShadowAlpha = 0.14f,
                            bottomChamferAlpha = if (spec.isDark) 0.12f else 0.75f,
                        ),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ALL ALBUMS · " + String.format("%02d / %02d", centeredBayIdx + 1, crateAlbums.size),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.8.sp,
                        color = spec.ink2,
                    )
                    // Tactile metallic queue pill button
                    Box(
                        modifier = Modifier
                            .shadow(3.dp, RoundedCornerShape(999.dp))
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                Brush.linearGradient(
                                    if (spec.isDark) listOf(Color(0xFF3A3732), Color(0xFF24221F), Color(0xFF1A1816))
                                    else listOf(Color(0xFFF5F3EE), Color(0xFFDDD9D0), Color(0xFFCECAC0)),
                                ),
                            )
                            .border(
                                width = 0.7.dp,
                                color = if (spec.isDark) Color.Black.copy(alpha = 0.65f) else spec.etchDark,
                                shape = RoundedCornerShape(999.dp),
                            )
                            .clickable {
                                showAlbumCrateDrawer = false
                                onOpenQueue()
                            }
                            .padding(horizontal = 11.dp, vertical = 4.5.dp),
                    ) {
                        Text(
                            text = "播放队列 ›",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = spec.orange,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Recessed Machined Album Cartridge Bay
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(106.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bayBrush)
                        .modularInsetRecess(
                            cornerRadius = 14.dp,
                            topShadowAlpha = if (spec.isDark) 0.70f else 0.24f,
                            sideShadowAlpha = if (spec.isDark) 0.26f else 0.12f,
                            bottomChamferAlpha = if (spec.isDark) 0.10f else 0.74f,
                        )
                        .onGloballyPositioned { coords ->
                            val b = coords.boundsInRoot()
                            bayCenter = Offset(b.center.x, b.center.y)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val bayMaxWidth = maxWidth
                    val bayMaxHeight = maxHeight
                    val coverDp = (bayMaxHeight - 24.dp).coerceIn(50.dp, 70.dp)
                    val peekDiscDp = coverDp * 0.84f
                    val slotWidth = coverDp + 18.dp
                    val sidePad = ((bayMaxWidth - slotWidth) / 2f).coerceAtLeast(0.dp)

                    LazyRow(
                        state = bayListState,
                        flingBehavior = baySnapFling,
                        contentPadding = PaddingValues(horizontal = sidePad),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(
                            items = crateAlbums,
                            key = { idx, alb -> "${alb.id}_$idx" },
                        ) { idx, bayAlbum ->
                            val isScrolling = bayListState.isScrollInProgress
                            val isCentered = !isScrolling && idx == centeredBayIdx
                            val isBeingMounted = isMountingDisc && mountingAlbum?.id == bayAlbum.id
                            val recoilX = if (isCentered && isBeingMounted && mountingStage == 1) -10f else 0f
                            val thumbRequest = remember(bayAlbum.albumArtUri) {
                                ImageRequest.Builder(bayContext)
                                    .data(bayAlbum.albumArtUri)
                                    .size(192, 192)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(false)
                                    .build()
                            }

                            Box(
                                modifier = Modifier
                                    .width(slotWidth)
                                    .graphicsLayer {
                                        translationX = recoilX
                                        alpha = if (idx == centeredBayIdx) 1f else 0.52f
                                    }
                                    .clickable {
                                        if (idx == centeredBayIdx) {
                                            showAlbumCrateDrawer = false
                                            triggerMount(bayAlbum)
                                        } else {
                                            scope.launch { bayListState.animateScrollToItem(idx) }
                                        }
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isCentered && (mountingStage != 2 || !isBeingMounted)) {
                                    val peekOffsetX = if (isBeingMounted && mountingStage == 1) coverDp * 0.42f else coverDp * 0.28f
                                    Box(
                                        modifier = Modifier
                                            .offset(x = peekOffsetX)
                                            .size(peekDiscDp)
                                            .shadow(6.dp, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        GlossyVinylDiscBody(
                                            albumArtUri = bayAlbum.albumArtUri,
                                            contentDescription = bayAlbum.name,
                                            discSize = peekDiscDp,
                                            showGrooves = true,
                                        )
                                        VinylStaticSpecularOverlay(discSize = peekDiscDp)
                                    }
                                }
                                coil.compose.AsyncImage(
                                    model = thumbRequest,
                                    contentDescription = bayAlbum.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(coverDp)
                                        .shadow(if (isCentered) 9.dp else 3.dp, RoundedCornerShape(4.dp))
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF282724)),
                                )
                            }
                        }
                    }

                    Canvas(modifier = Modifier.fillMaxSize().zIndex(50f)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val vfHalf = (coverDp + 14.dp).toPx() / 2f
                        val arm = 10.dp.toPx()
                        val strokeW = 1.1.dp.toPx()
                        val bracketColor = spec.orange.copy(alpha = 0.78f)
                        val left = cx - vfHalf
                        val right = cx + vfHalf
                        val top = cy - vfHalf
                        val bottom = cy + vfHalf

                        drawLine(bracketColor, Offset(left, top), Offset(left + arm, top), strokeW)
                        drawLine(bracketColor, Offset(left, top), Offset(left, top + arm), strokeW)
                        drawLine(bracketColor, Offset(right - arm, top), Offset(right, top), strokeW)
                        drawLine(bracketColor, Offset(right, top), Offset(right, top + arm), strokeW)
                        drawLine(bracketColor, Offset(left, bottom - arm), Offset(left, bottom), strokeW)
                        drawLine(bracketColor, Offset(left, bottom), Offset(left + arm, bottom), strokeW)
                        drawLine(bracketColor, Offset(right, bottom - arm), Offset(right, bottom), strokeW)
                        drawLine(bracketColor, Offset(right - arm, bottom), Offset(right, bottom), strokeW)

                        val tickLen = 5.dp.toPx()
                        drawLine(spec.orange, Offset(cx, top - tickLen * 0.5f), Offset(cx, top + tickLen * 0.5f), 1.4.dp.toPx(), StrokeCap.Round)
                        drawLine(spec.orange, Offset(cx, bottom - tickLen * 0.5f), Offset(cx, bottom + tickLen * 0.5f), 1.4.dp.toPx(), StrokeCap.Round)
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(26.dp)
                            .zIndex(45f)
                            .background(Brush.horizontalGradient(listOf(bayFadeColor, Color.Transparent))),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(26.dp)
                            .zIndex(45f)
                            .background(Brush.horizontalGradient(listOf(Color.Transparent, bayFadeColor))),
                    )
                }
                val focusedAlbum = crateAlbums.getOrNull(centeredBayIdx)
                if (focusedAlbum != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (focusedAlbum.artist.isNotBlank()) "${focusedAlbum.name} · ${focusedAlbum.artist}" else focusedAlbum.name,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = spec.ink2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    )
                }
            }
        }
    }
}

/**
 * Live 60fps mini spectrum thumbnail inside the Visual & Motion bottom sheet cards,
 * rendered with sumi-e ink brush strokes in light theme and soft silver ink in dark theme.
 */
@Composable
fun ModularMiniSpectrumPreview(
    style: SpectrumStyle,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos {
                phase += 0.032f
            }
            delay(16L)
        }
    }
    val rayColor = if (isDark) Color(0xFFEAE6DE) else Color(0xCC1C1B19)
    val accentOrange = if (isDark) Color(0xFFD5704C) else Color(0xFFC96846)
    val demoBands = remember {
        FloatArray(AudioSpectrumBus.BAND_COUNT) { idx ->
            0.35f + 0.55f * (0.5f + 0.5f * sin(idx * 0.42f).toDouble()).toFloat()
        }
    }

    Canvas(modifier = modifier.size(76.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val discR = 16.dp.toPx()

        drawPrecisionAcousticSpectrum(
            style = style,
            center = Offset(cx, cy),
            discRadiusPx = discR,
            bands = demoBands,
            isPlaying = true,
            timeSec = phase,
            inkColor = rayColor,
            accentColor = accentOrange,
            isDark = isDark,
        )

        // Mini black vinyl center
        drawCircle(color = Color(0xFF141413), radius = discR)
        drawCircle(color = accentOrange, radius = 5.5.dp.toPx())
        drawCircle(color = Color(0xFFEBEAE4), radius = 1.6.dp.toPx())
    }
}

@Composable
fun ModularMiniPlayerBar(
    spec: ModularThemeSpec,
    playerState: PlayerUiState,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val song = playerState.currentSong ?: return
    val progress = (playerState.positionMs.toFloat() / playerState.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val spinAngle = remember { Animatable(0f) }
    LaunchedEffect(playerState.isPlaying) {
        if (playerState.isPlaying) {
            while (isActive) {
                val start = spinAngle.value % 360f
                spinAngle.snapTo(start)
                spinAngle.animateTo(start + 360f, animationSpec = tween(14_000, easing = LinearEasing))
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, spec.chassis.copy(alpha = 0.92f), spec.chassis),
                ),
            )
            .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 2.dp),
    ) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .shadow(6.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(spec.deckTop, spec.deckBot)))
            .modularBrushedMetal(spec)
            .border(0.9.dp, if (spec.isDark) Color.Black.copy(alpha = 0.65f) else spec.etchDark, RoundedCornerShape(12.dp))
            .clickable(onClick = onOpenNowPlaying),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .rotate(spinAngle.value)
                    .clip(CircleShape)
                    .background(Color(0xFF141413))
                    .border(0.9.dp, Color.White.copy(alpha = 0.18f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                AlbumArtwork(
                    uri = song.albumArtUri,
                    contentDescription = song.album,
                    modifier = Modifier.size(13.dp),
                    cornerRadius = 999.dp,
                    iconSize = 8.dp,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = spec.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${song.artist} · ${formatDuration(playerState.positionMs)}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    color = spec.ink2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            ModularRoundButton(onClick = onTogglePlayPause, spec = spec, size = 34.dp) {
                Icon(
                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "播放/暂停",
                    tint = if (playerState.isPlaying) spec.orange else spec.ink,
                    modifier = Modifier.size(17.dp),
                )
            }
            ModularRoundButton(onClick = onSkipNext, spec = spec, size = 32.dp) {
                Icon(
                    imageVector = Icons.Rounded.SkipNext,
                    contentDescription = "下一首",
                    tint = spec.ink,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(progress.coerceAtLeast(0.01f))
                .height(2.dp)
                .background(spec.orange),
        )
    }
    }
}
