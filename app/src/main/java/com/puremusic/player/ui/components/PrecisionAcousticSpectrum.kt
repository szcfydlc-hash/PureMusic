package com.puremusic.player.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.puremusic.player.data.model.SpectrumStyle
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

private data class ChladniGrain(
    val theta: Float,
    val u: Float,
    val sizeMul: Float,
    val tint: Float,
)

private val CHLADNI_GRAINS: List<ChladniGrain> = Random(20261206).let { rng ->
    List(1400) {
        ChladniGrain(
            theta = rng.nextFloat() * (2f * PI.toFloat()),
            u = rng.nextFloat() * 2f - 1f,
            sizeMul = 0.8f + rng.nextFloat() * 1.15f,
            tint = rng.nextFloat(),
        )
    }
}

private fun sampleInterpolatedBand(
    bands: FloatArray,
    fraction: Float,
    isPlaying: Boolean,
    gain: Float,
): Float {
    if (!isPlaying || bands.isEmpty()) return 0.08f
    val wrapped = ((fraction % 1f) + 1f) % 1f
    val fIdx = wrapped * (bands.size - 1).coerceAtLeast(1)
    val i0 = fIdx.toInt().coerceIn(0, bands.lastIndex)
    val i1 = (i0 + 1).coerceAtMost(bands.lastIndex)
    val t = fIdx - i0
    val raw = bands[i0] * (1f - t) + bands[i1] * t
    return (0.10f + raw * gain * 0.90f).coerceIn(0.05f, 1.15f)
}

/**
 * Unified 4-style precision acoustic radial spectrum renderer shared across both
 * paper/ink mosaic decks and machined modular turntable decks.
 */
