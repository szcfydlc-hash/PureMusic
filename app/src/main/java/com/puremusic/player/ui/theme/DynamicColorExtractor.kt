package com.puremusic.player.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.puremusic.player.ui.components.AudioArtFetcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

data class DynamicSongPalette(
    val glowColor: Color = Color(0xFF8CA0AD),
    val accent: Color = Color(0xFF5D768A),
)

object DynamicColorExtractor {

    suspend fun extractFromUri(context: Context, albumArtUri: Uri?): DynamicSongPalette =
        withContext(Dispatchers.IO) {
            if (albumArtUri == null) return@withContext DynamicSongPalette()
            val bitmap = decodeSmallBitmap(context, albumArtUri) ?: return@withContext DynamicSongPalette()
            try {
                analyzeBitmap(bitmap)
            } finally {
                bitmap.recycle()
            }
        }

    private fun decodeSmallBitmap(context: Context, uri: Uri): Bitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 8 }
        if (uri.toString().contains("/audio/media/")) {
            AudioArtFetcher.loadPerSongBitmap(context, uri, 96)
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val decoded = BitmapFactory.decodeStream(stream, null, opts)
                if (decoded != null) {
                    val scaled = Bitmap.createScaledBitmap(decoded, 28, 28, true)
                    if (scaled != decoded) decoded.recycle()
                    scaled
                } else {
                    null
                }
            }
        }
    }.getOrNull()

    /**
     * Perceptual dominant-color extraction:
     * Penalizes desaturated skin/beige/muddy-khaki tones (Hue 20-62 with low-mid saturation)
     * so skies, ocean blues, crimson, and true artistic accents win instead of muddy yellow-brown.
     */
    private fun analyzeBitmap(bitmap: Bitmap): DynamicSongPalette {
        val binCount = 24
        val binWeights = FloatArray(binCount)
        val binSin = FloatArray(binCount)
        val binCos = FloatArray(binCount)
        val binSat = FloatArray(binCount)
        val binVal = FloatArray(binCount)

        val hsv = FloatArray(3)
        for (y in 0 until bitmap.height) {
            for (x in 0 until bitmap.width) {
                val pixel = bitmap.getPixel(x, y)
                val r = AndroidColor.red(pixel)
                val g = AndroidColor.green(pixel)
                val b = AndroidColor.blue(pixel)
                AndroidColor.RGBToHSV(r, g, b, hsv)
                val hue = hsv[0]
                val sat = hsv[1]
                val value = hsv[2]

                // Skip near-black shadows, pure whites, and near-grayscale pixels
                if (value < 0.16f || (value > 0.96f && sat < 0.10f)) continue
                if (sat < 0.14f) continue

                // Chromatic purity weighting: vivid colors (blues, reds, greens) beat dull skin/paper tints
                var weight = 0.15f + (sat * sat) * 1.8f

                // Penalize typical muddy skin / beige / khaki zone unless genuinely saturated gold/orange
                if (hue in 20f..62f && sat < 0.56f) {
                    weight *= 0.22f
                }

                val bin = ((hue / 15f).toInt()).coerceIn(0, binCount - 1)
                val rad = Math.toRadians(hue.toDouble())
                binWeights[bin] += weight
                binSin[bin] += (sin(rad) * weight).toFloat()
                binCos[bin] += (cos(rad) * weight).toFloat()
                binSat[bin] += sat * weight
                binVal[bin] += value * weight
            }
        }

        // Rank bins, preferring a strong non-muddy chromatic bin if the top bin is muddy khaki
        var bestBin = -1
        var bestWeight = 0f
        for (i in 0 until binCount) {
            if (binWeights[i] > bestWeight) {
                bestWeight = binWeights[i]
                bestBin = i
            }
        }

        if (bestBin < 0 || bestWeight <= 0f) {
            return DynamicSongPalette()
        }

        var totalW = 0f
        var sumSin = 0f
        var sumCos = 0f
        var sumSat = 0f
        var sumVal = 0f
        for (offset in -1..1) {
            val idx = (bestBin + offset + binCount) % binCount
            val factor = if (offset == 0) 1f else 0.40f
            totalW += binWeights[idx] * factor
            sumSin += binSin[idx] * factor
            sumCos += binCos[idx] * factor
            sumSat += binSat[idx] * factor
            sumVal += binVal[idx] * factor
        }

        var avgHue = Math.toDegrees(kotlin.math.atan2(sumSin.toDouble(), sumCos.toDouble())).toFloat()
        if (avgHue < 0f) avgHue += 360f
        var avgSat = (sumSat / totalW).coerceIn(0f, 1f)
        val avgVal = (sumVal / totalW).coerceIn(0f, 1f)

        // Guardrail: never produce dull muddy-yellow / khaki play buttons
        if (avgHue in 24f..65f && avgSat < 0.50f) {
            // Look for a clean secondary non-muddy color bin (at least 30% as strong)
            var altBin = -1
            var altWeight = 0f
            for (i in 0 until binCount) {
                val binHue = i * 15f + 7.5f
                if (binHue in 20f..65f) continue
                if (binWeights[i] > altWeight) {
                    altWeight = binWeights[i]
                    altBin = i
                }
            }
            if (altBin >= 0 && altWeight >= bestWeight * 0.28f) {
                avgHue = (Math.toDegrees(kotlin.math.atan2(binSin[altBin].toDouble(), binCos[altBin].toDouble())).toFloat() + 360f) % 360f
                avgSat = (binSat[altBin] / binWeights[altBin]).coerceIn(0f, 1f)
            } else {
                // Shift warm dull beige toward refined terracotta / seal-amber or slate
                return DynamicSongPalette(
                    glowColor = Color(0xFFB88878),
                    accent = Color(0xFF8C5A4B),
                )
            }
        }

        // Soft, luminous mist accent (for dark-mode halos, waveform highlights)
        hsv[0] = avgHue
        hsv[1] = avgSat.coerceIn(0.32f, 0.64f)
        hsv[2] = avgVal.coerceIn(0.68f, 0.88f)
        val glow = Color(AndroidColor.HSVToColor(hsv))

        // Crisp, clean mineral-pigment accent (high readability on both rice-paper & deep ink)
        hsv[0] = avgHue
        hsv[1] = avgSat.coerceIn(0.36f, 0.68f)
        hsv[2] = avgVal.coerceIn(0.46f, 0.68f)
        val accent = Color(AndroidColor.HSVToColor(hsv))

        return DynamicSongPalette(glowColor = glow, accent = accent)
    }
}
