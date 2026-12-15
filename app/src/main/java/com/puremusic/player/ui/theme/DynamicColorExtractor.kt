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
    val glowColor: Color = Color(0xFFD6E4F0),
    val accent: Color = Color(0xFF3E6B89),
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

                // Skip near-black shadows, pure whites, and grayish low-chroma pixels
                if (value < 0.18f || (value > 0.96f && sat < 0.12f)) continue
                if (sat < 0.18f) continue

                // Chromatic purity weighting: vivid clean colors beat dull paper/skin/gray tints
                var weight = 0.10f + (sat * sat) * 2.2f

                // Strongly penalize muddy skin / beige / khaki / dirty olive-mustard zone
                if (hue in 22f..84f && sat < 0.58f) {
                    weight *= 0.16f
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

        // Guardrail: never produce dull muddy-yellow / khaki / dirty-olive tones
        if (avgHue in 24f..84f && avgSat < 0.54f) {
            var altBin = -1
            var altWeight = 0f
            for (i in 0 until binCount) {
                val binHue = i * 15f + 7.5f
                if (binHue in 20f..84f) continue
                if (binWeights[i] > altWeight) {
                    altWeight = binWeights[i]
                    altBin = i
                }
            }
            if (altBin >= 0 && altWeight >= bestWeight * 0.24f) {
                avgHue = (Math.toDegrees(kotlin.math.atan2(binSin[altBin].toDouble(), binCos[altBin].toDouble())).toFloat() + 360f) % 360f
                avgSat = (binSat[altBin] / binWeights[altBin]).coerceIn(0f, 1f)
            } else {
                // Clean airy warm peach-blush & crisp cinnabar-terracotta (zero gray/muddy cast)
                return DynamicSongPalette(
                    glowColor = Color(0xFFF6D9CC),
                    accent = Color(0xFFB54A35),
                )
            }
        }

        // Shift lingering olive-yellow hues toward clean warm amber or fresh botanical sage
        val cleanHue = when {
            avgHue in 48f..66f -> 34f
            avgHue in 66f..86f -> 122f
            else -> avgHue
        }

        // Luminous, zero-gray watercolor mist (V >= 0.92 prevents grayish/dirty wash on light paper)
        hsv[0] = cleanHue
        hsv[1] = avgSat.coerceIn(0.28f, 0.52f)
        hsv[2] = avgVal.coerceIn(0.92f, 0.98f)
        val glow = Color(AndroidColor.HSVToColor(hsv))

        // Crisp, clean mineral-pigment accent (high chromatic clarity on both light paper & deep ink)
        hsv[0] = cleanHue
        hsv[1] = avgSat.coerceIn(0.48f, 0.74f)
        hsv[2] = avgVal.coerceIn(0.52f, 0.72f)
        val accent = Color(AndroidColor.HSVToColor(hsv))

        return DynamicSongPalette(glowColor = glow, accent = accent)
    }
}