fun DrawScope.drawPrecisionAcousticSpectrum(
    style: SpectrumStyle,
    center: Offset,
    discRadiusPx: Float,
    bands: FloatArray,
    isPlaying: Boolean,
    timeSec: Float,
    inkColor: Color,
    accentColor: Color,
    isDark: Boolean,
    gain: Float = 1f,
) {
    if (size.width <= 4f || size.height <= 4f || discRadiusPx <= 2f) return
    val rawSpan = minOf(size.width, size.height) / 2f - discRadiusPx - 3.dp.toPx()
    val maxSpanBound = maxOf(8.dp.toPx(), discRadiusPx * 1.15f)
    val minSpanBound = minOf(6.dp.toPx(), maxSpanBound)
    val radialSpan = rawSpan.coerceIn(minSpanBound, maxSpanBound)
    val isMini = radialSpan < 26.dp.toPx()
    val effectiveInk = if (isDark) inkColor else Color(0xFF111110)
    val cx = center.x
    val cy = center.y

    var energySum = 0f
    if (isPlaying && bands.isNotEmpty()) {
        for (k in bands.indices) energySum += bands[k].coerceIn(0f, 1f)
        energySum = (energySum / bands.size) * gain
    } else {
        energySum = 0.08f
    }
    val avgEnergy = energySum.coerceIn(0.05f, 1.0f)

    when (style) {
        SpectrumStyle.SILK_RIBBON -> {
            // 01 · 环形地震仪 (Seismograph Ink Trace + Live Stylus Needle)
            val baseR = discRadiusPx + radialSpan * 0.52f
            val ringFracs = floatArrayOf(0.18f, 0.52f, 0.82f, 0.95f)
            for (idx in ringFracs.indices) {
                val r = discRadiusPx + radialSpan * ringFracs[idx]
                drawCircle(
                    color = effectiveInk.copy(alpha = if (!isDark) (if (idx == 1) 0.28f else 0.16f) else (if (idx == 1) 0.20f else 0.10f)),
                    radius = r,
                    center = center,
                    style = Stroke(width = if (isMini) 0.55.dp.toPx() else (if (idx == 3) 1.25.dp.toPx() else 0.75.dp.toPx())),
                )
            }
            val dotRingR = discRadiusPx + radialSpan * 0.89f
            for (k in 0 until 24) {
                val a = (k / 24f) * (2f * PI.toFloat())
                val cA = cos(a.toDouble()).toFloat()
                val sA = sin(a.toDouble()).toFloat()
                drawCircle(
                    color = effectiveInk.copy(alpha = if (!isDark) (if (k % 6 == 0) 0.62f else 0.34f) else (if (k % 6 == 0) 0.45f else 0.22f)),
                    radius = if (isMini) (if (k % 6 == 0) 0.8.dp.toPx() else 0.45.dp.toPx()) else (if (k % 6 == 0) 1.5.dp.toPx() else 0.8.dp.toPx()),
                    center = Offset(cx + cA * dotRingR, cy + sA * dotRingR),
                )
            }

            val headAngle = -PI.toFloat() / 2f + ((timeSec * 0.45f) % (2f * PI.toFloat()))
            val steps = if (isMini) 120 else 280
            val tracePath = Path()
            val activeSwing = radialSpan * 0.42f
            for (s in 0..steps) {
                val tFrac = s.toFloat() / steps
                val a = headAngle - tFrac * (2f * PI.toFloat())
                val env = if (tFrac < 0.62f) sin((tFrac / 0.62f) * PI.toFloat()) else 0.08f
                val b = sampleInterpolatedBand(bands, tFrac * 0.75f, isPlaying, gain)
                val jitter = sin((s * 0.95f + timeSec * 8f).toDouble()).toFloat() *
                    cos((s * 0.43f - timeSec * 5f).toDouble()).toFloat()
                val amp = if (isPlaying) (0.12f + b * 0.88f) * activeSwing else activeSwing * 0.14f
                val r = baseR + jitter * amp * env
                val x = cx + cos(a.toDouble()).toFloat() * r
                val y = cy + sin(a.toDouble()).toFloat() * r
                if (s == 0) tracePath.moveTo(x, y) else tracePath.lineTo(x, y)
            }
            drawPath(
                path = tracePath,
                color = effectiveInk.copy(alpha = if (!isDark) 0.94f else 0.86f),
                style = Stroke(width = if (isMini) 0.8.dp.toPx() else 1.35.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            val hx = cx + cos(headAngle.toDouble()).toFloat() * baseR
            val hy = cy + sin(headAngle.toDouble()).toFloat() * baseR
            drawCircle(
                color = accentColor.copy(alpha = 0.34f),
                radius = if (isMini) 3.4.dp.toPx() else 7.dp.toPx(),
                center = Offset(hx, hy),
                style = Stroke(width = if (isMini) 0.85.dp.toPx() else 1.4.dp.toPx()),
            )
            drawCircle(
                color = accentColor,
                radius = if (isMini) 1.9.dp.toPx() else 3.8.dp.toPx(),
                center = Offset(hx, hy),
            )
        }

        SpectrumStyle.DOT_MATRIX -> {
            // 02 · 克拉尼声学沙纹漩涡 (Chladni Acoustic Sand Vortex — differential shear + 12 spiral nodal arms)
            val outerRingR = discRadiusPx + radialSpan * 0.94f
            drawCircle(
                color = effectiveInk.copy(alpha = if (!isDark) 0.22f else 0.16f),
                radius = outerRingR,
                center = center,
                style = Stroke(width = 0.85.dp.toPx()),
            )
            if (!isMini) {
                val dotRingR = outerRingR + 3.dp.toPx()
                for (d in 0 until 4) {
                    val da = d * (PI.toFloat() / 2f) - PI.toFloat() / 2f
                    drawCircle(
                        color = effectiveInk.copy(alpha = if (!isDark) 0.50f else 0.35f),
                        radius = 1.25.dp.toPx(),
                        center = Offset(cx + cos(da.toDouble()).toFloat() * dotRingR, cy + sin(da.toDouble()).toFloat() * dotRingR),
                    )
                }
            }

            val midR = discRadiusPx + radialSpan * 0.50f
            val bandHalf = radialSpan * 0.38f
            val baseSpin = timeSec * 0.28f
            val spiralTwist = 1.15f
            val petalFreq = 12f
            val radialCycles = 2.4f + avgEnergy * 2.2f
            val baseDotPx = (radialSpan * 0.022f).coerceIn(0.85.dp.toPx(), 1.8.dp.toPx())
            val grainCount = if (isMini) 480 else CHLADNI_GRAINS.size

            for (idx in 0 until grainCount) {
                val pt = CHLADNI_GRAINS[idx]
                val normU = (pt.u + 1f) * 0.5f // 0 (inner) .. 1 (outer)
                val spin = baseSpin * (1.28f - normU * 0.46f)
                val angle = pt.theta + spin + normU * spiralTwist

                val b = sampleInterpolatedBand(bands, pt.theta / (2f * PI.toFloat()), isPlaying, gain)
                val wave = sin((petalFreq * (pt.theta - normU * spiralTwist * 0.45f) + sin((timeSec * 0.7f).toDouble()).toFloat() * 0.45f).toDouble()).toFloat() *
                    cos((pt.u * PI.toFloat() * radialCycles).toDouble()).toFloat()
                val r = midR + pt.u * bandHalf * (0.84f + b * 0.24f) - wave * (bandHalf * (0.20f + b * 0.32f))
                val x = cx + cos(angle.toDouble()).toFloat() * r
                val y = cy + sin(angle.toDouble()).toFloat() * r
                val nearNode = abs(wave) < 0.36f
                val color = if (pt.tint > 0.88f && nearNode) {
                    accentColor.copy(alpha = (0.60f + avgEnergy * 0.36f).coerceIn(0.50f, 0.96f))
                } else {
                    val sandInk = if (nearNode) androidx.compose.ui.graphics.lerp(effectiveInk, accentColor, 0.22f) else effectiveInk
                    sandInk.copy(alpha = if (!isDark) (if (nearNode) 0.88f else 0.22f) else (if (nearNode) 0.78f else 0.18f))
                }
                drawCircle(
                    color = color,
                    radius = (baseDotPx * pt.sizeMul) * 0.5f,
                    center = Offset(x, y),
                )
            }
        }

        SpectrumStyle.INK_MOUNTAIN -> {
            // 03 · 星盘游丝缩略图 (Guilloché Moiré Engine-Turned Engraving Miniature Preview)
            val ink = if (isDark) Color(0xFFDCD3C2) else Color(0xFF222220)
            val copper = accentColor
            val rIn = discRadiusPx + radialSpan * 0.10f
            val rOut = discRadiusPx + radialSpan * 0.86f
            val bandW = (rOut - rIn).coerceAtLeast(4f)
            val rFrame1 = discRadiusPx + radialSpan * 0.91f
            val rFrame2 = discRadiusPx + radialSpan * 0.97f

            drawCircle(
                color = ink.copy(alpha = if (isDark) 0.45f else 0.35f),
                radius = discRadiusPx + radialSpan * 0.06f,
                center = center,
                style = Stroke(width = 0.55.dp.toPx()),
            )
            drawCircle(
                color = ink.copy(alpha = if (isDark) 0.36f else 0.28f),
                radius = rFrame1,
                center = center,
                style = Stroke(width = 0.5.dp.toPx()),
            )
            drawCircle(
                color = ink.copy(alpha = if (isDark) 0.24f else 0.18f),
                radius = rFrame2,
                center = center,
                style = Stroke(width = 0.45.dp.toPx()),
            )

            // 12 o'clock copper micro-index
            drawLine(
                color = copper,
                start = Offset(cx, cy - discRadiusPx - radialSpan * 0.02f),
                end = Offset(cx, cy - discRadiusPx - radialSpan * 0.10f),
                strokeWidth = 1.0.dp.toPx(),
                cap = StrokeCap.Round,
            )

            val miniRings = 8
            val miniSteps = 64
            val amp = bandW * (0.14f + avgEnergy * 0.08f)
            val strokeW = 0.45.dp.toPx()
            val miniPath = Path()
            for (layer in 0 until 2) {
                val sign = if (layer == 0) 1f else -1f
                val rot = if (layer == 0) timeSec * 0.18f else -timeSec * 0.14f + PI.toFloat()
                for (k in 0 until miniRings) {
                    val u = k.toFloat() / (miniRings - 1).coerceAtLeast(1)
                    val baseR = rIn + u * bandW
                    val env = sin((u * PI).toDouble()).toFloat().coerceAtLeast(0f).pow(0.45f)
                    val phase = rot + sign * u * 2.15f
                    miniPath.reset()
                    for (s in 0..miniSteps) {
                        val a = (s.toDouble() / miniSteps) * (2.0 * PI) - PI / 2.0
                        val r = baseR + amp * env * cos((8.0 * a + phase)).toFloat()
                        val px = cx + cos(a).toFloat() * r
                        val py = cy + sin(a).toFloat() * r
                        if (s == 0) miniPath.moveTo(px, py) else miniPath.lineTo(px, py)
                    }
                    miniPath.close()
                    drawPath(
                        path = miniPath,
                        color = ink.copy(alpha = if (isDark) 0.52f else 0.56f),
                        style = Stroke(width = strokeW),
                    )
                }
            }
        }

        SpectrumStyle.HARMONIC_STRINGS -> {
            // 04 · 精密张力琴弦 (1:1 HTML Preview Parity: Dynamic Band Normalization + 144 Quivering Strings + 72-Tooth Wave + 3-Ring Dial)
            val ringR = discRadiusPx + radialSpan * 0.84f
            val rStart = (discRadiusPx - 1.dp.toPx()).coerceAtLeast(4f)
            val rEnd = (ringR - 2.5.dp.toPx()).coerceAtLeast(rStart + 4f)
            val strCount = if (isMini) 56 else 144

            // Per-frame dynamic band peak normalization so real songs match the HTML preview's vivid 0.30..0.98 energy sweep
            var framePeak = 0.20f
            if (isPlaying && bands.isNotEmpty()) {
                for (k in bands.indices) {
                    val v = bands[k].coerceIn(0f, 1f)
                    if (v > framePeak) framePeak = v
                }
            }
            val normScale = 1f / framePeak.coerceAtLeast(0.20f)
            fun samplePreviewBand(frac: Float): Float {
                if (!isPlaying || bands.isEmpty()) return 0.08f
                val wrapped = ((frac % 1f) + 1f) % 1f
                // Mirror across 3 zones so bass/mid/treble evenly energize the full 360° ring like the HTML preview
                val tri = ((wrapped * 3f) % 2f).let { if (it <= 1f) it else 2f - it }
                val fIdx = tri * (bands.size - 1).coerceAtLeast(1) * 0.88f
                val i0 = fIdx.toInt().coerceIn(0, bands.lastIndex)
                val i1 = (i0 + 1).coerceAtMost(bands.lastIndex)
                val t = fIdx - i0
                val raw = (bands[i0] * (1f - t) + bands[i1] * t).coerceIn(0f, 1f)
                val lifted = kotlin.math.sqrt((raw * normScale).coerceIn(0f, 1f))
                return (0.24f + lifted * gain * 0.74f).coerceIn(0.08f, 1.05f)
            }

            // 1. 144 Quivering Radial Tension Strings + Scheme 1 Precision Tip Luminescence
            val strPath = Path()
            val pearlCoreColor = if (isDark) Color(0xFFFFF4E6) else accentColor
            for (i in 0 until strCount) {
                val frac = i.toFloat() / strCount
                val a = frac * (2f * PI.toFloat()) - PI.toFloat() / 2f
                val b = samplePreviewBand(frac)
                val cosA = cos(a.toDouble()).toFloat()
                val sinA = sin(a.toDouble()).toFloat()
                val nx = -sinA
                val ny = cosA
                val energy = ((b - 0.18f) / 0.82f).coerceIn(0f, 1f)
                val pluckAmp = if (isPlaying) {
                    sin((timeSec * 24f + i * 1.37f).toDouble()).toFloat() * energy * (radialSpan * 0.095f)
                } else {
                    0f
                }
                val hotZone = ((energy - 0.38f) / 0.62f).coerceIn(0f, 1f)
                val stringColor = if (hotZone > 0.14f) {
                    accentColor.copy(alpha = (0.48f + hotZone * 0.50f).coerceIn(0f, 0.98f))
                } else {
                    effectiveInk.copy(alpha = if (!isDark) (0.50f + energy * 0.30f).coerceIn(0.46f, 0.84f) else (0.34f + energy * 0.26f).coerceIn(0.28f, 0.68f))
                }
                val stringWidth = if (isMini) 0.55.dp.toPx() else (if (hotZone > 0.14f) (1.0f + hotZone * 0.45f).dp.toPx() else 0.75.dp.toPx())

                if (abs(pluckAmp) < 0.15f) {
                    drawLine(
                        color = stringColor,
                        start = Offset(cx + cosA * rStart, cy + sinA * rStart),
                        end = Offset(cx + cosA * rEnd, cy + sinA * rEnd),
                        strokeWidth = stringWidth,
                    )
                } else {
                    strPath.reset()
                    val segs = 5
                    for (s in 0..segs) {
                        val t = s.toFloat() / segs
                        val r = rStart + (rEnd - rStart) * t
                        val env = sin((t * PI.toFloat()).toDouble()).toFloat()
                        val x = cx + cosA * r + nx * pluckAmp * env
                        val y = cy + sinA * r + ny * pluckAmp * env
                        if (s == 0) strPath.moveTo(x, y) else strPath.lineTo(x, y)
                    }
                    if (!isMini && hotZone > 0.22f) {
                        drawPath(
                            path = strPath,
                            color = accentColor.copy(alpha = (hotZone * 0.24f).coerceIn(0f, 0.30f)),
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                    drawPath(path = strPath, color = stringColor, style = Stroke(width = stringWidth, cap = StrokeCap.Round))
                }

                // Precision warm anchor pearl at outer rim on hot plucked strings
                if (!isMini && isPlaying && hotZone > 0.22f) {
                    val tipCenter = Offset(cx + cosA * rEnd, cy + sinA * rEnd)
                    drawCircle(
                        color = accentColor.copy(alpha = (hotZone * 0.26f).coerceIn(0f, 0.32f)),
                        radius = (3.2f * (0.7f + hotZone * 0.45f)).dp.toPx(),
                        center = tipCenter,
                    )
                    drawCircle(
                        color = pearlCoreColor.copy(alpha = 0.92f),
                        radius = 1.2.dp.toPx(),
                        center = tipCenter,
                    )
                }
            }

            // 2. Single-pass 72-Tooth + 24-Tooth Quivering Resonance Filament (halved trig work, identical visuals)
            val tracePts = if (isMini) 96 else 240
            val midR = rStart + (rEnd - rStart) * 0.54f
            val waveX = FloatArray(tracePts + 1)
            val waveY = FloatArray(tracePts + 1)
            val waveB = FloatArray(tracePts + 1)
            strPath.reset()
            for (i in 0..tracePts) {
                val frac = i.toFloat() / tracePts
                val a = frac * (2f * PI.toFloat()) - PI.toFloat() / 2f
                val b = samplePreviewBand(frac)
                val ripple = if (isPlaying) {
                    sin((a * 72f + timeSec * 9.5f).toDouble()).toFloat() * (radialSpan * (0.030f + b * 0.115f)) +
                        cos((a * 24f - timeSec * 4.2f).toDouble()).toFloat() * (radialSpan * (0.018f + b * 0.058f))
                } else {
                    0f
                }
                val r = midR + ripple
                val x = cx + cos(a.toDouble()).toFloat() * r
                val y = cy + sin(a.toDouble()).toFloat() * r
                waveX[i] = x
                waveY[i] = y
                waveB[i] = b
                if (i == 0) strPath.moveTo(x, y) else strPath.lineTo(x, y)
            }
            strPath.close()
            drawPath(
                path = strPath,
                color = effectiveInk.copy(alpha = if (!isDark) 0.70f else 0.48f),
                style = Stroke(width = if (isMini) 0.65.dp.toPx() else 0.95.dp.toPx()),
            )

            // Peak dynamic-accent resonance highlights with refined soft bloom + specular core (reusing computed coords)
            val waveGlowMaxAlpha = if (isDark) 0.28f else 0.20f
            val waveSpecColor = if (isDark) Color(0xFFFFF8EE) else Color.White
            if (isPlaying) {
                for (i in 1..tracePts) {
                    val hot = (((waveB[i - 1] + waveB[i]) * 0.5f - 0.44f) / 0.56f).coerceIn(0f, 1f)
                    if (hot > 0.04f) {
                        val p0 = Offset(waveX[i - 1], waveY[i - 1])
                        val p1 = Offset(waveX[i], waveY[i])
                        if (!isMini && hot > 0.10f) {
                            drawLine(
                                color = accentColor.copy(alpha = (hot * waveGlowMaxAlpha).coerceIn(0f, 0.32f)),
                                start = p0,
                                end = p1,
                                strokeWidth = (4.6f + hot * 2.2f).dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        drawLine(
                            color = accentColor.copy(alpha = (0.34f + hot * 0.64f).coerceIn(0f, 0.96f)),
                            start = p0,
                            end = p1,
                            strokeWidth = if (isMini) 1.0.dp.toPx() else (1.35f + hot * 0.55f).dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        if (!isMini && hot > 0.35f) {
                            drawLine(
                                color = waveSpecColor.copy(alpha = ((hot - 0.35f) * 0.75f).coerceIn(0f, 0.52f)),
                                start = p0,
                                end = p1,
                                strokeWidth = 0.55.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
            }

            // 3 refined micro-luminous pearls gliding gracefully along the 72-tooth wave
            if (!isMini && isPlaying) {
                for (g in 0 until 3) {
                    val gFrac = ((timeSec * 0.085f + g / 3f) % 1f + 1f) % 1f
                    val ga = gFrac * (2f * PI.toFloat()) - PI.toFloat() / 2f
                    val gb = samplePreviewBand(gFrac)
                    val gRip = sin((ga * 72f + timeSec * 9.5f).toDouble()).toFloat() * (radialSpan * (0.030f + gb * 0.115f)) +
                        cos((ga * 24f - timeSec * 4.2f).toDouble()).toFloat() * (radialSpan * (0.018f + gb * 0.058f))
                    val gr = midR + gRip
                    val gx = cx + cos(ga.toDouble()).toFloat() * gr
                    val gy = cy + sin(ga.toDouble()).toFloat() * gr
                    drawCircle(
                        color = accentColor.copy(alpha = if (isDark) 0.28f else 0.22f),
                        radius = 4.2.dp.toPx(),
                        center = Offset(gx, gy),
                    )
                    drawCircle(
                        color = waveSpecColor.copy(alpha = 0.92f),
                        radius = 1.35.dp.toPx(),
                        center = Offset(gx, gy),
                    )
                }
            }

            // 3. Minimalist Precision Instrument Concentric Calibrated Dial (3 Hairlines + 360° Micro-Ticks + 12h Copper Anchor)
            val dialTone = if (isDark) Color.White else Color(0xFF1F1E1C)
            val ringMidR = ringR + (if (isMini) 1.6.dp.toPx() else 3.2.dp.toPx())
            val ringOuterR = ringR + (if (isMini) 3.0.dp.toPx() else 6.2.dp.toPx())

            drawCircle(
                color = dialTone.copy(alpha = if (isDark) 0.30f else 0.34f),
                radius = ringR,
                center = center,
                style = Stroke(width = if (isMini) 0.55.dp.toPx() else 0.85.dp.toPx()),
            )
            drawCircle(
                color = dialTone.copy(alpha = if (isDark) 0.20f else 0.22f),
                radius = ringMidR,
                center = center,
                style = Stroke(width = if (isMini) 0.45.dp.toPx() else 0.6.dp.toPx()),
            )
            drawCircle(
                color = dialTone.copy(alpha = if (isDark) 0.14f else 0.16f),
                radius = ringOuterR,
                center = center,
                style = Stroke(width = if (isMini) 0.4.dp.toPx() else 0.55.dp.toPx()),
            )

            // 120 fine micro-ticks every 3°, with slightly longer major ticks every 30°
            val tickCount = if (isMini) 60 else 120
            val majorStep = if (isMini) 5 else 10
            val tickMinorLen = if (isMini) 1.0.dp.toPx() else 2.2.dp.toPx()
            val tickMajorLen = if (isMini) 1.8.dp.toPx() else 4.2.dp.toPx()
            for (t in 0 until tickCount) {
                val a = (t.toFloat() / tickCount) * (2f * PI.toFloat()) - PI.toFloat() / 2f
                val isMajor = t % majorStep == 0
                val cA = cos(a.toDouble()).toFloat()
                val sA = sin(a.toDouble()).toFloat()
                val innerT = ringOuterR - (if (isMajor) tickMajorLen else tickMinorLen)
                drawLine(
                    color = dialTone.copy(alpha = if (isMajor) 0.35f else 0.18f),
                    start = Offset(cx + cA * innerT, cy + sA * innerT),
                    end = Offset(cx + cA * ringOuterR, cy + sA * ringOuterR),
                    strokeWidth = if (isMajor) 0.75.dp.toPx() else 0.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Single refined dynamic-accent benchmark tick strictly at 12 o'clock
            val anchorInner = ringR - (if (isMini) 1.2.dp.toPx() else 2.5.dp.toPx())
            val anchorOuter = ringOuterR + (if (isMini) 0.8.dp.toPx() else 1.5.dp.toPx())
            drawLine(
                color = accentColor,
                start = Offset(cx, cy - anchorInner),
                end = Offset(cx, cy - anchorOuter),
                strokeWidth = if (isMini) 1.0.dp.toPx() else 1.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

/**
 * Computes real-time normalized `(audioLevel, highFreqEnergy)` from FFT spectrum bands
 * without synthesizing fake fallback motion.
 */
fun computeSeismographAudioLevels(
    bands: FloatArray,
    isPlaying: Boolean,
    gain: Float = 1f,
): Pair<Float, Float> {
    if (!isPlaying || bands.isEmpty()) return 0f to 0f
    val split = ((bands.size * 2) / 3).coerceIn(1, bands.size)
    var lowMidSum = 0f
    for (i in 0 until split) {
        lowMidSum += bands[i].coerceIn(0f, 1f)
    }
    var highSum = 0f
    val highCount = (bands.size - split).coerceAtLeast(1)
    if (split < bands.size) {
        for (i in split until bands.size) {
            highSum += bands[i].coerceIn(0f, 1f)
        }
    } else {
        highSum = lowMidSum
    }
    val level = ((lowMidSum / split) * 1.45f * gain).coerceIn(0f, 1f)
    val high = ((highSum / highCount) * 1.6f * gain).coerceIn(0f, 1f)
    return level to high
}

private fun buildSmoothChunk(
    path: Path,
    xs: FloatArray,
    ys: FloatArray,
    startIdx: Int,
    endIdx: Int,
) {
    path.reset()
    path.moveTo(xs[startIdx], ys[startIdx])
    for (i in (startIdx + 1) until endIdx) {
        val mx = (xs[i] + xs[i + 1]) * 0.5f
        val my = (ys[i] + ys[i + 1]) * 0.5f
        path.quadraticTo(xs[i], ys[i], mx, my)
    }
    path.lineTo(xs[endIdx], ys[endIdx])
}

@Composable
fun VinylSeismographSpectrum(
    audioLevel: Float,
    highFreqEnergy: Float,
    isPlaying: Boolean,
    isDarkTheme: Boolean,
    vinylRadiusPx: Float,
    accentColor: Color = if (isDarkTheme) Color(0xFFD87656) else Color(0xFFC67255),
    modifier: Modifier = Modifier,
) {
    val sampleCount = 480
    val mainBuf = remember { FloatArray(sampleCount) }
    val ghostBuf = remember { FloatArray(sampleCount) }
    val peakBuf = remember { FloatArray(sampleCount) }
    val mainX = remember { FloatArray(sampleCount + 1) }
    val mainY = remember { FloatArray(sampleCount + 1) }
    val ghostX = remember { FloatArray(sampleCount + 1) }
    val ghostY = remember { FloatArray(sampleCount + 1) }
    val peakArr = remember { FloatArray(sampleCount + 1) }
    val ghostPath = remember { Path() }
    val segmentCount = 24
    val segmentPaths = remember { Array(segmentCount) { Path() } }
    var headIndex by remember { mutableIntStateOf(0) }
    var simTimeSec by remember { mutableFloatStateOf(0f) }

    val currentAudioLevel by rememberUpdatedState(audioLevel)
    val currentHighFreq by rememberUpdatedState(highFreqEnergy)

    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        var accum = 0f
        var springPos = 0f
        var springVel = 0f
        var prevNormEnv = 0f
        var agcPeak = 0.22f
        var phaseA = 0f
        var phaseB = 1.2f

        while (isActive) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = frameNanos
                if (isPlaying) {
                    simTimeSec += dt
                }
                accum += dt

                // ~42ms/sample matching HTML preview cadence
                while (accum >= 0.042f) {
                    accum -= 0.042f
                    headIndex = (headIndex + 1) % sampleCount
                    if (isPlaying) {
                        val rawEnv = currentAudioLevel.coerceIn(0f, 1f)
                        val rawHf = currentHighFreq.coerceIn(0f, 1f)

                        // Real-music dynamic AGC so ballads & rock alike reach lush 0.35..0.95 wave sweep
                        if (rawEnv > agcPeak) {
                            agcPeak += (rawEnv - agcPeak) * 0.32f
                        } else {
                            agcPeak += (maxOf(0.16f, rawEnv) - agcPeak) * 0.035f
                        }
                        val normEnv = (rawEnv / maxOf(0.16f, agcPeak)).coerceIn(0.18f, 1.0f)
                        val normHf = (rawHf / maxOf(0.14f, agcPeak * 0.9f)).coerceIn(0.15f, 1.0f)

                        val transient = (normEnv - prevNormEnv).coerceAtLeast(0f)
                        prevNormEnv += (normEnv - prevNormEnv) * 0.34f

                        phaseA += 0.45f + normEnv * 0.65f + normHf * 0.32f
                        phaseB += 0.19f + normHf * 0.25f

                        val drive = (transient * 5.2f + normEnv.pow(1.25f) * 0.88f) * sin(phaseA.toDouble()).toFloat()
                        val stiffness = 0.32f + normHf * 0.16f
                        val damping = 0.78f - normEnv * 0.06f
                        springVel = springVel * damping + (drive - springPos * stiffness)
                        springPos += springVel

                        val melodicSwell = sin((phaseB * 0.64f).toDouble()).toFloat() * (0.16f + normEnv * 0.18f)
                        val primaryWave = tanh((springPos * 1.25f).toDouble()).toFloat() * (0.54f + normEnv * 0.46f)
                        val microTremor = (
                            sin((phaseA * 2.1f + phaseB).toDouble()).toFloat() * 0.6f +
                                cos((phaseA * 3.4f).toDouble()).toFloat() * 0.4f
                            ) * (0.05f + normHf * 0.15f * normEnv)

                        val sample = (melodicSwell + primaryWave + microTremor).coerceIn(-1.0f, 1.0f)
                        mainBuf[headIndex] = sample

                        val prevIdx = (headIndex - 3 + sampleCount) % sampleCount
                        ghostBuf[headIndex] = ghostBuf[prevIdx] * 0.58f + (melodicSwell * 1.25f - primaryWave * 0.40f) * 0.42f
                        peakBuf[headIndex] = abs(sample).coerceIn(0f, 1f)
                    } else {
                        springVel *= 0.85f
                        springPos *= 0.88f
                        mainBuf[headIndex] = springPos * 0.25f
                        ghostBuf[headIndex] *= 0.88f
                        peakBuf[headIndex] = 0f
                    }
                }
            }
        }
    }

    val inkColor = if (isDarkTheme) Color(0xFFEAE4D9) else Color(0xFF201F1D)
    val needleColor = accentColor
    val starColor = if (isDarkTheme) Color(0xFFFFF8EE) else accentColor

    Spacer(
        modifier = modifier.drawWithCache {
            val center = Offset(size.width / 2f, size.height / 2f)
            val safeVinylR = vinylRadiusPx.coerceAtLeast(16f)
            val availOut = (minOf(size.width, size.height) / 2f - 2.dp.toPx() - safeVinylR).coerceAtLeast(18.dp.toPx())

            // Full-span proportions matching preview_seismograph_upgrade.html Scheme 2 1:1
            val innerRingR = safeVinylR + availOut * 0.12f
            val baseR = safeVinylR + availOut * 0.54f
            val outerRingR = safeVinylR + availOut * 0.96f
            val maxAmplitudePx = availOut * 0.42f
            val hairlinePx = 0.65.dp.toPx()
            val ghostStrokePx = 0.85.dp.toPx()
            val ghostEnd = (sampleCount * 0.78f).toInt()
            val cometEnd = (sampleCount * 0.10f).toInt()
            val starEnd = (sampleCount * 0.48f).toInt()
            val chunkLen = sampleCount / segmentCount

            onDrawBehind {
                // 1. 方案二 · 宣纸双墨流光：极简双细轨大留白
                drawCircle(
                    color = inkColor.copy(alpha = 0.12f),
                    radius = innerRingR,
                    center = center,
                    style = Stroke(width = hairlinePx),
                )
                drawCircle(
                    color = inkColor.copy(alpha = 0.14f),
                    radius = outerRingR,
                    center = center,
                    style = Stroke(width = hairlinePx),
                )

                // 2. 构建公转主墨波、滞后回声副波与瞬时能量数组
                val curHead = headIndex
                val curTime = simTimeSec
                val headAngleRad = -PI / 2.0 + ((curTime * 0.34) % (2.0 * PI))

                for (i in 0..sampleCount) {
                    val step = i % sampleCount
                    val angleRad = headAngleRad - (step.toDouble() / sampleCount) * (2.0 * PI)
                    val bufIdx = (curHead - step + sampleCount) % sampleCount
                    val progress = step.toFloat() / sampleCount

                    val win = when {
                        progress < 0.58f -> 1f
                        progress < 0.82f -> {
                            val t = (progress - 0.58f) / 0.24f
                            0.5f * (1f + cos((t * PI).toDouble()).toFloat())
                        }
                        else -> 0f
                    }
                    val restBreath = if (progress >= 0.76f && isPlaying) {
                        sin((step * 0.35f + curTime * 1.4f).toDouble()).toFloat() * 0.010f
                    } else {
                        0f
                    }

                    val rMain = baseR + (mainBuf[bufIdx] * win + restBreath) * maxAmplitudePx
                    val rGhost = baseR + (ghostBuf[bufIdx] * win * 0.85f) * maxAmplitudePx
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()

                    mainX[i] = center.x + cosA * rMain
                    mainY[i] = center.y + sinA * rMain
                    ghostX[i] = center.x + cosA * rGhost
                    ghostY[i] = center.y + sinA * rGhost
                    peakArr[i] = peakBuf[bufIdx] * win
                }

                // 3. 滞后专辑色柔焦回声副波
                buildSmoothChunk(ghostPath, ghostX, ghostY, 0, ghostEnd)
                drawPath(
                    path = ghostPath,
                    color = needleColor.copy(alpha = 0.22f),
                    style = Stroke(width = ghostStrokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )

                // 4. 写针后方 28° 柔和流光彗尾
                for (i in 0 until cometEnd) {
                    val fade = 1f - i.toFloat() / cometEnd
                    drawLine(
                        color = needleColor.copy(alpha = (fade * 0.28f).coerceIn(0f, 0.32f)),
                        start = Offset(mainX[i], mainY[i]),
                        end = Offset(mainX[i + 1], mainY[i + 1]),
                        strokeWidth = (5.8f * fade).coerceAtLeast(0.6f).dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // 5. 24 段宣纸双墨渐变主波（笔锋粗细随实时音能呼吸，前段融专辑主色、中后段归沉静墨色）
                for (s in 0 until segmentCount) {
                    val i0 = s * chunkLen
                    val i1 = if (s == segmentCount - 1) sampleCount else (s + 1) * chunkLen
                    val midIdx = (i0 + i1) / 2
                    val midProg = midIdx.toFloat() / sampleCount
                    val segEnergy = peakArr[midIdx]

                    val alpha = if (midProg < 0.64f) (0.96f - midProg * 0.60f) else 0.22f
                    val brushW = (0.75f + segEnergy * 2.0f * (1f - midProg * 0.68f)).dp.toPx()
                    val segColor = when {
                        s < 7 -> needleColor
                        s < 10 -> androidx.compose.ui.graphics.lerp(needleColor, inkColor, (s - 6) / 4f)
                        else -> inkColor
                    }

                    val segPath = segmentPaths[s]
                    buildSmoothChunk(segPath, mainX, mainY, i0, i1)
                    drawPath(
                        path = segPath,
                        color = segColor.copy(alpha = alpha),
                        style = Stroke(width = brushW, cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                // 6. 强拍波峰纤巧微光星点
                val starR = 1.45.dp.toPx()
                for (i in 4 until starEnd step 5) {
                    if (peakArr[i] > 0.45f) {
                        drawCircle(
                            color = starColor.copy(alpha = 0.88f),
                            radius = starR,
                            center = Offset(mainX[i], mainY[i]),
                        )
                    }
                }

                // 7. 流光公转写针（柔和呼吸光晕 + 实心专辑色针尖 + 暖白高光芯）
                val needleCenter = Offset(mainX[0], mainY[0])
                val pulseScale = 1f + currentAudioLevel.coerceIn(0f, 1f) * 0.35f
                drawCircle(
                    color = needleColor.copy(alpha = 0.20f),
                    radius = 9.0.dp.toPx() * pulseScale,
                    center = needleCenter,
                )
                drawCircle(
                    color = needleColor,
                    radius = 3.1.dp.toPx(),
                    center = needleCenter,
                )
                drawCircle(
                    color = Color(0xFFFFF9F2),
                    radius = 1.1.dp.toPx(),
                    center = needleCenter,
                )
            }
        },
    )
}

/**
 * Swiss-watch Guilloché Moiré engine-turned acoustic engraving ("星盘游丝 / Guilloché Moiré").
 * Renders 2 counter-sheared families of 22 hair-thin concentric sinusoidal wave curves around
 * the vinyl disc, producing 8 optical Moiré interference eyes that organically breathe, twist,
 * and shimmer in response to real-time bass, mid, and treble audio energy.
 */
@Composable
fun VinylHorologyVernierSpectrum(
    bands: FloatArray,
    beatEnergy: Float,
    isPlaying: Boolean,
    isDarkTheme: Boolean,
    vinylRadiusPx: Float,
    gain: Float = 1f,
    accentColor: Color = if (isDarkTheme) Color(0xFFD87656) else Color(0xFFB86B4B),
    modifier: Modifier = Modifier,
) {
    val ringCount = 22
    val angularSteps = 96
    val maxPulses = 4
    val ringPathsA = remember { Array(ringCount) { Path() } }
    val ringPathsB = remember { Array(ringCount) { Path() } }
    val pulseProgress = remember { FloatArray(maxPulses) { 2f } }
    val pulseStrength = remember { FloatArray(maxPulses) }

    var phaseA by remember { mutableFloatStateOf(0f) }
    var phaseB by remember { mutableFloatStateOf(PI.toFloat()) }
    var lightSweepAngle by remember { mutableFloatStateOf(0f) }
    var smoothBass by remember { mutableFloatStateOf(0f) }
    var smoothMid by remember { mutableFloatStateOf(0f) }
    var smoothTreble by remember { mutableFloatStateOf(0f) }
    var springAmp by remember { mutableFloatStateOf(0f) }
    var springTwist by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableIntStateOf(0) }

    val latestBands by rememberUpdatedState(bands)
    val latestBeat by rememberUpdatedState(beatEnergy)
    val latestGain by rememberUpdatedState(gain)

    LaunchedEffect(isPlaying) {
        var lastNanos = 0L
        var prevBass = 0f
        var pulseCooldown = 0f
        var timeSincePulse = 0.6f
        var nextPulseSlot = 0
        var ampVel = 0f
        var twistVel = 0f

        while (isActive) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f
                else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNanos = now

                val src = latestBands
                val n = src.size
                var targetBass = 0f
                var targetMid = 0f
                var targetTreble = 0f

                if (isPlaying && n > 0) {
                    val bEnd = (n * 0.22f).toInt().coerceIn(1, n)
                    val mEnd = (n * 0.65f).toInt().coerceIn(bEnd, n)
                    var bSum = 0f
                    for (i in 0 until bEnd) bSum += src[i].coerceIn(0f, 1f)
                    var mSum = 0f
                    for (i in bEnd until mEnd) mSum += src[i].coerceIn(0f, 1f)
                    var tSum = 0f
                    for (i in mEnd until n) tSum += src[i].coerceIn(0f, 1f)

                    targetBass = ((bSum / bEnd) * 1.35f * latestGain + latestBeat.coerceIn(0f, 1f) * 0.45f).coerceIn(0f, 1f)
                    targetMid = if (mEnd > bEnd) ((mSum / (mEnd - bEnd)) * 1.45f * latestGain).coerceIn(0f, 1f) else targetBass
                    targetTreble = if (n > mEnd) ((tSum / (n - mEnd)) * 1.55f * latestGain).coerceIn(0f, 1f) else targetMid
                }

                val atk = (dt * 18f).coerceIn(0.16f, 0.65f)
                val dec = (dt * 4.8f).coerceIn(0.04f, 0.22f)
                smoothBass += (targetBass - smoothBass) * if (targetBass > smoothBass) atk else dec
                smoothMid += (targetMid - smoothMid) * if (targetMid > smoothMid) atk else dec
                smoothTreble += (targetTreble - smoothTreble) * if (targetTreble > smoothTreble) atk else dec

                // Second-order spring inertia for lush Moiré eye dilation & vortex twist
                val ampForce = (smoothBass - springAmp) * 38f
                ampVel = (ampVel + ampForce * dt) * (1f - (dt * 6.8f).coerceIn(0f, 0.5f))
                springAmp = (springAmp + ampVel * dt).coerceIn(0f, 1.35f)

                val twistForce = (smoothMid - springTwist) * 28f
                twistVel = (twistVel + twistForce * dt) * (1f - (dt * 5.6f).coerceIn(0f, 0.5f))
                springTwist = (springTwist + twistVel * dt).coerceIn(0f, 1.35f)

                // Trigger outward radial shockwave ripple on beat/bass transient (or rhythmic pulse during soft passages)
                pulseCooldown = (pulseCooldown - dt).coerceAtLeast(0f)
                timeSincePulse += dt
                val bassFlux = (targetBass - prevBass).coerceAtLeast(0f)
                prevBass += (targetBass - prevBass) * (dt * 10f).coerceIn(0f, 1f)
                if (isPlaying && pulseCooldown <= 0f && (bassFlux > 0.035f || latestBeat > 0.22f || timeSincePulse > 0.90f)) {
                    pulseProgress[nextPulseSlot] = 0f
                    pulseStrength[nextPulseSlot] = (0.72f + bassFlux * 2.2f + latestBeat * 0.55f).coerceIn(0.72f, 1.25f)
                    nextPulseSlot = (nextPulseSlot + 1) % maxPulses
                    pulseCooldown = 0.28f
                    timeSincePulse = 0f
                }

                // Advance active radial shockwave pulses
                for (p in 0 until maxPulses) {
                    if (pulseProgress[p] <= 1.25f) {
                        pulseProgress[p] += dt * 1.15f
                        pulseStrength[p] *= (1f - dt * 0.85f).coerceIn(0.5f, 1f)
                    }
                }

                if (isPlaying) {
                    // Clearly visible liquid-silver counter-rotating Moiré flow + sweeping metallic highlight
                    phaseA = (phaseA + dt * (1.55f + springTwist * 2.85f)) % (2f * PI.toFloat())
                    phaseB = (phaseB - dt * (1.25f + springAmp * 2.40f) + 2f * PI.toFloat()) % (2f * PI.toFloat())
                    lightSweepAngle = (lightSweepAngle + dt * (1.35f + smoothTreble * 1.65f)) % (2f * PI.toFloat())
                }
                frameTick++
            }
        }
    }

    val baseInk = if (isDarkTheme) Color(0xFFE0D6C4) else Color(0xFF1F1F1D)
    val mainInk = androidx.compose.ui.graphics.lerp(baseInk, accentColor, 0.14f)
    val outerBezelInk = if (isDarkTheme) Color(0xFFD8CEBC) else Color(0xFF2B2B28)
    val copperTickColor = accentColor

    Spacer(
        modifier = modifier.drawWithCache {
            val center = Offset(size.width / 2f, size.height / 2f)
            val safeVinylR = vinylRadiusPx.coerceAtLeast(16f)
            val availOut = (minOf(size.width, size.height) / 2f - 3.5.dp.toPx() - safeVinylR).coerceAtLeast(14.dp.toPx())
            val spanScale = (availOut / (safeVinylR * 0.56f)).coerceIn(0.45f, 1.0f)

            fun scaledR(factor: Float): Float = safeVinylR * (1f + (factor - 1f) * spanScale)

            val innerBezelR = scaledR(1.055f)
            val bandInnerR = scaledR(1.095f)
            val bandOuterR = scaledR(1.485f)
            val bandWidth = (bandOuterR - bandInnerR).coerceAtLeast(8.dp.toPx())
            val outerRing1R = scaledR(1.520f)
            val outerRing2R = scaledR(1.565f)

            val hairlinePx = 0.55.dp.toPx()
            val ringStrokePx = 0.58.dp.toPx()
            val bezelStrokePx = 0.72.dp.toPx()
            val microTickStrokePx = 0.45.dp.toPx()
            val cardinalTickStrokePx = 0.78.dp.toPx()
            val copperTickStrokePx = 1.5.dp.toPx()

            // Precompute trigonometric tables (zero trig allocation in onDrawBehind)
            val cosTheta = FloatArray(angularSteps)
            val sinTheta = FloatArray(angularSteps)
            val cos8Theta = FloatArray(angularSteps)
            val sin8Theta = FloatArray(angularSteps)
            val cos16Theta = FloatArray(angularSteps)
            for (s in 0 until angularSteps) {
                val a = (s.toDouble() / angularSteps) * (2.0 * PI) - PI / 2.0
                cosTheta[s] = cos(a).toFloat()
                sinTheta[s] = sin(a).toFloat()
                cos8Theta[s] = cos(8.0 * a).toFloat()
                sin8Theta[s] = sin(8.0 * a).toFloat()
                cos16Theta[s] = cos(16.0 * a).toFloat()
            }

            // Precompute outer architectural dial micro-ticks (180 fine ticks + 4 cardinal ticks)
            val outerTickCount = 180
            val outerTickStart = FloatArray(outerTickCount * 2)
            val outerTickEnd = FloatArray(outerTickCount * 2)
            for (t in 0 until outerTickCount) {
                val a = (t.toDouble() / outerTickCount) * (2.0 * PI) - PI / 2.0
                val cA = cos(a).toFloat()
                val sA = sin(a).toFloat()
                val isCardinal = t % 45 == 0
                val r0 = if (isCardinal) outerRing1R - 1.5.dp.toPx() else outerRing1R + (outerRing2R - outerRing1R) * 0.22f
                val r1 = if (isCardinal) outerRing2R + 1.5.dp.toPx() else outerRing1R + (outerRing2R - outerRing1R) * 0.78f
                outerTickStart[t * 2] = center.x + cA * r0
                outerTickStart[t * 2 + 1] = center.y + sA * r0
                outerTickEnd[t * 2] = center.x + cA * r1
                outerTickEnd[t * 2 + 1] = center.y + sA * r1
            }

            // Precompute per-ring normalized position & boundary envelope
            val ringU = FloatArray(ringCount) { k -> k.toFloat() / (ringCount - 1).coerceAtLeast(1) }
            val ringBaseR = FloatArray(ringCount) { k -> bandInnerR + ringU[k] * bandWidth }
            val ringEnv = FloatArray(ringCount) { k ->
                sin((ringU[k] * PI).toDouble()).toFloat().coerceAtLeast(0f).pow(0.42f)
            }

            onDrawBehind {
                @Suppress("UNUSED_EXPRESSION")
                frameTick

                // 1. Inner bezel hugging the vinyl disc + subtle 12 o'clock copper index
                drawCircle(
                    color = outerBezelInk.copy(alpha = if (isDarkTheme) 0.30f else 0.22f),
                    radius = innerBezelR,
                    center = center,
                    style = Stroke(width = bezelStrokePx),
                )
                drawLine(
                    color = copperTickColor.copy(alpha = 0.90f),
                    start = Offset(center.x, center.y - safeVinylR * 0.96f),
                    end = Offset(center.x, center.y - innerBezelR - 1.dp.toPx()),
                    strokeWidth = copperTickStrokePx,
                    cap = StrokeCap.Round,
                )

                // 2. Dual Counter-Sheared Guilloché Moiré Engraving Families + Traveling Shockwaves + Metallic Sweep
                val sAmp = springAmp
                val sTwist = springTwist
                val treble = smoothTreble

                val waveAmpA = bandWidth * (0.125f + sAmp * 0.145f)
                val waveAmpB = bandWidth * (0.115f + sTwist * 0.135f)
                val twistA = 1.75f + sTwist * 1.85f
                val twistB = 1.75f + sAmp * 1.65f
                val harmonic16Amp = bandWidth * (0.010f + treble * 0.042f)

                val pA = phaseA
                val pB = phaseB
                val sweepA = lightSweepAngle
                val baseInkAlpha = if (isDarkTheme) (0.40f + sTwist * 0.24f) else (0.50f + sTwist * 0.24f)
                val strokeA = Stroke(width = ringStrokePx, join = StrokeJoin.Round)
                val strokeB = Stroke(width = ringStrokePx * 0.92f, join = StrokeJoin.Round)

                for (k in 0 until ringCount) {
                    val u = ringU[k]
                    val bR = ringBaseR[k]
                    val env = ringEnv[k]

                    // Compute combined radial shockwave ripple energy passing across ring u
                    var pulseWave = 0f
                    for (p in 0 until maxPulses) {
                        val pr = pulseProgress[p]
                        if (pr <= 1.25f) {
                            val d = abs(u - pr)
                            if (d < 0.18f) {
                                val bell = cos(((d / 0.18f) * (PI / 2.0))).toFloat()
                                pulseWave += bell * bell * pulseStrength[p]
                            }
                        }
                    }
                    pulseWave = pulseWave.coerceIn(0f, 1.2f)

                    val ampA = (waveAmpA + bandWidth * 0.135f * pulseWave) * env
                    val ampB = (waveAmpB + bandWidth * 0.115f * pulseWave) * env
                    val h16 = harmonic16Amp * env

                    val phiA = pA + u * twistA + pulseWave * 0.35f
                    val cosPhiA = cos(phiA.toDouble()).toFloat()
                    val sinPhiA = sin(phiA.toDouble()).toFloat()

                    val phiB = pB - u * twistB - pulseWave * 0.30f
                    val cosPhiB = cos(phiB.toDouble()).toFloat()
                    val sinPhiB = sin(phiB.toDouble()).toFloat()

                    val pathA = ringPathsA[k]
                    val pathB = ringPathsB[k]
                    pathA.reset()
                    pathB.reset()

                    for (s in 0 until angularSteps) {
                        val cT = cosTheta[s]
                        val sT = sinTheta[s]
                        val c8 = cos8Theta[s]
                        val s8 = sin8Theta[s]
                        val c16 = cos16Theta[s]

                        val rA = bR + ampA * (c8 * cosPhiA - s8 * sinPhiA) + h16 * c16
                        val xA = center.x + cT * rA
                        val yA = center.y + sT * rA
                        if (s == 0) pathA.moveTo(xA, yA) else pathA.lineTo(xA, yA)

                        val rB = bR + ampB * (c8 * cosPhiB - s8 * sinPhiB) - h16 * c16
                        val xB = center.x + cT * rB
                        val yB = center.y + sT * rB
                        if (s == 0) pathB.moveTo(xB, yB) else pathB.lineTo(xB, yB)
                    }
                    pathA.close()
                    pathB.close()

                    // Anisotropic metallic watch-dial sweep shimmer + shockwave copper-gold highlight
                    val sweepShimmer = 0.5f + 0.5f * cos((u * PI * 2.0 - sweepA).toDouble()).toFloat()
                    val ringAlphaA = (baseInkAlpha * (0.72f + 0.24f * env + 0.16f * sweepShimmer) + pulseWave * 0.24f).coerceIn(0.24f, 0.94f)
                    val ringAlphaB = (baseInkAlpha * (0.62f + 0.22f * env + 0.14f * (1f - sweepShimmer)) + pulseWave * 0.18f).coerceIn(0.20f, 0.86f)

                    drawPath(path = pathA, color = mainInk.copy(alpha = ringAlphaA), style = strokeA)
                    drawPath(path = pathB, color = mainInk.copy(alpha = ringAlphaB), style = strokeB)

                    if (pulseWave > 0.15f) {
                        drawPath(
                            path = pathA,
                            color = copperTickColor.copy(alpha = (pulseWave * (if (isDarkTheme) 0.55f else 0.45f)).coerceIn(0f, 0.72f)),
                            style = Stroke(width = ringStrokePx * 1.65f, join = StrokeJoin.Round),
                        )
                    }
                }

                // 2.5 Unmistakable Glowing Outward Copper Shockwave Rings + 8 Orbiting Moiré Eye Sparks
                for (p in 0 until maxPulses) {
                    val pr = pulseProgress[p]
                    if (pr in 0.01f..1.05f) {
                        val rippleR = bandInnerR + pr * bandWidth
                        val fade = (1f - pr / 1.05f).coerceIn(0f, 1f) * pulseStrength[p].coerceIn(0f, 1f)
                        drawCircle(
                            color = copperTickColor.copy(alpha = (fade * (if (isDarkTheme) 0.24f else 0.18f)).coerceIn(0f, 0.30f)),
                            radius = rippleR,
                            center = center,
                            style = Stroke(width = 5.5.dp.toPx()),
                        )
                        drawCircle(
                            color = copperTickColor.copy(alpha = (fade * (if (isDarkTheme) 0.78f else 0.65f)).coerceIn(0f, 0.85f)),
                            radius = rippleR,
                            center = center,
                            style = Stroke(width = 1.35.dp.toPx()),
                        )
                    }
                }
                val midBandR = bandInnerR + bandWidth * 0.50f
                val eyeAngleOffset = (pB - pA) / 16f - PI.toFloat() / 2f
                val sparkR = (1.6f + sAmp * 1.2f).dp.toPx()
                for (e in 0 until 8) {
                    val ea = eyeAngleOffset + e * (PI.toFloat() / 4f)
                    val ex = center.x + cos(ea.toDouble()).toFloat() * midBandR
                    val ey = center.y + sin(ea.toDouble()).toFloat() * midBandR
                    drawCircle(
                        color = copperTickColor.copy(alpha = (0.20f + sAmp * 0.28f).coerceIn(0.18f, 0.52f)),
                        radius = sparkR * 2.4f,
                        center = Offset(ex, ey),
                    )
                    drawCircle(
                        color = copperTickColor.copy(alpha = (0.62f + sAmp * 0.35f).coerceIn(0.55f, 0.96f)),
                        radius = sparkR,
                        center = Offset(ex, ey),
                    )
                }

                // 3. Outer Double Architectural Dial Rings + Beat-Reactive Copper Halo + 180 Micro-Ticks
                drawCircle(
                    color = outerBezelInk.copy(alpha = if (isDarkTheme) 0.30f else 0.22f),
                    radius = outerRing1R,
                    center = center,
                    style = Stroke(width = hairlinePx),
                )
                drawCircle(
                    color = outerBezelInk.copy(alpha = if (isDarkTheme) 0.22f else 0.16f),
                    radius = outerRing2R,
                    center = center,
                    style = Stroke(width = hairlinePx),
                )
                if (sAmp > 0.22f) {
                    drawCircle(
                        color = copperTickColor.copy(alpha = ((sAmp - 0.22f) * 0.35f).coerceIn(0f, 0.32f)),
                        radius = outerRing1R,
                        center = center,
                        style = Stroke(width = 0.9.dp.toPx()),
                    )
                }
                val minorAlpha = if (isDarkTheme) 0.16f else 0.13f
                val majorAlpha = if (isDarkTheme) 0.42f else 0.34f
                for (t in 0 until outerTickCount) {
                    val isCardinal = t % 45 == 0
                    drawLine(
                        color = outerBezelInk.copy(alpha = if (isCardinal) majorAlpha else minorAlpha),
                        start = Offset(outerTickStart[t * 2], outerTickStart[t * 2 + 1]),
                        end = Offset(outerTickEnd[t * 2], outerTickEnd[t * 2 + 1]),
                        strokeWidth = if (isCardinal) cardinalTickStrokePx else microTickStrokePx,
                        cap = StrokeCap.Round,
                    )
                }
            }
        },
    )
}
