package com.puremusic.player.ui.screens

import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import android.app.Activity
import android.widget.Toast
import android.net.Uri
import android.view.WindowManager
import androidx.compose.runtime.DisposableEffect
import com.puremusic.player.data.model.AudioTechSpec
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.graphics.Path
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import com.puremusic.player.ui.theme.LocalAppFontWeightValue
import com.puremusic.player.ui.theme.LocalCustomFontVersion
import com.puremusic.player.ui.theme.resolveLyricFontFamily
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.puremusic.player.ui.theme.LocalHapticEnabled
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.puremusic.player.data.model.ImmersionLyricStyle
import com.puremusic.player.data.model.SpectrumStyle
import com.puremusic.player.data.model.LyricFontStyle
import com.puremusic.player.data.model.LyricLine
import com.puremusic.player.data.model.PlayerUiState
import com.puremusic.player.data.model.RepeatMode
import com.puremusic.player.data.model.Song
import com.puremusic.player.ui.components.AlbumArtwork
import com.puremusic.player.ui.components.formatCountdown
import com.puremusic.player.ui.components.formatDuration
import com.puremusic.player.ui.theme.DynamicColorExtractor
import com.puremusic.player.service.AudioSpectrumBus
import com.puremusic.player.ui.theme.DynamicSongPalette
import kotlinx.coroutines.isActive

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NowPlayingScreen(
    playerState: PlayerUiState,
    allSongs: List<Song>,
    lyrics: List<LyricLine>,
    lyricFontStyle: LyricFontStyle,
    liquidGlassEnabled: Boolean,
    isTabletLayout: Boolean,
    isFavorite: Boolean,
    sleepTimerRemainingMs: Long?,
    onClose: () -> Unit,
    onSelectSongFromWall: (Song) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    singleRepeatRemaining: Int = 0,
    onOpenRepeatCountDialog: () -> Unit = {},
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddToPlaylist: (Song) -> Unit,
    onOpenCoverSearch: (Song) -> Unit,
    onOpenLyricsSearch: (Song) -> Unit,
    isTranslatingLyrics: Boolean = false,
    onTranslateLyrics: () -> Unit = {},
    audioSpec: AudioTechSpec = AudioTechSpec(),
    lyricOffsetMs: Long = 0L,
    keepScreenOn: Boolean = false,
    carModeEnabled: Boolean = false,
    onToggleCarMode: (Boolean) -> Unit = {},
    immersionStyle: ImmersionLyricStyle = ImmersionLyricStyle.VINYL_STUDY,
    onSelectImmersionStyle: (ImmersionLyricStyle) -> Unit = {},
    spectrumStyle: SpectrumStyle = SpectrumStyle.SILK_RIBBON,
    onSelectSpectrumStyle: (SpectrumStyle) -> Unit = {},
    showPosterWall: Boolean = true,
    onToggleShowPosterWall: () -> Unit = {},
    showVinylSpectrum: Boolean = true,
    onToggleShowVinylSpectrum: () -> Unit = {},
    onAdjustLyricOffset: (Long) -> Unit = {},
    onResetLyricOffset: () -> Unit = {},
) {
    var showFullLyrics by remember { mutableStateOf(false) }
    BackHandler {
        if (showFullLyrics) showFullLyrics = false else onClose()
    }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hapticEnabled = LocalHapticEnabled.current
    DisposableEffect(keepScreenOn) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }
    val song = playerState.currentSong ?: return
    val durationMs = playerState.durationMs.coerceAtLeast(1L)

    // Real-time dynamic color extraction from current song's album art
    var extractedPalette by remember { mutableStateOf(DynamicSongPalette()) }
    LaunchedEffect(song.id, song.albumArtUri) {
        extractedPalette = DynamicColorExtractor.extractFromUri(context, song.albumArtUri)
    }

    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val baseCanvas = MaterialTheme.colorScheme.background
    val animatedGlow by animateColorAsState(
        targetValue = extractedPalette.glowColor,
        animationSpec = tween(durationMillis = 550),
        label = "ambientGlow",
    )
    val animatedAccent by animateColorAsState(
        targetValue = extractedPalette.accent,
        animationSpec = tween(durationMillis = 550),
        label = "dynamicAccent",
    )

    val primaryTextColor = MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    val adjustedPosMs = (playerState.positionMs + lyricOffsetMs).coerceAtLeast(0L)
    val activeLyric = remember(lyrics, adjustedPosMs) {
        lyrics.lastOrNull { it.timeMs <= adjustedPosMs }
    }

    val vinylAngle = remember { Animatable(0f) }
    LaunchedEffect(playerState.isPlaying) {
        if (playerState.isPlaying) {
            while (isActive) {
                val start = vinylAngle.value % 360f
                vinylAngle.snapTo(start)
                vinylAngle.animateTo(
                    targetValue = start + 360f,
                    animationSpec = tween(durationMillis = 16_000, easing = LinearEasing),
                )
            }
        }
    }

    val customFontVer = LocalCustomFontVersion.current
    val appWeightVal = LocalAppFontWeightValue.current
    val lyricFamily = remember(lyricFontStyle, customFontVer, appWeightVal) {
        resolveLyricFontFamily(context, lyricFontStyle, appWeightVal)
    }
    val lyricStyleItalic = if (lyricFontStyle == LyricFontStyle.SERIF_ITALIC) FontStyle.Italic else FontStyle.Normal

    val rawAccentColor = if (isDarkTheme) {
        animatedGlow
    } else if (liquidGlassEnabled) {
        animatedAccent
    } else {
        MaterialTheme.colorScheme.primary
    }
    val activeAccentColor = if (isDarkTheme && rawAccentColor.luminance() < 0.28f) {
        Color(0xFFD6E2EA)
    } else {
        rawAccentColor
    }
    val darkBgTop by animateColorAsState(
        targetValue = lerp(Color(0xFF282E33), extractedPalette.accent, 0.44f),
        animationSpec = tween(durationMillis = 550),
        label = "darkAmbientTop",
    )
    val darkBgMid by animateColorAsState(
        targetValue = lerp(Color(0xFF1D2226), extractedPalette.accent, 0.30f),
        animationSpec = tween(durationMillis = 550),
        label = "darkAmbientMid",
    )
    val darkBgBottom by animateColorAsState(
        targetValue = lerp(Color(0xFF14181B), extractedPalette.accent, 0.18f),
        animationSpec = tween(durationMillis = 550),
        label = "darkAmbientBottom",
    )
    val rootInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(interactionSource = rootInteraction, indication = null) {}
            .then(
                if (isDarkTheme) {
                    Modifier.background(
                        Brush.verticalGradient(
                            0.0f to darkBgTop,
                            0.46f to darkBgMid,
                            1.0f to darkBgBottom,
                        ),
                    )
                } else {
                    Modifier.background(baseCanvas)
                },
            ),
    ) {
        if (isDarkTheme) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.radialGradient(
                        0.0f to animatedGlow.copy(alpha = 0.20f),
                        0.48f to animatedGlow.copy(alpha = 0.08f),
                        1.0f to Color.Transparent,
                        center = Offset(size.width * 0.50f, size.height * 0.32f),
                        radius = size.maxDimension * 0.58f,
                    ),
                )
            }
        }
        if (carModeEnabled) {
            MinimalistCarModeView(
                song = song,
                allSongs = allSongs,
                dynamicAccent = animatedAccent,
                dynamicGlow = animatedGlow,
                playerState = playerState,
                durationMs = durationMs,
                activeLyricText = activeLyric?.primaryText.orEmpty(),
                hapticEnabled = hapticEnabled,
                onTogglePlayPause = {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onTogglePlayPause()
                },
                onSkipPrevious = onSkipPrevious,
                onSkipNext = onSkipNext,
                onSeekTo = onSeekTo,
                onExitCarMode = { onToggleCarMode(false) },
            )
            return@Box
        }

        AnimatedContent(
            targetState = showFullLyrics,
            transitionSpec = {
                if (targetState) {
                    (fadeIn(tween(240)) + scaleIn(initialScale = 0.965f, animationSpec = tween(240))) togetherWith
                        fadeOut(tween(160))
                } else {
                    fadeIn(tween(200)) togetherWith
                        (fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(180)))
                }
            },
            label = "nowPlayingToImmersive",
            modifier = Modifier.fillMaxSize(),
        ) { fullLyricsMode ->
            if (fullLyricsMode) {
                ImmersiveLyricsHost(
                    style = immersionStyle,
                    onSelectStyle = onSelectImmersionStyle,
                    spectrumStyle = spectrumStyle,
                    onSelectSpectrumStyle = onSelectSpectrumStyle,
                    song = song,
                    allSongs = allSongs,
                    lyrics = lyrics,
                    audioSpec = audioSpec,
                    positionMs = playerState.positionMs,
                    durationMs = durationMs,
                    isPlaying = playerState.isPlaying,
                    vinylRotationProvider = { vinylAngle.value },
                    lyricFamily = lyricFamily,
                    lyricStyleItalic = lyricStyleItalic,
                    dynamicAccent = animatedAccent,
                    dynamicGlow = animatedGlow,
                    isDarkTheme = isDarkTheme,
                    isTranslatingLyrics = isTranslatingLyrics,
                    lyricOffsetMs = lyricOffsetMs,
                    onBackToVinyl = { showFullLyrics = false },
                    onTogglePlayPause = onTogglePlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onSeekTo = onSeekTo,
                    onTranslateLyrics = onTranslateLyrics,
                    onOpenLyricsSearch = { onOpenLyricsSearch(song) },
                    onOpenCoverSearch = { onOpenCoverSearch(song) },
                    onOpenFullLyricsSheet = onOpenLyrics,
                    onAdjustLyricOffset = onAdjustLyricOffset,
                    onResetLyricOffset = onResetLyricOffset,
                    architecturalGridContent = {
                        EditorialFullScreenLyricsView(
                            song = song,
                            lyrics = lyrics,
                            positionMs = playerState.positionMs,
                            durationMs = durationMs,
                            isPlaying = playerState.isPlaying,
                            lyricFamily = lyricFamily,
                            lyricStyleItalic = lyricStyleItalic,
                            accentColor = activeAccentColor,
                            primaryTextColor = primaryTextColor,
                            secondaryTextColor = secondaryTextColor,
                            onBackToVinyl = { showFullLyrics = false },
                            onClosePlayer = onClose,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext,
                            onSeekTo = onSeekTo,
                            onOpenLyricsSearch = { onOpenLyricsSearch(song) },
                            onOpenCoverSearch = { onOpenCoverSearch(song) },
                            isTranslatingLyrics = isTranslatingLyrics,
                            onTranslateLyrics = onTranslateLyrics,
                            onAddToPlaylist = { onAddToPlaylist(song) },
                            isDarkTheme = isDarkTheme,
                            onOpenFullLyricsSheet = onOpenLyrics,
                            audioSpec = audioSpec,
                            lyricOffsetMs = lyricOffsetMs,
                            onAdjustLyricOffset = onAdjustLyricOffset,
                            onResetLyricOffset = onResetLyricOffset,
                            currentImmersionStyle = immersionStyle,
                            onSelectImmersionStyle = onSelectImmersionStyle,
                            currentSpectrumStyle = spectrumStyle,
                            onSelectSpectrumStyle = onSelectSpectrumStyle,
                        )
                    },
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isLandscape = maxWidth > maxHeight && maxWidth >= 520.dp
                    val isCompactHeight = maxHeight < 480.dp
                    if (isLandscape) {
                        LandscapeVinylSleeveNowPlaying(
                            isCompactHeight = isCompactHeight,
                            onEnterCarMode = { onToggleCarMode(true) },
                            song = song,
                            playerState = playerState,
                            durationMs = durationMs,
                            adjustedPosMs = adjustedPosMs,
                            lyrics = lyrics,
                            vinylRotationProvider = { vinylAngle.value },
                            isFavorite = isFavorite,
                            isDarkTheme = isDarkTheme,
                            lyricFamily = lyricFamily,
                            lyricStyleItalic = lyricStyleItalic,
                            accentColor = activeAccentColor,
                            primaryTextColor = primaryTextColor,
                            secondaryTextColor = secondaryTextColor,
                            audioSpec = audioSpec,
                            isTranslatingLyrics = isTranslatingLyrics,
                            onClose = onClose,
                            onTogglePlayPause = onTogglePlayPause,
                            onSkipPrevious = onSkipPrevious,
                            onSkipNext = onSkipNext,
                            onSeekTo = onSeekTo,
                            singleRepeatRemaining = singleRepeatRemaining,
                            onOpenRepeatCountDialog = onOpenRepeatCountDialog,
                            onToggleShuffle = onToggleShuffle,
                            onCycleRepeat = onCycleRepeat,
                            onToggleFavorite = { onToggleFavorite(song) },
                            onOpenQueue = onOpenQueue,
                            onOpenEqualizer = onOpenEqualizer,
                            onOpenSleepTimer = onOpenSleepTimer,
                            onOpenSettings = onOpenSettings,
                            onOpenLyricsSearch = { onOpenLyricsSearch(song) },
                            onOpenCoverSearch = { onOpenCoverSearch(song) },
                            onTranslateLyrics = onTranslateLyrics,
                            onOpenFullLyrics = { showFullLyrics = true },
                        )
                    } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val liveVinylSpectrumBands by AudioSpectrumBus.bands.collectAsState()
                    // 1. Edge-to-Edge 4-Row Manually Swipeable & Tappable Poster Wall + Giant 180g Glossy Vinyl + Radial Spectrum
                    InteractivePosterWallHeader(
                        currentSong = song,
                        allSongs = allSongs,
                        vinylRotationProvider = { vinylAngle.value },
                        backButtonBg = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        backIconTint = primaryTextColor,
                        sleepTimerRemainingMs = sleepTimerRemainingMs,
                        accentColor = activeAccentColor,
                        onClose = onClose,
                        onSelectSong = onSelectSongFromWall,
                        onOpenSleepTimer = onOpenSleepTimer,
                        isDarkTheme = isDarkTheme,
                        edgeFadeColor = darkBgTop,
                        vinylHaloColor = animatedGlow,
                        onLongPressVinyl = { onOpenCoverSearch(song) },
                        showPosterWall = showPosterWall,
                        showVinylSpectrum = showVinylSpectrum,
                        spectrumStyle = spectrumStyle,
                        spectrumBands = liveVinylSpectrumBands,
                        isPlaying = playerState.isPlaying,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1.22f),
                    )

                    // 2. Refined Editorial Track Metadata, Lyrics, Progress & Controls (supports swipe left/right to skip, swipe down to close)
                    var dragTotalX by remember { mutableFloatStateOf(0f) }
                    var dragTotalY by remember { mutableFloatStateOf(0f) }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(song.id) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragTotalX = 0f
                                        dragTotalY = 0f
                                    },
                                    onDrag = { _, dragAmount ->
                                        dragTotalX += dragAmount.x
                                        dragTotalY += dragAmount.y
                                    },
                                    onDragEnd = {
                                        val absX = kotlin.math.abs(dragTotalX)
                                        val absY = kotlin.math.abs(dragTotalY)
                                        if (absY > absX && dragTotalY > 110f) {
                                            onClose()
                                        }
                                    },
                                )
                            }
                            .padding(horizontal = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(modifier = Modifier.height(10.dp))

                        AnimatedContent(
                            targetState = song.title to song.artist,
                            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
                            label = "titleTransition",
                        ) { (title, artist) ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.3).sp,
                                    ),
                                    color = primaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = artist,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = secondaryTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                if (audioSpec.displayText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AudioSpecStamp(
                                        spec = audioSpec,
                                        accentColor = activeAccentColor,
                                        outlineColor = MaterialTheme.colorScheme.outline,
                                        secondaryTextColor = secondaryTextColor,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showFullLyrics = !showFullLyrics },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            if (activeLyric != null) {
                                AnimatedContent(
                                    targetState = activeLyric,
                                    transitionSpec = {
                                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                                            (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 3 })
                                    },
                                    label = "vinylLyricPreview",
                                ) { line ->
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = line.primaryText,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                fontFamily = lyricFamily,
                                                fontStyle = lyricStyleItalic,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = primaryTextColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center,
                                        )
                                        if (!line.secondaryText.isNullOrBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = line.secondaryText,
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = lyricFamily),
                                                color = secondaryTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
                                }
                            } else {
                                Text(
                                    text = if (song.album.equals(song.title, ignoreCase = true)) {
                                        "歌手 : ${song.artist}"
                                    } else {
                                        "专辑 : ${song.album}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = lyricFamily,
                                        fontStyle = lyricStyleItalic,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                    color = secondaryTextColor.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f, fill = false))
                        Spacer(modifier = Modifier.height(8.dp))

                        ThinSeekBar(
                            positionMs = playerState.positionMs,
                            durationMs = durationMs,
                            activeLineColor = primaryTextColor.copy(alpha = 0.78f),
                            accentColor = activeAccentColor,
                            trackColor = secondaryTextColor.copy(alpha = 0.28f),
                            onSeekTo = onSeekTo,
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = formatDuration(playerState.positionMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor,
                            )
                            Text(
                                text = formatDuration(playerState.durationMs),
                                style = MaterialTheme.typography.labelSmall,
                                color = secondaryTextColor,
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f, fill = false))
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onToggleShuffle) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "随机播放",
                                    tint = if (playerState.shuffleEnabled) activeAccentColor else primaryTextColor.copy(alpha = 0.85f),
                                    modifier = Modifier.size(21.dp),
                                )
                            }

                            IconButton(onClick = onSkipPrevious) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipPrevious,
                                    contentDescription = "上一首",
                                    tint = primaryTextColor,
                                    modifier = Modifier.size(27.dp),
                                )
                            }

                            FilledIconButton(
                                onClick = {
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTogglePlayPause()
                                },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = when {
                                        liquidGlassEnabled -> activeAccentColor
                                        isDarkTheme -> Color(0xFFF2ECE1)
                                        else -> primaryTextColor
                                    },
                                    contentColor = when {
                                        liquidGlassEnabled -> Color.White
                                        isDarkTheme -> Color(0xFF141110)
                                        else -> baseCanvas
                                    },
                                ),
                                modifier = Modifier
                                    .size(66.dp)
                                    .then(if (liquidGlassEnabled) Modifier.shadow(10.dp, CircleShape) else Modifier),
                            ) {
                                Icon(
                                    imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (playerState.isPlaying) "暂停" else "播放",
                                    modifier = Modifier.size(34.dp),
                                )
                            }

                            IconButton(onClick = onSkipNext) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = "下一首",
                                    tint = primaryTextColor,
                                    modifier = Modifier.size(27.dp),
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = {
                                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onCycleRepeat()
                                        },
                                        onLongClick = {
                                            if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenRepeatCountDialog()
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = when {
                                        singleRepeatRemaining > 0 -> Icons.Rounded.RepeatOne
                                        playerState.repeatMode == RepeatMode.ONE -> Icons.Rounded.RepeatOne
                                        else -> Icons.Rounded.Repeat
                                    },
                                    contentDescription = "循环模式（长按设置复听次数）",
                                    tint = if (singleRepeatRemaining > 0 || playerState.repeatMode != RepeatMode.OFF) {
                                        activeAccentColor
                                    } else {
                                        primaryTextColor.copy(alpha = 0.85f)
                                    },
                                    modifier = Modifier.size(21.dp),
                                )
                                if (singleRepeatRemaining > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(top = 4.dp, end = 2.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(activeAccentColor)
                                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                                    ) {
                                        Text(
                                            text = "×$singleRepeatRemaining",
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.weight(1f, fill = false))
                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = { onToggleFavorite(song) }) {
                                Icon(
                                    imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "喜欢",
                                    tint = if (isFavorite) animatedAccent else primaryTextColor.copy(alpha = 0.82f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            IconButton(onClick = onOpenQueue) {
                                Icon(
                                    imageVector = Icons.Rounded.QueueMusic,
                                    contentDescription = "播放队列",
                                    tint = primaryTextColor.copy(alpha = 0.82f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            IconButton(onClick = onOpenEqualizer) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "音效与均衡器",
                                    tint = primaryTextColor.copy(alpha = 0.82f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            IconButton(onClick = { showFullLyrics = !showFullLyrics }) {
                                Icon(
                                    imageVector = Icons.Rounded.Lyrics,
                                    contentDescription = "歌词",
                                    tint = if (lyrics.isNotEmpty()) animatedAccent else primaryTextColor.copy(alpha = 0.82f),
                                    modifier = Modifier.size(22.dp),
                                )
                            }

                            var moreMenuExpanded by remember { mutableStateOf(false) }
                            Box {
                                IconButton(onClick = { moreMenuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "更多操作",
                                        tint = primaryTextColor.copy(alpha = 0.82f),
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                DropdownMenu(
                                    expanded = moreMenuExpanded,
                                    onDismissRequest = { moreMenuExpanded = false },
                                    containerColor = MaterialTheme.colorScheme.surface,
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (showPosterWall) "隐藏唱片墙背景" else "显示唱片墙背景") },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onToggleShowPosterWall()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (showVinylSpectrum) "隐藏黑胶环形频谱" else "显示黑胶环形频谱") },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onToggleShowVinylSpectrum()
                                        },
                                    )
                                    if (showVinylSpectrum) {
                                        val radialLabel = when (spectrumStyle) {
                                            SpectrumStyle.SILK_RIBBON -> "流云丝带"
                                            SpectrumStyle.HARMONIC_STRINGS -> "声波年轮"
                                            SpectrumStyle.DOT_MATRIX -> "静水光涟"
                                            SpectrumStyle.INK_MOUNTAIN -> "水墨声山"
                                        }
                                        DropdownMenuItem(
                                            text = { Text("环形频谱：$radialLabel · 切换") },
                                            onClick = {
                                                val all = SpectrumStyle.entries
                                                val next = all[(all.indexOf(spectrumStyle) + 1) % all.size]
                                                onSelectSpectrumStyle(next)
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("添加到歌单") },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onAddToPlaylist(song)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("更换 / 搜索封面") },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onOpenCoverSearch(song)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("搜索 / 匹配歌词") },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onOpenLyricsSearch(song)
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                if (sleepTimerRemainingMs != null) {
                                                    "睡眠定时 (${formatCountdown(sleepTimerRemainingMs)})"
                                                } else {
                                                    "睡眠定时关闭"
                                                },
                                            )
                                        },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onOpenSleepTimer()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("车机驾驶模式") },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onToggleCarMode(true)
                                        },
                                    )
                                    HorizontalDivider(
                                        thickness = 0.5.dp,
                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    )
                                    DropdownMenuItem(
                                        text = { Text("外观与全部设置") },
                                        onClick = {
                                            moreMenuExpanded = false
                                            onOpenSettings()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LandscapeVinylSleeveNowPlaying(
    isCompactHeight: Boolean = false,
    onEnterCarMode: () -> Unit = {},
    song: Song,
    playerState: PlayerUiState,
    durationMs: Long,
    adjustedPosMs: Long,
    lyrics: List<LyricLine>,
    vinylRotationProvider: () -> Float,
    isFavorite: Boolean,
    isDarkTheme: Boolean,
    lyricFamily: FontFamily,
    lyricStyleItalic: FontStyle,
    accentColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    audioSpec: AudioTechSpec,
    isTranslatingLyrics: Boolean,
    onClose: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    singleRepeatRemaining: Int = 0,
    onOpenRepeatCountDialog: () -> Unit = {},
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLyricsSearch: () -> Unit,
    onOpenCoverSearch: () -> Unit,
    onTranslateLyrics: () -> Unit,
    onOpenFullLyrics: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val activeIdx = remember(lyrics, adjustedPosMs) {
        lyrics.indexOfLast { it.timeMs <= adjustedPosMs }
    }
    val prevLine = if (activeIdx > 0) lyrics.getOrNull(activeIdx - 1) else null
    val currLine = if (activeIdx >= 0) lyrics.getOrNull(activeIdx) else lyrics.firstOrNull()
    val nextLine = if (activeIdx >= 0) lyrics.getOrNull(activeIdx + 1) else lyrics.getOrNull(1)
    val activeLyricColor = if (isDarkTheme) Color(0xFFF6DEC8) else accentColor

    Row(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = if (isCompactHeight) 16.dp else 24.dp, vertical = if (isCompactHeight) 4.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // LEFT PANE (~48%): Top '<' and '...' + Square Physical Album Sleeve with Spinning Peeking Vinyl LP
        Box(
            modifier = Modifier
                .weight(0.48f)
                .fillMaxHeight(),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "返回曲库",
                    tint = primaryTextColor,
                    modifier = Modifier.size(26.dp),
                )
            }

            Box(modifier = Modifier.align(Alignment.TopEnd)) {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "更多操作",
                        tint = primaryTextColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                    tonalElevation = 0.dp,
                    shadowElevation = 10.dp,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                ) {
                    DropdownMenuItem(
                        text = { Text("播放队列") },
                        onClick = { menuExpanded = false; onOpenQueue() },
                    )
                    DropdownMenuItem(
                        text = { Text("音频均衡器") },
                        onClick = { menuExpanded = false; onOpenEqualizer() },
                    )
                    DropdownMenuItem(
                        text = { Text(if (playerState.shuffleEnabled) "关闭随机播放" else "开启随机播放") },
                        onClick = { menuExpanded = false; onToggleShuffle() },
                    )
                    DropdownMenuItem(
                        text = {
                            val modeLabel = when (playerState.repeatMode) {
                                RepeatMode.OFF -> "循环模式：顺序"
                                RepeatMode.ALL -> "循环模式：列表循环"
                                RepeatMode.ONE -> "循环模式：单曲循环"
                            }
                            Text(modeLabel)
                        },
                        onClick = { menuExpanded = false; onCycleRepeat() },
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (singleRepeatRemaining > 0) "单曲复听（剩余 $singleRepeatRemaining 遍）"
                                else "单曲复听次数",
                            )
                        },
                        onClick = { menuExpanded = false; onOpenRepeatCountDialog() },
                    )
                    DropdownMenuItem(
                        text = { Text("睡眠定时") },
                        onClick = { menuExpanded = false; onOpenSleepTimer() },
                    )
                    DropdownMenuItem(
                        text = { Text("在线匹配歌词") },
                        onClick = { menuExpanded = false; onOpenLyricsSearch() },
                    )
                    DropdownMenuItem(
                        text = { Text("更换封面") },
                        onClick = { menuExpanded = false; onOpenCoverSearch() },
                    )
                    DropdownMenuItem(
                        text = { Text("进入车机模式") },
                        onClick = { menuExpanded = false; onEnterCarMode() },
                    )
                    DropdownMenuItem(
                        text = { Text("外观与设置") },
                        onClick = { menuExpanded = false; onOpenSettings() },
                    )
                }
            }

            // Centered Square Album Sleeve + Continuously Rotating Peeking 96-Groove Vinyl LP
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 34.dp, bottom = 12.dp, start = 6.dp, end = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val sleeveSize = min(maxWidth * (if (isCompactHeight) 0.62f else 0.68f), maxHeight * (if (isCompactHeight) 0.88f else 0.86f))
                val discSize = sleeveSize * 0.90f
                val totalWidth = sleeveSize + discSize * 0.36f

                Box(
                    modifier = Modifier
                        .width(totalWidth)
                        .height(sleeveSize),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Spinning Black Vinyl LP peeking ~36% out from the right edge of the sleeve
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd),
                    ) {
                        SpinningVinylDisc(
                            albumArtUri = song.albumArtUri,
                            rotationProvider = vinylRotationProvider,
                            discSize = discSize,
                        )
                    }

                    // Physical Square Album Sleeve sitting in front with realistic editorial shadow
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(sleeveSize)
                            .shadow(18.dp, RoundedCornerShape(2.dp), ambientColor = Color.Black.copy(alpha = 0.40f))
                            .clip(RoundedCornerShape(2.dp))
                            .combinedClickable(
                                onClick = onOpenFullLyrics,
                                onLongClick = onOpenCoverSearch,
                            ),
                    ) {
                        AlbumArtwork(
                            uri = song.albumArtUri,
                            contentDescription = song.album,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 2.dp,
                            iconSize = 42.dp,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(24.dp))

        // RIGHT PANE (~52%): Compact Top Track Header + Left-Aligned 3-Line Editorial Lyrics + Thin SeekBar + 3-Button Controls
        Column(
            modifier = Modifier
                .weight(0.52f)
                .fillMaxHeight()
                .padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Track Info Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AlbumArtwork(
                        uri = song.albumArtUri,
                        contentDescription = song.album,
                        modifier = Modifier.size(42.dp),
                        cornerRadius = 4.dp,
                        iconSize = 16.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = primaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (lyrics.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(primaryTextColor.copy(alpha = 0.08f))
                                .clickable(enabled = !isTranslatingLyrics, onClick = onTranslateLyrics)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = if (isTranslatingLyrics) "译…" else "译",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryTextColor,
                            )
                        }
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "喜欢",
                            tint = if (isFavorite) accentColor else secondaryTextColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Middle: Generous Left-Aligned 3-Line Dynamic Kinetic Lyrics
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(onClick = onOpenFullLyrics),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (lyrics.isNotEmpty()) {
                    AnimatedContent(
                        targetState = Triple(prevLine?.primaryText, currLine, nextLine?.primaryText),
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 5 }) togetherWith
                                (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 5 })
                        },
                        label = "landscape3LineLyrics",
                    ) { (prevText, current, nextText) ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 6.dp else 12.dp),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                text = prevText.orEmpty(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = lyricFamily,
                                    fontStyle = lyricStyleItalic,
                                ),
                                color = secondaryTextColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = current?.primaryText.orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = if (isCompactHeight) 22.sp else 30.sp,
                                        lineHeight = if (isCompactHeight) 28.sp else 38.sp,
                                        fontFamily = lyricFamily,
                                        fontStyle = lyricStyleItalic,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = activeLyricColor,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!current?.secondaryText.isNullOrBlank()) {
                                    Text(
                                        text = current?.secondaryText.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = lyricFamily),
                                        color = secondaryTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Text(
                                text = nextText.orEmpty(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = lyricFamily,
                                    fontStyle = lyricStyleItalic,
                                ),
                                color = secondaryTextColor.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = if (song.album.isNotBlank() && !song.album.equals(song.title, ignoreCase = true)) {
                                "专辑 · ${song.album}"
                            } else {
                                song.artist
                            },
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = lyricFamily,
                                fontStyle = lyricStyleItalic,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = primaryTextColor.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (audioSpec.displayText.isNotBlank()) {
                            AudioSpecStamp(
                                spec = audioSpec,
                                accentColor = accentColor,
                                outlineColor = MaterialTheme.colorScheme.outline,
                                secondaryTextColor = secondaryTextColor,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .border(0.75.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenLyricsSearch)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "在线匹配歌词",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            // Bottom: Thin Seek Bar + Timestamps + Minimalist 3-Icon Playback Controls
            Column(modifier = Modifier.fillMaxWidth()) {
                ThinSeekBar(
                    positionMs = playerState.positionMs,
                    durationMs = durationMs,
                    activeLineColor = accentColor,
                    accentColor = if (isDarkTheme) Color(0xFFF2ECE1) else primaryTextColor,
                    trackColor = secondaryTextColor.copy(alpha = 0.28f),
                    onSeekTo = onSeekTo,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(playerState.positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                    )
                    Text(
                        text = formatDuration(playerState.durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onSkipPrevious) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "上一首",
                            tint = primaryTextColor,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier.size(52.dp),
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "暂停" else "播放",
                            tint = primaryTextColor,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                    IconButton(onClick = onSkipNext) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "下一首",
                            tint = primaryTextColor,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun InteractivePosterWallHeader(
    currentSong: Song,
    allSongs: List<Song>,
    vinylRotationProvider: () -> Float,
    backButtonBg: Color,
    backIconTint: Color,
    sleepTimerRemainingMs: Long?,
    accentColor: Color,
    onClose: () -> Unit,
    onSelectSong: (Song) -> Unit,
    onOpenSleepTimer: () -> Unit,
    isDarkTheme: Boolean = false,
    edgeFadeColor: Color = Color.Transparent,
    vinylHaloColor: Color = Color.Transparent,
    onLongPressVinyl: () -> Unit = {},
    showPosterWall: Boolean = true,
    showVinylSpectrum: Boolean = true,
    spectrumStyle: SpectrumStyle = SpectrumStyle.SILK_RIBBON,
    spectrumBands: FloatArray = FloatArray(32),
    isPlaying: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val wallSongs = remember(allSongs) {
        if (allSongs.size >= 24) {
            allSongs
        } else if (allSongs.isNotEmpty()) {
            List(24) { idx -> allSongs[idx % allSongs.size] }
        } else {
            List(24) { currentSong }
        }
    }
    val initialIdx = remember(wallSongs) {
        val idx = wallSongs.indexOfFirst { it.id == currentSong.id }
        if (idx >= 0) (idx - 4).coerceAtLeast(0) else 0
    }
    val wallGridState = rememberLazyGridState(initialFirstVisibleItemIndex = initialIdx)
    LaunchedEffect(currentSong.id, wallSongs) {
        val target = wallSongs.indexOfFirst { it.id == currentSong.id }
        if (target >= 0) {
            val visible = wallGridState.layoutInfo.visibleItemsInfo.any { it.index == target }
            if (!visible) {
                wallGridState.animateScrollToItem((target - 4).coerceAtLeast(0))
            }
        }
    }

    BoxWithConstraints(modifier = modifier) {
        val boxMaxWidth = maxWidth
        val boxMaxHeight = maxHeight
        val gridHeight = boxMaxHeight * 0.68f
        val discSize = min(boxMaxWidth * 0.74f, boxMaxHeight * 0.72f)

        Box(modifier = Modifier.fillMaxSize()) {
            val posterHintContext = LocalContext.current
            var hasShownPosterTapHint by remember { mutableStateOf(false) }
            AnimatedVisibility(
                visible = showPosterWall,
                enter = fadeIn(animationSpec = tween(280)),
                exit = fadeOut(animationSpec = tween(240)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(gridHeight)
                    .align(Alignment.TopCenter),
            ) {
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(4),
                    state = wallGridState,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(),
                    contentPadding = PaddingValues(0.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    items(
                        count = wallSongs.size,
                        key = { idx -> "${wallSongs[idx].id}_$idx" },
                        contentType = { "poster_tile" },
                    ) { index ->
                        val tileSong = wallSongs[index]
                        PosterWallTile(
                            song = tileSong,
                            isCurrent = tileSong.id == currentSong.id,
                            onSingleTapHint = {
                                if (!hasShownPosterTapHint) {
                                    hasShownPosterTapHint = true
                                    Toast.makeText(posterHintContext, "双击或长按封面切换歌曲", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onSelect = { onSelectSong(tileSong) },
                        )
                    }
                }
            }

            // Floating circular '<' back button
            Box(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 14.dp, top = 8.dp)
                    .size(40.dp)
                    .shadow(6.dp, CircleShape)
                    .clip(CircleShape)
                    .background(backButtonBg)
                    .clickable(onClick = onClose)
                    .align(Alignment.TopStart),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "返回曲库",
                    tint = backIconTint,
                    modifier = Modifier.size(24.dp),
                )
            }

            if (sleepTimerRemainingMs != null) {
                Box(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(end = 14.dp, top = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(backButtonBg)
                        .clickable(onClick = onOpenSleepTimer)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .align(Alignment.TopEnd),
                ) {
                    Text(
                        text = formatCountdown(sleepTimerRemainingMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Smooth atmospheric feather along the bottom edge of the poster wall in dark mode
            if (isDarkTheme && showPosterWall) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = (gridHeight - 48.dp).coerceAtLeast(0.dp))
                        .fillMaxWidth()
                        .height(50.dp)
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Transparent,
                                0.62f to edgeFadeColor.copy(alpha = 0.72f),
                                1.0f to edgeFadeColor,
                            ),
                        ),
                )
            }

            val targetDiscSize = if (showPosterWall) discSize else min(boxMaxWidth * 0.68f, boxMaxHeight * 0.66f)
            val animatedDiscSize by animateDpAsState(
                targetValue = targetDiscSize,
                animationSpec = tween(320),
                label = "vinylDiscSize",
            )
            // Fixed wrapper box size = animatedDiscSize * 1.46f so toggling spectrum NEVER shifts vinyl position!
            val assemblySize = animatedDiscSize * 1.52f
            val targetDiscCenterY = if (showPosterWall) {
                // Keep bottom of disc + radial aura safely above song title
                (gridHeight - animatedDiscSize * 0.12f).coerceAtMost(boxMaxHeight - animatedDiscSize * 0.56f)
            } else {
                boxMaxHeight * 0.52f
            }
            val animatedDiscCenterY by animateDpAsState(
                targetValue = targetDiscCenterY,
                animationSpec = tween(340),
                label = "vinylDiscCenterY",
            )
            val liveBeatEnergy by AudioSpectrumBus.beatEnergy.collectAsState()
            val beatPulseScale by animateFloatAsState(
                targetValue = if (!showPosterWall && isPlaying) (1f + liveBeatEnergy.coerceIn(0f, 1f) * 0.016f) else 1f,
                animationSpec = tween(120),
                label = "vinylBeatPulse",
            )

            // Gallery spotlight ambient field when poster wall is hidden
            if (!showPosterWall) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val spotCenter = Offset(size.width / 2f, animatedDiscCenterY.toPx())
                    val spotR = size.minDimension * (0.64f + liveBeatEnergy.coerceIn(0f, 1f) * 0.10f)
                    val spotColor = if (vinylHaloColor != Color.Transparent) vinylHaloColor else accentColor
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to spotColor.copy(alpha = if (isDarkTheme) 0.24f else 0.13f),
                            0.62f to spotColor.copy(alpha = if (isDarkTheme) 0.08f else 0.04f),
                            1.0f to Color.Transparent,
                            center = spotCenter,
                            radius = spotR.coerceAtLeast(100f),
                        ),
                        radius = spotR.coerceAtLeast(100f),
                        center = spotCenter,
                    )
                }
            }

            // Giant golden-ratio 180g LP + 4-style True-FFT Radial Vinyl Spectrum (center-anchored, never overlaps title!)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .size(assemblySize)
                    .offset(y = animatedDiscCenterY - assemblySize / 2f),
                contentAlignment = Alignment.Center,
            ) {
                if (isDarkTheme && showPosterWall) {
                    Canvas(modifier = Modifier.size(animatedDiscSize * 1.16f)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.52f to vinylHaloColor.copy(alpha = 0.24f),
                                0.80f to vinylHaloColor.copy(alpha = 0.08f),
                                1.0f to Color.Transparent,
                                center = center,
                                radius = size.minDimension / 2f,
                            ),
                        )
                    }
                }
                if (showVinylSpectrum) {
                    RadialVinylSpectrumCanvas(
                        spectrumStyle = spectrumStyle,
                        spectrumBands = spectrumBands,
                        isPlaying = isPlaying,
                        accentColor = accentColor,
                        isDarkTheme = isDarkTheme,
                        discSize = animatedDiscSize,
                    )
                }
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = beatPulseScale
                        scaleY = beatPulseScale
                    },
                ) {
                    SpinningVinylDisc(
                        albumArtUri = currentSong.albumArtUri,
                        rotationProvider = vinylRotationProvider,
                        discSize = animatedDiscSize,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PosterWallTile(
    song: Song,
    isCurrent: Boolean,
    onSingleTapHint: () -> Unit,
    onSelect: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hapticEnabled = LocalHapticEnabled.current
    val request = remember(song.id, song.albumArtUri) {
        val cacheKey = "tile_${song.id}_${song.albumArtUri}"
        ImageRequest.Builder(context)
            .data(song.albumArtUri)
            .size(220)
            .memoryCacheKey(cacheKey)
            .diskCacheKey(cacheKey)
            .crossfade(false)
            .build()
    }
    Box(
        modifier = Modifier
            .fillMaxHeight()
            .aspectRatio(1f)
            .clip(RectangleShape)
            .background(Color.White.copy(alpha = if (isCurrent) 1f else 0.92f))
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onSingleTapHint,
                onDoubleClick = {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelect()
                },
                onLongClick = {
                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect()
                },
            )
            .padding(if (isCurrent) 1.5.dp else 1.dp),
    ) {
        SubcomposeAsyncImage(
            model = request,
            contentDescription = song.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            loading = { DarkVinylTileFallback() },
            error = { DarkVinylTileFallback() },
        )
    }
}

@Composable
private fun DarkVinylTileFallback() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize(0.74f)
                .clip(CircleShape)
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFD93829)),
            )
        }
    }
}

@Composable
fun SpinningVinylDisc(
    albumArtUri: Uri?,
    rotationProvider: () -> Float,
    discSize: Dp,
) {
    Box(
        modifier = Modifier
            .size(discSize)
            .shadow(10.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.14f), spotColor = Color.Black.copy(alpha = 0.20f))
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // 180g Audiophile Brushed-Luster LP Shader (96 dense micro-grooves + silky upper-right/lower-left conical sheen)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            // 1. Deep virgin jet-black vinyl radial tone zones
            drawCircle(
                brush = Brush.radialGradient(
                    0.00f to Color(0xFF070709),
                    0.38f to Color(0xFF060608),
                    0.44f to Color(0xFF131316),
                    0.50f to Color(0xFF0B0B0D),
                    0.74f to Color(0xFF121215),
                    0.93f to Color(0xFF0C0C0E),
                    0.97f to Color(0xFF19191C),
                    1.00f to Color(0xFF0A0A0C),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
                center = center,
            )

            // 2. Broad silky brushed-silver conical reflections (upper-right ~0.875 & lower-left ~0.375)
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.24f to Color.Transparent,
                    0.31f to Color(0xFFDCE0E6).copy(alpha = 0.14f),
                    0.375f to Color(0xFFEAECEF).copy(alpha = 0.34f),
                    0.44f to Color(0xFFDCE0E6).copy(alpha = 0.14f),
                    0.51f to Color.Transparent,
                    0.74f to Color.Transparent,
                    0.81f to Color(0xFFDCE0E6).copy(alpha = 0.15f),
                    0.875f to Color(0xFFEAECEF).copy(alpha = 0.36f),
                    0.94f to Color(0xFFDCE0E6).copy(alpha = 0.14f),
                    1.00f to Color.Transparent,
                    center = center,
                ),
                radius = radius * 0.995f,
                center = center,
            )

            // 3. Soft inner satin sheen core (refined, never harsh or washed out)
            drawCircle(
                brush = Brush.sweepGradient(
                    0.00f to Color.Transparent,
                    0.335f to Color.Transparent,
                    0.375f to Color.White.copy(alpha = 0.24f),
                    0.415f to Color.Transparent,
                    0.835f to Color.Transparent,
                    0.875f to Color.White.copy(alpha = 0.26f),
                    0.915f to Color.Transparent,
                    1.00f to Color.Transparent,
                    center = center,
                ),
                radius = radius * 0.990f,
                center = center,
            )

            // 4. 96 ultra-dense alternating etched micro-grooves + 3 dark track-separator bands
            for (i in 0..95) {
                val factor = 0.435f + i * 0.00545f
                val isTrackGap = i == 26 || i == 54 || i == 80
                when {
                    isTrackGap -> {
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.46f),
                            radius = radius * factor,
                            center = center,
                            style = Stroke(width = 2.0f),
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f),
                            radius = radius * (factor + 0.002f),
                            center = center,
                            style = Stroke(width = 0.7f),
                        )
                    }
                    i % 2 == 0 -> {
                        val lightAlpha = if (i % 6 == 0) 0.11f else 0.055f
                        drawCircle(
                            color = Color.White.copy(alpha = lightAlpha),
                            radius = radius * factor,
                            center = center,
                            style = Stroke(width = 0.55f),
                        )
                    }
                    else -> {
                        val darkAlpha = if (i % 5 == 0) 0.34f else 0.20f
                        drawCircle(
                            color = Color.Black.copy(alpha = darkAlpha),
                            radius = radius * factor,
                            center = center,
                            style = Stroke(width = 0.75f),
                        )
                    }
                }
            }

            // 5. Recessed dark dead-wax run-out band around center label
            drawCircle(
                color = Color.Black.copy(alpha = 0.52f),
                radius = radius * 0.405f,
                center = center,
                style = Stroke(width = radius * 0.06f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = radius * 0.432f,
                center = center,
                style = Stroke(width = 0.8f),
            )

            // 6. Clean subtle outer LP rim (no heavy dark outer border ring)
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = radius - 0.8f,
                center = center,
                style = Stroke(width = 0.9f),
            )
        }

        // Clean unobstructed 37% circular album art label (GPU graphicsLayer zero-recomposition spin, zero shadow flash)
        Box(
            modifier = Modifier
                .size(discSize * 0.37f)
                .graphicsLayer { rotationZ = rotationProvider() }
                .clip(CircleShape)
                .border(1.5.dp, Color(0xFF0A0A0B), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = albumArtUri,
                transitionSpec = { fadeIn(tween(360)) togetherWith fadeOut(tween(240)) },
                label = "vinylCenterArtworkCrossfade",
            ) { artUri ->
                AlbumArtwork(
                    uri = artUri,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    cornerRadius = discSize,
                    iconSize = 24.dp,
                )
            }
        }
    }
}

@Composable
private fun ThinSeekBar(
    positionMs: Long,
    durationMs: Long,
    activeLineColor: Color,
    accentColor: Color,
    trackColor: Color,
    onSeekTo: (Long) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val hapticEnabled = LocalHapticEnabled.current
    var widthPx by remember { mutableFloatStateOf(1f) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val progressFraction = if (isDragging) {
        dragFraction
    } else {
        (positionMs.toFloat() / durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / widthPx).coerceIn(0f, 1f)
                    onSeekTo((fraction * durationMs).toLong())
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        dragFraction = (offset.x / widthPx).coerceIn(0f, 1f)
                    },
                    onHorizontalDrag = { change, _ ->
                        dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        isDragging = false
                        onSeekTo((dragFraction * durationMs).toLong())
                    },
                    onDragCancel = {
                        isDragging = false
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp),
        ) {
            val y = size.height / 2f
            val activeX = size.width * progressFraction
            drawLine(
                color = trackColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 3.0f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = activeLineColor,
                start = Offset(0f, y),
                end = Offset(activeX, y),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
            if (isDragging) {
                drawCircle(
                    color = accentColor.copy(alpha = 0.25f),
                    radius = 18f,
                    center = Offset(activeX, y),
                )
            }
            drawCircle(
                color = accentColor,
                radius = if (isDragging) 11f else 9f,
                center = Offset(activeX, y),
            )
        }
    }
}

@Composable
private fun EditorialFullScreenLyricsView(
    song: Song,
    lyrics: List<LyricLine>,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    lyricFamily: FontFamily,
    lyricStyleItalic: FontStyle,
    accentColor: Color,
    primaryTextColor: Color,
    secondaryTextColor: Color,
    onBackToVinyl: () -> Unit,
    onClosePlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onOpenLyricsSearch: () -> Unit,
    onOpenCoverSearch: () -> Unit,
    isTranslatingLyrics: Boolean = false,
    onTranslateLyrics: () -> Unit = {},
    onAddToPlaylist: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onOpenFullLyricsSheet: () -> Unit = {},
    audioSpec: AudioTechSpec = AudioTechSpec(),
    lyricOffsetMs: Long = 0L,
    onAdjustLyricOffset: (Long) -> Unit = {},
    onResetLyricOffset: () -> Unit = {},
    currentImmersionStyle: ImmersionLyricStyle = ImmersionLyricStyle.ARCHITECTURAL_GRID,
    onSelectImmersionStyle: (ImmersionLyricStyle) -> Unit = {},
    currentSpectrumStyle: SpectrumStyle = SpectrumStyle.SILK_RIBBON,
    onSelectSpectrumStyle: (SpectrumStyle) -> Unit = {},
) {
    val effectivePosMs = (positionMs + lyricOffsetMs).coerceAtLeast(0L)
    val activeIdx = remember(lyrics, effectivePosMs) {
        val found = lyrics.indexOfLast { it.timeMs <= effectivePosMs }
        if (found >= 0) found else if (lyrics.isNotEmpty()) 0 else -1
    }
    var showOffsetBar by remember { mutableStateOf(false) }
    var menuExpanded by remember { mutableStateOf(false) }
    val outlineColor = MaterialTheme.colorScheme.outline
    val activeLineColor = if (isDarkTheme) primaryTextColor else accentColor
    val textMeasurer = rememberTextMeasurer()
    val isPhoneLandscapeLyrics = LocalConfiguration.current.screenHeightDp < 480
    val spectrumBands by AudioSpectrumBus.bands.collectAsState()
    val haptic = LocalHapticFeedback.current
    val hapticEnabled = LocalHapticEnabled.current

    val gridCells = remember(lyrics, activeIdx) {
        if (lyrics.isEmpty() || activeIdx < 0) {
            listOf(
                floatArrayOf(0.55f, 0.24f, 0.34f, -10f),
                floatArrayOf(0.84f, 0.28f, 0.28f, 0f),
                floatArrayOf(0.70f, 0.48f, 0.36f, 0f),
                floatArrayOf(0.86f, 0.64f, 0.30f, 0f),
            )
        } else {
            val window = ((activeIdx - 2).coerceAtLeast(0)..(activeIdx + 3).coerceAtMost(lyrics.lastIndex))
            window.mapIndexed { i, lineIdx ->
                val txt = lyrics[lineIdx].primaryText.trim()
                val lastToken = txt.split(Regex("[\\s,，。!?！？/]+")).lastOrNull { it.isNotBlank() } ?: txt
                val seed = (lastToken.hashCode() and 0x7FFFFFFF)
                val xRatio = 0.42f + ((seed % 46) / 100f)
                val yRatio = 0.18f + (i * 0.115f)
                val sizeRatio = (0.20f + (lastToken.length.coerceIn(1, 8) * 0.032f)).coerceAtMost(0.42f)
                val angle = if (i == 0 || lineIdx == activeIdx) ((seed % 22) - 11).toFloat() else 0f
                floatArrayOf(xRatio, yRatio, sizeRatio, angle)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. Breathing Animated Last-Word Architectural Wireframe Grid Backdrop
        val gridPhase by animateFloatAsState(
            targetValue = (activeIdx % 8).toFloat(),
            animationSpec = tween(durationMillis = 750),
            label = "gridBreathPhase",
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val gridColor = accentColor.copy(alpha = if (isDarkTheme) 0.12f else 0.13f)
            val w = size.width
            val h = size.height
            gridCells.forEachIndexed { idx, vals ->
                val driftX = kotlin.math.sin((gridPhase + idx) * 0.75f) * 0.025f
                val driftY = kotlin.math.cos((gridPhase + idx) * 0.65f) * 0.015f
                val cx = w * (vals[0] + driftX)
                val cy = h * (vals[1] + driftY)
                val boxW = w * vals[2]
                val boxH = boxW * (if (idx % 2 == 0) 0.72f else 0.92f)
                val rot = vals[3] + kotlin.math.sin((gridPhase + idx) * 0.5f) * 2.5f
                rotate(degrees = rot, pivot = Offset(cx, cy)) {
                    drawRect(
                        color = gridColor,
                        topLeft = Offset(cx - boxW / 2f, cy - boxH / 2f),
                        size = Size(boxW, boxH),
                        style = Stroke(width = 1.1f),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 2. Clean Top Bar: '<' on left, '...' on right (no "动态字幕" label)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBackToVinyl, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "返回黑胶",
                        tint = primaryTextColor,
                        modifier = Modifier.size(24.dp),
                    )
                }

                Box {
                    IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = "更多操作",
                            tint = primaryTextColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    if (menuExpanded) {
                        ImmersiveControlSheet(
                            isDarkSurface = isDarkTheme,
                            currentStyle = currentImmersionStyle,
                            currentSpectrumStyle = currentSpectrumStyle,
                            onSelectStyle = onSelectImmersionStyle,
                            onSelectSpectrumStyle = onSelectSpectrumStyle,
                            onToggleOffsetBar = { menuExpanded = false; showOffsetBar = !showOffsetBar },
                            onOpenFullLyricsSheet = { menuExpanded = false; onOpenFullLyricsSheet() },
                            onOpenLyricsSearch = { menuExpanded = false; onOpenLyricsSearch() },
                            onOpenCoverSearch = { menuExpanded = false; onOpenCoverSearch() },
                            onDismiss = { menuExpanded = false },
                        )
                    }
                }
            }

            // 3. Flush Left-Aligned Sleeve+Vinyl & Right-Aligned Title/Artist/Spec + Inline「译」Pill
            if (!isPhoneLandscapeLyrics) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 82.dp, height = 60.dp)
                        .clickable(onClick = onBackToVinyl),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0C0C0E))
                            .border(0.8.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(15.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.85f)),
                        )
                    }
                    AlbumArtwork(
                        uri = song.albumArtUri,
                        contentDescription = song.album,
                        modifier = Modifier
                            .size(60.dp)
                            .shadow(5.dp, RoundedCornerShape(3.dp)),
                        cornerRadius = 3.dp,
                        iconSize = 22.dp,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = primaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.labelMedium,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (audioSpec.displayText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        AudioSpecStamp(
                            spec = audioSpec,
                            accentColor = activeLineColor,
                            outlineColor = outlineColor,
                            secondaryTextColor = secondaryTextColor,
                        )
                    }
                }

                if (lyrics.isNotEmpty()) {
                    val pillShape = RoundedCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .border(0.75.dp, outlineColor, pillShape)
                            .clickable(enabled = !isTranslatingLyrics, onClick = onTranslateLyrics)
                            .padding(horizontal = 9.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isTranslatingLyrics) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(13.dp),
                                strokeWidth = 1.6.dp,
                                color = accentColor,
                            )
                        } else {
                            Text(
                                text = "译",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDarkTheme) primaryTextColor else accentColor,
                            )
                        }
                    }
                }
            }

            }
            // 4. Fixed-Stage Auto-Sized Editorial Kinetic Typography Lyrics (tap play/pause, swipe skip)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(song.id) {
                        detectTapGestures(
                            onTap = {
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePlayPause()
                            },
                        )
                    }
                    .pointerInput(song.id) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                            onDragEnd = {
                                if (kotlin.math.abs(totalDrag) > 72f) {
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (totalDrag < 0f) onSkipNext() else onSkipPrevious()
                                }
                            },
                        )
                    }
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                val stageWidthPx = constraints.maxWidth
                val stageHeightPx = constraints.maxHeight

                if (lyrics.isEmpty() || activeIdx < 0) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "暂无同步歌词",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = lyricFamily,
                                fontStyle = lyricStyleItalic,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = activeLineColor,
                        )
                        Text(
                            text = "可在线匹配带时间轴的 .lrc 歌词或从本地导入",
                            style = MaterialTheme.typography.bodySmall,
                            color = secondaryTextColor,
                            textAlign = TextAlign.Center,
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(accentColor)
                                .clickable(onClick = onOpenLyricsSearch)
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                        ) {
                            Text(
                                text = "在线匹配 / 导入歌词",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                } else {
                    AnimatedContent(
                        targetState = activeIdx,
                        transitionSpec = {
                            val forward = targetState >= initialState
                            val enterSlide = slideInVertically(tween(380)) { if (forward) it / 6 else -it / 6 }
                            val exitSlide = slideOutVertically(tween(240)) { if (forward) -it / 6 else it / 6 }
                            (fadeIn(tween(380)) + enterSlide + scaleIn(tween(380), initialScale = 0.96f)) togetherWith
                                (fadeOut(tween(220)) + exitSlide)
                        },
                        label = "autoFitEditorialLyrics",
                        modifier = Modifier.fillMaxSize(),
                    ) { idx ->
                        val prevLine = lyrics.getOrNull(idx - 1)
                        val currLine = lyrics.getOrNull(idx)
                        val nextLine = lyrics.getOrNull(idx + 1)

                        val currentText = currLine?.primaryText.orEmpty()
                        val targetTextHeightPx = (stageHeightPx * 0.56f).toInt().coerceAtLeast(120)
                        val fittedFontSp = remember(currentText, stageWidthPx, targetTextHeightPx, lyricFamily, lyricStyleItalic) {
                            var candidate = if (isPhoneLandscapeLyrics) 38f else 64f
                            val minCandidate = if (isPhoneLandscapeLyrics) 18f else 24f
                            while (candidate >= minCandidate) {
                                val layout = textMeasurer.measure(
                                    text = currentText,
                                    style = TextStyle(
                                        fontFamily = lyricFamily,
                                        fontStyle = lyricStyleItalic,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = candidate.sp,
                                        lineHeight = (candidate * 1.18f).sp,
                                    ),
                                    constraints = Constraints(maxWidth = stageWidthPx),
                                )
                                if (layout.size.height <= targetTextHeightPx) {
                                    break
                                }
                                candidate -= 3f
                            }
                            candidate.coerceIn(minCandidate, if (isPhoneLandscapeLyrics) 38f else 64f)
                        }

                        val styledCurrent = remember(currentText, primaryTextColor, activeLineColor) {
                            val words = currentText.split(" ").filter { it.isNotBlank() }
                            buildAnnotatedString {
                                if (words.size >= 3) {
                                    val splitStart = 1
                                    val splitEnd = (words.size / 2 + 1).coerceAtMost(words.lastIndex)
                                    val part1 = words.subList(0, splitStart).joinToString(" ") + " "
                                    val part2 = words.subList(splitStart, splitEnd).joinToString(" ")
                                    val part3 = " " + words.subList(splitEnd, words.size).joinToString(" ")
                                    pushStyle(SpanStyle(color = primaryTextColor))
                                    append(part1)
                                    pop()
                                    pushStyle(SpanStyle(color = activeLineColor))
                                    append(part2)
                                    pop()
                                    pushStyle(SpanStyle(color = primaryTextColor))
                                    append(part3)
                                    pop()
                                } else if (currentText.length >= 4) {
                                    val midStart = currentText.length / 3
                                    val midEnd = (currentText.length * 2 / 3).coerceAtLeast(midStart + 1)
                                    pushStyle(SpanStyle(color = primaryTextColor))
                                    append(currentText.substring(0, midStart))
                                    pop()
                                    pushStyle(SpanStyle(color = activeLineColor))
                                    append(currentText.substring(midStart, midEnd))
                                    pop()
                                    pushStyle(SpanStyle(color = primaryTextColor))
                                    append(currentText.substring(midEnd))
                                    pop()
                                } else {
                                    pushStyle(SpanStyle(color = activeLineColor))
                                    append(currentText)
                                    pop()
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start,
                        ) {
                            if (prevLine != null) {
                                Text(
                                    text = prevLine.primaryText,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = lyricFamily,
                                        fontStyle = lyricStyleItalic,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 17.sp,
                                        lineHeight = 23.sp,
                                    ),
                                    color = secondaryTextColor.copy(alpha = 0.65f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clickable(enabled = prevLine.timeMs > 0L) { onSeekTo(prevLine.timeMs) }
                                        .padding(bottom = 12.dp),
                                )
                            }

                            Text(
                                text = styledCurrent,
                                style = TextStyle(
                                    fontFamily = lyricFamily,
                                    fontStyle = lyricStyleItalic,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = fittedFontSp.sp,
                                    lineHeight = (fittedFontSp * 1.18f).sp,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            val bottomNote = currLine?.secondaryText?.takeIf { it.isNotBlank() } ?: nextLine?.primaryText
                            if (!bottomNote.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = bottomNote,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontFamily = lyricFamily,
                                        fontStyle = lyricStyleItalic,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 17.sp,
                                        lineHeight = 23.sp,
                                    ),
                                    color = secondaryTextColor.copy(alpha = 0.80f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.clickable(enabled = nextLine != null) {
                                        nextLine?.let { onSeekTo(it.timeMs) }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            if (showOffsetBar) {
                Row(
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.75.dp, outlineColor, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "-0.5s",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onAdjustLyricOffset(-500L) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    val secStr = String.format(java.util.Locale.US, "%+.1fs", lyricOffsetMs / 1000f)
                    Text(
                        text = if (lyricOffsetMs == 0L) "0.0s" else secStr,
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryTextColor,
                        modifier = Modifier.clickable { onResetLyricOffset() },
                    )
                    Text(
                        text = "+0.5s",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onAdjustLyricOffset(500L) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // 5. Live Silk-Ribbon / Dot-Matrix Spectrum Waveform SeekBar (unified with Vinyl Study)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 8.dp),
            ) {
                LiveSpectrumWaveformSeekBar(
                    songId = song.id,
                    positionMs = positionMs,
                    durationMs = durationMs.coerceAtLeast(1L),
                    isPlaying = isPlaying,
                    spectrumBands = spectrumBands,
                    spectrumStyle = currentSpectrumStyle,
                    playedColor = if (isDarkTheme) lerp(primaryTextColor, accentColor, 0.30f) else primaryTextColor,
                    unplayedColor = secondaryTextColor.copy(alpha = 0.28f),
                    needleColor = accentColor,
                    timestampColor = secondaryTextColor,
                    onSeekTo = onSeekTo,
                )
            }
        }
    }
}

@Composable
private fun AudioSpecStamp(
    spec: AudioTechSpec,
    accentColor: Color,
    outlineColor: Color,
    secondaryTextColor: Color,
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.35f
    val hiResColor = if (isDark) Color(0xFFE6C896) else accentColor
    val hiResBg = if (isDark) hiResColor.copy(alpha = 0.12f) else accentColor.copy(alpha = 0.10f)
    val hiResBorder = if (isDark) hiResColor.copy(alpha = 0.62f) else accentColor.copy(alpha = 0.55f)
    val specBg = if (isDark) Color.White.copy(alpha = 0.07f) else Color.Transparent
    val specBorder = if (isDark) Color.White.copy(alpha = 0.24f) else outlineColor.copy(alpha = 0.85f)
    val specText = if (isDark) Color(0xFFEDE6DA).copy(alpha = 0.88f) else secondaryTextColor

    val stampShape = RoundedCornerShape(5.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (spec.isHiRes) {
            Box(
                modifier = Modifier
                    .clip(stampShape)
                    .background(hiResBg)
                    .border(0.7.dp, hiResBorder, stampShape)
                    .padding(horizontal = 6.dp, vertical = 1.5.dp),
            ) {
                Text(
                    text = "Hi-Res",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 12.sp),
                    color = hiResColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        Box(
            modifier = Modifier
                .clip(stampShape)
                .background(specBg)
                .border(0.7.dp, specBorder, stampShape)
                .padding(horizontal = 7.dp, vertical = 1.5.dp),
        ) {
            Text(
                text = spec.displayText,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, lineHeight = 12.sp),
                color = specText,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MinimalistCarModeView(
    song: Song,
    allSongs: List<Song>,
    dynamicAccent: Color,
    dynamicGlow: Color,
    playerState: PlayerUiState,
    durationMs: Long,
    activeLyricText: String,
    hapticEnabled: Boolean,
    onTogglePlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onExitCarMode: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    DisposableEffect(isDarkTheme) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = !isDarkTheme
            controller?.isAppearanceLightNavigationBars = !isDarkTheme
        }
    }

    // Dynamic color extracted dark automotive espresso/obsidian atmosphere (zero night glare)
    val bgTop by animateColorAsState(
        targetValue = lerp(Color(0xFF171311), dynamicAccent, 0.34f),
        animationSpec = tween(600),
        label = "carBgTop",
    )
    val bgMid by animateColorAsState(
        targetValue = lerp(Color(0xFF0E0C0B), dynamicAccent, 0.18f),
        animationSpec = tween(600),
        label = "carBgMid",
    )
    val bgBottom = Color(0xFF070606)
    val creamInk = Color(0xFFF6F2EA)
    val mutedInk = lerp(Color(0xFFAFA89D), dynamicGlow, 0.22f)
    val champagneGold = lerp(Color(0xFFE7C794), dynamicGlow, 0.42f)
    val playAccent by animateColorAsState(
        targetValue = lerp(Color(0xFFC24329), dynamicAccent, 0.32f),
        animationSpec = tween(500),
        label = "carPlayAccent",
    )

    // Neighbor songs for flanking sleeves on the vinyl shelf
    val prevSong = remember(song.id, allSongs) {
        if (allSongs.size <= 1) null
        else {
            val idx = allSongs.indexOfFirst { it.id == song.id }
            if (idx >= 0) allSongs[(idx - 1 + allSongs.size) % allSongs.size] else null
        }
    }
    val nextSong = remember(song.id, allSongs) {
        if (allSongs.size <= 1) null
        else {
            val idx = allSongs.indexOfFirst { it.id == song.id }
            if (idx >= 0) allSongs[(idx + 1) % allSongs.size] else null
        }
    }

    // Serene 14 deg/s real-dt vinyl rotation when playing
    var vinylAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playerState.isPlaying) {
        var lastNanos = 0L
        while (playerState.isPlaying) {
            withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = nanos
                vinylAngle = (vinylAngle + dt * 14f) % 360f
            }
        }
    }

    val shelfDragX = remember { Animatable(0f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to bgTop,
                    0.52f to bgMid,
                    1.0f to bgBottom,
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        val carMaxWidth = maxWidth
        val carMaxHeight = maxHeight
        val isWide = carMaxWidth > carMaxHeight

        // Soft dynamic-color overhead ambient glow behind the vinyl shelf
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    0.0f to dynamicGlow.copy(alpha = 0.28f),
                    0.46f to dynamicAccent.copy(alpha = 0.14f),
                    0.82f to Color.Transparent,
                    center = Offset(size.width * (if (isWide) 0.26f else 0.50f), size.height * (if (isWide) 0.48f else 0.34f)),
                    radius = size.maxDimension * 0.56f,
                ),
            )
        }

        @Composable
        fun CarVinylRecordShelf(
            coverSize: Dp,
            modifier: Modifier = Modifier,
        ) {
            val vinylSize = coverSize * 0.88f
            val vinylPeek = coverSize * 0.30f
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .height(coverSize + 36.dp)
                    .pointerInput(song.id) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onHorizontalDrag = { _, dragAmount ->
                                totalDrag += dragAmount
                                scope.launch { shelfDragX.snapTo((totalDrag * 0.42f).coerceIn(-96f, 96f)) }
                            },
                            onDragEnd = {
                                if (abs(totalDrag) > 68f) {
                                    if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (totalDrag < 0f) onSkipNext() else onSkipPrevious()
                                }
                                scope.launch { shelfDragX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                            },
                            onDragCancel = {
                                scope.launch { shelfDragX.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow)) }
                            },
                        )
                    },
                contentAlignment = Alignment.BottomCenter,
            ) {
                // Dark anodized back-rail lip behind the leaning sleeves
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .padding(bottom = 14.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0xFF23201E).copy(alpha = 0.90f),
                                1.0f to Color(0xFF0E0C0B),
                            ),
                        )
                        .border(0.6.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)),
                )

                // Flanking recessed Previous sleeve leaning softly on the left of the shelf
                if (prevSong != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 10.dp, bottom = 14.dp)
                            .size(coverSize * 0.72f)
                            .graphicsLayer {
                                rotationZ = -7.5f
                                alpha = 0.44f
                                translationX = shelfDragX.value * 0.35f
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .border(0.6.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp)),
                    ) {
                        AlbumArtwork(
                            uri = prevSong.albumArtUri,
                            contentDescription = prevSong.album,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 8.dp,
                            iconSize = 26.dp,
                        )
                    }
                }

                // Flanking recessed Next sleeve leaning softly on the right of the shelf
                if (nextSong != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 14.dp)
                            .size(coverSize * 0.72f)
                            .graphicsLayer {
                                rotationZ = 7.5f
                                alpha = 0.40f
                                translationX = shelfDragX.value * 0.35f
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp)),
                    ) {
                        AlbumArtwork(
                            uri = nextSong.albumArtUri,
                            contentDescription = nextSong.album,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 8.dp,
                            iconSize = 26.dp,
                        )
                    }
                }

                // Hero Front Sleeve + Peeking Spinning 180g Black Vinyl resting on the walnut shelf
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .offset { IntOffset(shelfDragX.value.roundToInt(), 0) }
                        .width(coverSize + vinylPeek)
                        .height(coverSize),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    // Warm dynamic-color ambient halo behind peeking vinyl
                    Canvas(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(vinylSize * 1.18f),
                    ) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                0.0f to dynamicGlow.copy(alpha = 0.36f),
                                0.56f to dynamicAccent.copy(alpha = 0.16f),
                                1.0f to Color.Transparent,
                            ),
                        )
                    }

                    // 180g matte-black vinyl disc peeking smoothly from right edge of the sleeve
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .size(vinylSize),
                    ) {
                        // Rotating grooves
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { rotationZ = vinylAngle },
                        ) {
                            val r = size.minDimension * 0.5f
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    0.0f to Color(0xFF0A0A0B),
                                    0.65f to Color(0xFF141416),
                                    0.88f to Color(0xFF212124),
                                    1.0f to Color(0xFF0A0A0C),
                                    center = c,
                                    radius = r,
                                ),
                                radius = r,
                                center = c,
                            )
                            for (g in 1..16) {
                                val frac = 0.42f + (g / 16f) * 0.52f
                                drawCircle(
                                    color = Color.White.copy(alpha = if (g % 3 == 0) 0.10f else 0.045f),
                                    radius = r * frac,
                                    center = c,
                                    style = Stroke(width = 0.8f),
                                )
                            }
                            drawCircle(
                                color = Color.White.copy(alpha = 0.18f),
                                radius = r - 0.8f,
                                center = c,
                                style = Stroke(width = 1.0f),
                            )
                        }
                        // Stationary studio anisotropic highlight sheen across the spinning vinyl
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension * 0.5f
                            val c = Offset(size.width * 0.5f, size.height * 0.5f)
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    0.00f to Color.Transparent,
                                    0.72f to Color.White.copy(alpha = 0.03f),
                                    0.84f to Color.White.copy(alpha = 0.22f),
                                    0.94f to Color.White.copy(alpha = 0.04f),
                                    1.00f to Color.Transparent,
                                    center = c,
                                ),
                                radius = r * 0.96f,
                                center = c,
                            )
                        }
                    }

                    // Hero front album sleeve
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(coverSize)
                            .shadow(24.dp, RoundedCornerShape(10.dp), ambientColor = Color.Black, spotColor = Color.Black)
                            .clip(RoundedCornerShape(10.dp))
                            .border(0.8.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(10.dp)),
                    ) {
                        AlbumArtwork(
                            uri = song.albumArtUri,
                            contentDescription = song.album,
                            modifier = Modifier.fillMaxSize(),
                            cornerRadius = 10.dp,
                            iconSize = 46.dp,
                        )
                    }
                }

                // Sculpted Dark Walnut Vinyl Display Shelf Ledge (front surface + top rim light + shadow)
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.95f)
                        .align(Alignment.BottomCenter),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Warm walnut top bevel + woodgrain ledge
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .shadow(14.dp, RoundedCornerShape(5.dp), ambientColor = Color.Black, spotColor = Color.Black)
                            .clip(RoundedCornerShape(5.dp))
                            .background(
                                Brush.verticalGradient(
                                    0.00f to Color(0xFF6B523F),
                                    0.22f to Color(0xFF4F3B2C),
                                    0.64f to Color(0xFF33251B),
                                    1.00f to Color(0xFF1A120D),
                                ),
                            )
                            .border(0.6.dp, champagneGold.copy(alpha = 0.24f), RoundedCornerShape(5.dp)),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp, vertical = 12.dp),
        ) {
            // Top bar: "车机模式 · 唱片架" frosted badge + "退出" capsule
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "车机模式 · 唱片架",
                        style = MaterialTheme.typography.labelMedium,
                        color = creamInk.copy(alpha = 0.80f),
                        fontWeight = FontWeight.Medium,
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.09f))
                        .border(0.9.dp, creamInk.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onExitCarMode)
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "退出",
                        style = MaterialTheme.typography.labelLarge,
                        color = creamInk,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            @Composable
            fun CarTransportButtons() {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Frosted dark glass Previous button
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    0.0f to Color.White.copy(alpha = 0.16f),
                                    1.0f to Color.White.copy(alpha = 0.07f),
                                ),
                            )
                            .border(0.9.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable {
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkipPrevious()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "上一首", tint = creamInk, modifier = Modifier.size(32.dp))
                    }

                    // Sculpted luminous dynamic-terracotta Play/Pause button
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .shadow(20.dp, CircleShape, ambientColor = playAccent, spotColor = playAccent)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    0.0f to lerp(playAccent, Color.White, 0.16f),
                                    0.72f to playAccent,
                                    1.0f to lerp(playAccent, Color.Black, 0.24f),
                                ),
                            )
                            .border(1.1.dp, champagneGold.copy(alpha = 0.42f), CircleShape)
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (playerState.isPlaying) "暂停" else "播放",
                            tint = Color.White,
                            modifier = Modifier.size(44.dp),
                        )
                    }

                    // Frosted dark glass Next button
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    0.0f to Color.White.copy(alpha = 0.16f),
                                    1.0f to Color.White.copy(alpha = 0.07f),
                                ),
                            )
                            .border(0.9.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .clickable {
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSkipNext()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "下一首", tint = creamInk, modifier = Modifier.size(32.dp))
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CarVinylRecordShelf(coverSize = min(carMaxWidth * 0.28f, carMaxHeight * 0.62f))
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = song.title,
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = creamInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = song.artist,
                                style = MaterialTheme.typography.titleMedium,
                                color = mutedInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                            if (activeLyricText.isNotBlank()) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = activeLyricText,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = champagneGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }

                        Column(modifier = Modifier.fillMaxWidth(0.92f)) {
                            ThinSeekBar(
                                positionMs = playerState.positionMs,
                                durationMs = durationMs,
                                activeLineColor = champagneGold,
                                accentColor = creamInk,
                                trackColor = Color.White.copy(alpha = 0.20f),
                                onSeekTo = onSeekTo,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(formatDuration(playerState.positionMs), style = MaterialTheme.typography.labelMedium, color = champagneGold.copy(alpha = 0.85f))
                                Text(formatDuration(playerState.durationMs), style = MaterialTheme.typography.labelMedium, color = mutedInk)
                            }
                        }

                        CarTransportButtons()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CarVinylRecordShelf(coverSize = min(carMaxWidth * 0.54f, carMaxHeight * 0.30f))

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = song.title,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = creamInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.titleMedium,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (activeLyricText.isNotBlank()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = activeLyricText,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                color = champagneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        ThinSeekBar(
                            positionMs = playerState.positionMs,
                            durationMs = durationMs,
                            activeLineColor = champagneGold,
                            accentColor = creamInk,
                            trackColor = Color.White.copy(alpha = 0.20f),
                            onSeekTo = onSeekTo,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(formatDuration(playerState.positionMs), style = MaterialTheme.typography.labelMedium, color = champagneGold.copy(alpha = 0.85f))
                            Text(formatDuration(playerState.durationMs), style = MaterialTheme.typography.labelMedium, color = mutedInk)
                        }
                    }

                    CarTransportButtons()
                }
            }
        }
    }
}


private class WaterRippleState(
    var age: Float = 0f,
    val maxAge: Float = 2.2f,
    val strength: Float = 0.5f,
    val shimmerStart: Float = 0f,
    val seed: Float = 0f,
)

private class InkMoteState(
    var ang: Float,
    var r: Float,
    val vr: Float,
    val vang: Float,
    val sizePx: Float,
    val isAccent: Boolean,
    var age: Float = 0f,
    val maxAge: Float = 1.4f,
)

@Composable
private fun RadialVinylSpectrumCanvas(
    spectrumStyle: SpectrumStyle,
    spectrumBands: FloatArray,
    isPlaying: Boolean,
    accentColor: Color,
    isDarkTheme: Boolean,
    discSize: androidx.compose.ui.unit.Dp,
) {
    val barCount = 72
    val smoothed = remember { FloatArray(barCount) { 0f } }
    val waterRipples = remember { mutableListOf<WaterRippleState>() }
    val inkMotes = remember { mutableListOf<InkMoteState>() }
    var rippleCooldown by remember { mutableFloatStateOf(0f) }
    var smoothedBeat by remember { mutableFloatStateOf(0f) }
    var phase by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, spectrumStyle) {
        var lastNanos = 0L
        var rng = 1337
        fun nextRand(): Float {
            rng = (rng * 1103515245 + 12345) and 0x7fffffff
            return (rng and 0xffff) / 65535f
        }
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now

                // Live real-time 256-pt FFT bands & bass-flux beatEnergy directly from AudioSpectrumBus
                val liveBands = AudioSpectrumBus.bands.value
                val liveBeat = if (isPlaying) AudioSpectrumBus.beatEnergy.value.coerceIn(0f, 1f) else 0f
                val beatCoeff = if (liveBeat > smoothedBeat) (dt * 36f).coerceIn(0.24f, 0.85f) else (dt * 7.5f).coerceIn(0.06f, 0.26f)
                smoothedBeat += (liveBeat - smoothedBeat) * beatCoeff

                phase += dt * (if (isPlaying) (0.72f + smoothedBeat * 1.45f) else 0.06f)

                val halfCount = barCount / 2
                val srcLen = liveBands.size.coerceAtLeast(1)
                for (i in 0 until barCount) {
                    val mirrorIdx = if (i < halfCount) i else (barCount - 1 - i)
                    val normPos = mirrorIdx.toFloat() / (halfCount - 1).coerceAtLeast(1)
                    val fIdx = (normPos * (srcLen - 1) * 0.88f).coerceIn(0f, (srcLen - 1).toFloat())
                    val i0 = fIdx.toInt()
                    val i1 = (i0 + 1).coerceAtMost(srcLen - 1)
                    val frac = fIdx - i0

                    val raw = if (isPlaying) {
                        val interp = (liveBands[i0] * (1f - frac) + liveBands[i1] * frac).coerceIn(0f, 1f)
                        (kotlin.math.sqrt(interp) * (1.05f + normPos * 0.35f)).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    // Snappy attack + lively bounce decay
                    val coeff = if (raw > smoothed[i]) (dt * 44f).coerceIn(0.28f, 0.86f) else (dt * 10.5f).coerceIn(0.08f, 0.32f)
                    smoothed[i] = smoothed[i] + (raw - smoothed[i]) * coeff
                }

                // Update Still Water Ripples (静水光涟)
                if (spectrumStyle == SpectrumStyle.DOT_MATRIX) {
                    rippleCooldown = (rippleCooldown - dt).coerceAtLeast(0f)
                    if (isPlaying && rippleCooldown <= 0f && waterRipples.size < 6) {
                        val strong = smoothedBeat > 0.30f
                        waterRipples.add(
                            WaterRippleState(
                                age = 0f,
                                maxAge = if (strong) 1.95f else 2.50f,
                                strength = if (strong) (0.62f + smoothedBeat * 0.38f).coerceAtMost(1f) else 0.44f,
                                shimmerStart = nextRand() * 6.283185f,
                                seed = nextRand() * 6.283185f,
                            ),
                        )
                        rippleCooldown = if (strong) 0.36f else 0.68f
                    }
                    val itR = waterRipples.iterator()
                    while (itR.hasNext()) {
                        val rp = itR.next()
                        rp.age += dt
                        if (rp.age >= rp.maxAge) itR.remove()
                    }
                } else if (waterRipples.isNotEmpty()) {
                    waterRipples.clear()
                }

                // Update Ink Mountain Motes (水墨声山 · 飞白微粒)
                if (spectrumStyle == SpectrumStyle.INK_MOUNTAIN) {
                    if (isPlaying && smoothedBeat > 0.40f && inkMotes.size < 20 && nextRand() < 0.45f) {
                        inkMotes.add(
                            InkMoteState(
                                ang = nextRand() * 6.283185f,
                                r = 0.25f + nextRand() * 0.35f,
                                vr = 0.28f + nextRand() * 0.34f,
                                vang = (nextRand() - 0.5f) * 0.24f,
                                sizePx = 1.2f + nextRand() * 1.6f,
                                isAccent = nextRand() < 0.55f,
                                age = 0f,
                                maxAge = 1.0f + nextRand() * 0.7f,
                            ),
                        )
                    }
                    val itM = inkMotes.iterator()
                    while (itM.hasNext()) {
                        val m = itM.next()
                        m.age += dt
                        if (m.age >= m.maxAge) {
                            itM.remove()
                        } else {
                            m.r += m.vr * dt
                            m.ang += m.vang * dt
                        }
                    }
                } else if (inkMotes.isNotEmpty()) {
                    inkMotes.clear()
                }

                frameTick++
            }
        }
    }

    // 3-Color System: Album Cover Dynamic Primary (luminance-guarded) + Lighter Cool Black (#383C42 / #C8CCD2) + Clean Cool Grey (#969BA3 / #737882)
    val primaryInk = if (isDarkTheme) Color(0xFFC8CCD2) else Color(0xFF383C42)
    val softInk = if (isDarkTheme) Color(0xFF737882) else Color(0xFF969BA3)
    val luma = 0.299f * accentColor.red + 0.587f * accentColor.green + 0.114f * accentColor.blue
    val poeticAccent = when {
        !isDarkTheme && luma > 0.62f -> androidx.compose.ui.graphics.lerp(accentColor, Color(0xFF383C42), 0.42f)
        isDarkTheme && luma < 0.36f -> androidx.compose.ui.graphics.lerp(accentColor, Color(0xFFE6E8EC), 0.45f)
        else -> accentColor
    }

    Canvas(modifier = Modifier.size(discSize * 1.54f)) {
        val tickRead = frameTick
        if (tickRead < 0) return@Canvas

        val cx = size.width / 2f
        val cy = size.height / 2f
        val discR = discSize.toPx() / 2f
        // Explicit First Ring with clean 12dp breathing gap outside the black vinyl disc
        val anchorR = discR + 12.dp.toPx()
        val maxSpan = ((size.minDimension / 2f) - anchorR - 6.dp.toPx()).coerceAtLeast(22.dp.toPx())
        val p = phase
        val beat = smoothedBeat

        // Whisper-soft outer gallery aura starting strictly outside anchorR
        val auraR = anchorR + maxSpan * (0.72f + beat * 0.26f)
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.Transparent,
                0.24f to poeticAccent.copy(alpha = (if (isDarkTheme) 0.13f else 0.06f) + beat * 0.08f),
                1.0f to Color.Transparent,
                center = Offset(cx, cy),
                radius = auraR.coerceAtLeast(anchorR + 8f),
            ),
            radius = auraR.coerceAtLeast(anchorR + 8f),
            center = Offset(cx, cy),
        )

        // ==================== FIRST RING (无刻度渐变色柔光定界环 · 封面主色 ↔ 浅墨黑 ↔ 清雅灰) ====================
        val haloOuterR = anchorR + 4.dp.toPx()
        val innerStop = ((anchorR - 4.dp.toPx()) / haloOuterR).coerceIn(0.1f, 0.92f)
        val midStop = (anchorR / haloOuterR).coerceIn(innerStop + 0.02f, 0.98f)
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.Transparent,
                innerStop to Color.Transparent,
                midStop to poeticAccent.copy(alpha = ((if (isDarkTheme) 0.22f else 0.15f) + beat * 0.14f).coerceIn(0f, 0.45f)),
                1.0f to Color.Transparent,
                center = Offset(cx, cy),
                radius = haloOuterR,
            ),
            radius = haloOuterR,
            center = Offset(cx, cy),
        )
        val ringAlpha = ((if (isDarkTheme) 0.84f else 0.76f) + beat * 0.16f).coerceIn(0f, 0.96f)
        // 4.5dp silky ceramic/enamel sweep-gradient boundary ring (matches approved mockup 1:1)
        drawCircle(
            brush = Brush.sweepGradient(
                0.00f to poeticAccent.copy(alpha = ringAlpha),
                0.30f to primaryInk.copy(alpha = if (isDarkTheme) 0.62f else 0.52f),
                0.56f to softInk.copy(alpha = if (isDarkTheme) 0.48f else 0.38f),
                0.80f to primaryInk.copy(alpha = if (isDarkTheme) 0.68f else 0.56f),
                1.00f to poeticAccent.copy(alpha = ringAlpha),
                center = Offset(cx, cy),
            ),
            radius = anchorR,
            center = Offset(cx, cy),
            style = Stroke(width = 4.5.dp.toPx()),
        )
        // Subtle 0.6dp glossy inner edge sheen for porcelain-like depth
        drawCircle(
            color = Color.White.copy(alpha = if (isDarkTheme) 0.18f else 0.42f),
            radius = anchorR - 1.6.dp.toPx(),
            center = Offset(cx, cy),
            style = Stroke(width = 0.65.dp.toPx()),
        )

        when (spectrumStyle) {
            SpectrumStyle.SILK_RIBBON -> {
                // 1. 流云丝带 · 围绕第一圈 360° 闭环交织双绸带（工笔细线描边 + EvenOdd 镂空不糊内圈）
                val segs = 96
                val ribbons = arrayOf(
                    // (dir, speed, baseOffDp, maxWDp, waveFreq, isAccent)
                    floatArrayOf( 1f, 0.22f, 2f, 18f, 5f, 0f),
                    floatArrayOf(-1f, 0.30f, 4f, 13f, 6f, 1f),
                )
                for (rIdx in ribbons.indices) {
                    val cfg = ribbons[rIdx]
                    val col = if (cfg[5] > 0.5f) poeticAccent else primaryInk
                    val fillA = if (cfg[5] > 0.5f) (if (isDarkTheme) 0.36f else 0.28f) else (if (isDarkTheme) 0.30f else 0.22f)
                    val edgeA = if (cfg[5] > 0.5f) (if (isDarkTheme) 0.90f else 0.82f) else (if (isDarkTheme) 0.82f else 0.72f)

                    val outerPts = Array(segs) { Offset.Zero }
                    val innerPts = Array(segs) { Offset.Zero }
                    for (s in 0 until segs) {
                        val t = s.toFloat() / segs
                        val ang = t * (2.0 * kotlin.math.PI) + p * cfg[1] * cfg[0]
                        val bIdx = (t * barCount).toInt().coerceIn(0, barCount - 1)
                        val sharpE = Math.pow(smoothed[bIdx].toDouble(), 1.15).toFloat()
                        val bounce = kotlin.math.sin(t * 2.0 * kotlin.math.PI * cfg[4] + p * 2.4 * cfg[0] + rIdx * 1.9).toFloat()
                        val swell = 0.42f + 0.58f * kotlin.math.abs(kotlin.math.cos(t * 2.0 * kotlin.math.PI * (cfg[4] - 2f) - p * 1.6 * cfg[0]).toFloat())
                        val floatDist = cfg[2].dp.toPx() + (0.08f + sharpE * 0.72f) * (maxSpan * 0.56f) * (0.55f + 0.45f * bounce)
                        val ribbonW = (2.5.dp.toPx() + sharpE * cfg[3].dp.toPx() + beat * 6.dp.toPx()) * swell

                        val rIn = anchorR + floatDist.coerceAtLeast(1f)
                        val rOut = rIn + ribbonW
                        val cosA = kotlin.math.cos(ang).toFloat()
                        val sinA = kotlin.math.sin(ang).toFloat()
                        innerPts[s] = Offset(cx + cosA * rIn, cy + sinA * rIn)
                        outerPts[s] = Offset(cx + cosA * rOut, cy + sinA * rOut)
                    }

                    val outerPath = Path().apply {
                        moveTo((outerPts[segs - 1].x + outerPts[0].x) / 2f, (outerPts[segs - 1].y + outerPts[0].y) / 2f)
                        for (s in 0 until segs) {
                            val c = outerPts[s]; val n = outerPts[(s + 1) % segs]
                            quadraticTo(c.x, c.y, (c.x + n.x) / 2f, (c.y + n.y) / 2f)
                        }
                        close()
                    }
                    val innerPath = Path().apply {
                        moveTo((innerPts[segs - 1].x + innerPts[0].x) / 2f, (innerPts[segs - 1].y + innerPts[0].y) / 2f)
                        for (s in 0 until segs) {
                            val c = innerPts[s]; val n = innerPts[(s + 1) % segs]
                            quadraticTo(c.x, c.y, (c.x + n.x) / 2f, (c.y + n.y) / 2f)
                        }
                        close()
                    }
                    val ribbonFillPath = Path().apply {
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                        addPath(outerPath)
                        addPath(innerPath)
                    }

                    drawPath(
                        path = ribbonFillPath,
                        brush = Brush.radialGradient(
                            0.0f to col.copy(alpha = fillA * 0.48f),
                            0.55f to col.copy(alpha = (fillA * (0.88f + beat * 0.35f)).coerceAtMost(0.68f)),
                            1.0f to col.copy(alpha = fillA * 0.12f),
                            center = Offset(cx, cy),
                            radius = (anchorR + maxSpan).coerceAtLeast(anchorR + 8f),
                        ),
                    )
                    drawPath(path = outerPath, color = col.copy(alpha = edgeA), style = Stroke(width = 0.90.dp.toPx()))
                    drawPath(path = innerPath, color = col.copy(alpha = edgeA * 0.45f), style = Stroke(width = 0.60.dp.toPx()))
                }
            }

            SpectrumStyle.HARMONIC_STRINGS -> {
                // 2. 声波年轮 · 4 条发丝级 360° 跳跃驻波音环（浅墨黑 + 封面主色 + 清雅灰）
                val segs = 112
                val ringCfgs = arrayOf(
                    // (bStartFrac, bEndFrac, offDp, strokeDp, alpha, colIdx, dir, freq)
                    floatArrayOf(0.00f, 0.25f, 3f,  1.10f, 0.84f, 0f,  1f, 6f),
                    floatArrayOf(0.22f, 0.58f, 9f,  0.95f, 0.94f, 1f, -1f, 8f),
                    floatArrayOf(0.55f, 0.92f, 15f, 0.72f, 0.76f, 2f,  1f, 10f),
                    floatArrayOf(0.10f, 0.45f, 21f, 0.58f, 0.50f, 2f, -1f, 12f),
                )
                for (ring in ringCfgs.indices) {
                    val cfg = ringCfgs[ring]
                    val sB = (cfg[0] * (barCount / 2)).toInt()
                    val eB = (cfg[1] * (barCount / 2)).toInt().coerceAtLeast(sB + 1)
                    var sum = 0f
                    for (k in sB until eB) sum += smoothed[k]
                    val bandAvg = (sum / (eB - sB)).coerceIn(0f, 1f)
                    val col = when (cfg[5].toInt()) {
                        1 -> poeticAccent
                        2 -> softInk
                        else -> primaryInk
                    }

                    val pts = Array(segs) { s ->
                        val t = s.toFloat() / segs
                        val ang = t * (2.0 * kotlin.math.PI) + p * (0.14 + ring * 0.05) * cfg[6]
                        val bIdx = (t * barCount).toInt().coerceIn(0, barCount - 1)
                        val localE = Math.pow(smoothed[bIdx].toDouble(), 1.15).toFloat()
                        val wave = kotlin.math.sin(t * 2.0 * kotlin.math.PI * cfg[7] + p * (2.6 + ring * 0.55) * cfg[6]).toFloat()
                        val overtone = kotlin.math.cos(t * 2.0 * kotlin.math.PI * (cfg[7] + 3f) - p * 1.9 * cfg[6]).toFloat() * 0.35f
                        val disp = ((0.06f + bandAvg * 0.28f + localE * 0.72f) * (maxSpan * 0.78f) * (0.50f + 0.50f * (wave + overtone) * 0.78f)).coerceAtLeast(0f)
                        val r = anchorR + cfg[2].dp.toPx() + disp
                        Offset(cx + kotlin.math.cos(ang).toFloat() * r, cy + kotlin.math.sin(ang).toFloat() * r)
                    }
                    val path = Path().apply {
                        moveTo((pts[segs - 1].x + pts[0].x) / 2f, (pts[segs - 1].y + pts[0].y) / 2f)
                        for (s in 0 until segs) {
                            val c = pts[s]; val n = pts[(s + 1) % segs]
                            quadraticTo(c.x, c.y, (c.x + n.x) / 2f, (c.y + n.y) / 2f)
                        }
                        close()
                    }
                    drawPath(
                        path = path,
                        color = col.copy(alpha = (cfg[4] * (0.58f + bandAvg * 0.42f)).coerceIn(0f, 0.96f)),
                        style = Stroke(width = cfg[3].dp.toPx()),
                    )
                }
            }

            SpectrumStyle.DOT_MATRIX -> {
                // 3. 静水光涟 · 从第一圈向外荡开的 360° 细腻液态水波 + 封面主色微澜
                val segs = 96
                for (rp in waterRipples) {
                    val prog = (rp.age / rp.maxAge).coerceIn(0f, 1f)
                    val ease = 1f - Math.pow((1f - prog).toDouble(), 2.2).toFloat()
                    val baseRingR = anchorR + 1.5.dp.toPx() + ease * maxSpan
                    val fade = kotlin.math.sin((prog * 6.0f).coerceAtMost(1f) * (kotlin.math.PI / 2.0)).toFloat() *
                        Math.pow((1f - prog).toDouble(), 1.45).toFloat()

                    val pts = Array(segs) { s ->
                        val t = s.toFloat() / segs
                        val ang = t * (2.0 * kotlin.math.PI)
                        val bIdx = (t * barCount).toInt().coerceIn(0, barCount - 1)
                        val fluid = Math.pow(smoothed[bIdx].toDouble(), 1.15).toFloat() * 5.2.dp.toPx() * (1f - prog * 0.45f) +
                            kotlin.math.sin(ang * 6.0 + rp.seed + p * 2.2).toFloat() * (1.2.dp.toPx() * (1f - prog))
                        val r = baseRingR + fluid
                        Offset(cx + kotlin.math.cos(ang).toFloat() * r, cy + kotlin.math.sin(ang).toFloat() * r)
                    }
                    val path = Path().apply {
                        moveTo((pts[segs - 1].x + pts[0].x) / 2f, (pts[segs - 1].y + pts[0].y) / 2f)
                        for (s in 0 until segs) {
                            val c = pts[s]; val n = pts[(s + 1) % segs]
                            quadraticTo(c.x, c.y, (c.x + n.x) / 2f, (c.y + n.y) / 2f)
                        }
                        close()
                    }
                    drawPath(
                        path = path,
                        color = softInk.copy(alpha = ((if (isDarkTheme) 0.18f else 0.14f) * fade * rp.strength).coerceIn(0f, 0.45f)),
                        style = Stroke(width = 2.0.dp.toPx() * (1f - prog * 0.35f)),
                    )
                    drawPath(
                        path = path,
                        color = primaryInk.copy(alpha = ((if (isDarkTheme) 0.56f else 0.44f) * fade * rp.strength).coerceIn(0f, 0.78f)),
                        style = Stroke(width = 0.80.dp.toPx() * (1f - prog * 0.30f)),
                    )

                    val gSegs = 22
                    val glintStart = rp.shimmerStart.toDouble() + prog * 0.85
                    val glintSpan = 1.25
                    var prevG: Offset? = null
                    for (g in 0..gSegs) {
                        val u = g.toFloat() / gSegs
                        val tap = kotlin.math.sin(u * kotlin.math.PI).toFloat().coerceAtLeast(0f)
                        val ang = glintStart + u * glintSpan
                        val normAng = (((ang % (2.0 * kotlin.math.PI)) + 2.0 * kotlin.math.PI) % (2.0 * kotlin.math.PI)) / (2.0 * kotlin.math.PI)
                        val bIdx = (normAng * barCount).toInt().coerceIn(0, barCount - 1)
                        val fluid = Math.pow(smoothed[bIdx].toDouble(), 1.15).toFloat() * 5.2.dp.toPx() * (1f - prog * 0.45f) +
                            kotlin.math.sin(ang * 6.0 + rp.seed + p * 2.2).toFloat() * (1.2.dp.toPx() * (1f - prog))
                        val r = baseRingR + fluid
                        val pt = Offset(cx + kotlin.math.cos(ang).toFloat() * r, cy + kotlin.math.sin(ang).toFloat() * r)
                        if (prevG != null) {
                            drawLine(
                                color = poeticAccent.copy(alpha = (0.78f * fade * tap * rp.strength).coerceIn(0f, 0.90f)),
                                start = prevG,
                                end = pt,
                                strokeWidth = 1.0.dp.toPx() * tap,
                                cap = StrokeCap.Round,
                            )
                        }
                        prevG = pt
                    }
                }
            }

            SpectrumStyle.INK_MOUNTAIN -> {
                // 4. 水墨声山 · 围绕第一圈向外拔起的 360° 宋画水墨远山（内圈 EvenOdd 彻底镂空留白 + 封面主色细脊）
                val samples = 96
                val scales = floatArrayOf(1.04f, 0.78f, 0.52f)
                val innerCutout = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(cx - anchorR, cy - anchorR, cx + anchorR, cy + anchorR))
                }
                for (layer in 0 until 3) {
                    val sc = scales[layer]
                    val rotShift = p * (0.12 + layer * 0.05) * (if (layer == 1) -1.0 else 1.0)
                    val pts = Array(samples) { s ->
                        val t = s.toFloat() / samples
                        val ang = t * (2.0 * kotlin.math.PI) + rotShift
                        val bIdx = (t * barCount).toInt().coerceIn(0, barCount - 1)
                        val sharpFft = Math.pow(smoothed[bIdx].toDouble(), 1.15).toFloat()
                        val ridge = 0.48f + 0.52f * kotlin.math.abs(kotlin.math.sin(t * 2.0 * kotlin.math.PI * (4 + layer * 2) + p * (0.85 + layer * 0.25) * (if (layer == 1) -1.0 else 1.0)).toFloat())
                        val h = (3.dp.toPx() + (0.10f + sharpFft * 0.96f + beat * 0.26f) * maxSpan * 0.96f * ridge) * sc
                        val r = anchorR + h
                        Offset(cx + kotlin.math.cos(ang).toFloat() * r, cy + kotlin.math.sin(ang).toFloat() * r)
                    }
                    val outerPath = Path().apply {
                        moveTo((pts[samples - 1].x + pts[0].x) / 2f, (pts[samples - 1].y + pts[0].y) / 2f)
                        for (s in 0 until samples) {
                            val c = pts[s]; val n = pts[(s + 1) % samples]
                            quadraticTo(c.x, c.y, (c.x + n.x) / 2f, (c.y + n.y) / 2f)
                        }
                        close()
                    }
                    val fillPath = Path().apply {
                        fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd
                        addPath(outerPath)
                        addPath(innerCutout)
                    }

                    val washR = anchorR + maxSpan * sc
                    val innerA = when (layer) {
                        0 -> if (isDarkTheme) 0.26f else 0.20f
                        1 -> if (isDarkTheme) 0.38f else 0.30f
                        else -> if (isDarkTheme) 0.50f else 0.40f
                    }
                    val layerCol = if (layer == 0) softInk else primaryInk
                    drawPath(
                        path = fillPath,
                        brush = Brush.radialGradient(
                            0.0f to layerCol.copy(alpha = innerA),
                            0.68f to layerCol.copy(alpha = innerA * 0.40f),
                            1.0f to Color.Transparent,
                            center = Offset(cx, cy),
                            radius = washR.coerceAtLeast(anchorR + 8f),
                        ),
                    )
                    when (layer) {
                        0 -> drawPath(path = outerPath, color = softInk.copy(alpha = (0.42f + beat * 0.28f).coerceIn(0f, 0.78f)), style = Stroke(width = 0.75.dp.toPx()))
                        1 -> drawPath(path = outerPath, color = poeticAccent.copy(alpha = (0.74f + beat * 0.24f).coerceIn(0f, 0.96f)), style = Stroke(width = 1.0.dp.toPx()))
                        else -> drawPath(path = outerPath, color = primaryInk.copy(alpha = (0.46f + beat * 0.24f).coerceIn(0f, 0.78f)), style = Stroke(width = 0.72.dp.toPx()))
                    }
                }

                for (m in inkMotes) {
                    val mp = (m.age / m.maxAge).coerceIn(0f, 1f)
                    val a = (kotlin.math.sin(mp * kotlin.math.PI).toFloat() * 0.88f).coerceIn(0f, 0.92f)
                    val rr = anchorR + m.r * maxSpan
                    drawCircle(
                        color = (if (m.isAccent) poeticAccent else primaryInk).copy(alpha = a),
                        radius = (m.sizePx * (1f - mp * 0.3f)).dp.toPx() * 0.70f,
                        center = Offset(cx + kotlin.math.cos(m.ang.toDouble()).toFloat() * rr, cy + kotlin.math.sin(m.ang.toDouble()).toFloat() * rr),
                    )
                }
            }
        }
    }
}
