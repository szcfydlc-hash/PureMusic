package com.puremusic.player.service

import androidx.media3.common.C
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Studio-grade 10-band 64-bit floating-point RBJ Biquad Parametric Equalizer
 * with independent Preamp headroom and soft-knee anti-clipping limiter.
 * Runs directly inside Media3's AudioProcessor pipeline, bypassing Android OEM HAL limits.
 */
object BiquadEqEngine {

    val ISO_FREQS_HZ = intArrayOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)
    private const val BAND_COUNT = 10
    private const val MAX_CHANNELS = 8

    private class Coeffs(
        val b0: Double,
        val b1: Double,
        val b2: Double,
        val a1: Double,
        val a2: Double,
    )

    @Volatile private var eqEnabled: Boolean = false
    @Volatile private var preampDb: Float = 0f
    @Volatile private var replayGainDb: Float = 0f
    @Volatile private var bandGainsDb: FloatArray = FloatArray(BAND_COUNT)
    @Volatile private var sampleRateHz: Int = 48_000
    @Volatile private var channelCount: Int = 2
    @Volatile private var coeffVersion: Int = 1
    private var appliedCoeffVersion: Int = -1

    private var activeCoeffs: Array<Coeffs?> = arrayOfNulls(BAND_COUNT)
    private var activePreampLinear: Double = 1.0

    // Direct Form II Transposed filter state [band][channel]
    private val z1 = Array(BAND_COUNT) { DoubleArray(MAX_CHANNELS) }
    private val z2 = Array(BAND_COUNT) { DoubleArray(MAX_CHANNELS) }

    fun updateParams(enabled: Boolean, preampDbValue: Float, bandsMb: IntArray) {
        eqEnabled = enabled
        preampDb = preampDbValue.coerceIn(-12f, 6f)
        val arr = FloatArray(BAND_COUNT)
        for (i in 0 until BAND_COUNT) {
            arr[i] = ((bandsMb.getOrNull(i) ?: 0) / 100f).coerceIn(-12f, 12f)
        }
        bandGainsDb = arr
        coeffVersion++
    }

    fun setReplayGainDb(db: Float) {
        val clamped = db.coerceIn(-12f, 12f)
        if (kotlin.math.abs(clamped - replayGainDb) > 0.01f) {
            replayGainDb = clamped
            coeffVersion++
        }
    }

    fun configure(sampleRate: Int, channels: Int) {
        if (sampleRate > 0) sampleRateHz = sampleRate
        if (channels > 0) channelCount = channels.coerceIn(1, MAX_CHANNELS)
        resetState()
        coeffVersion++
    }

    fun resetState() {
        for (b in 0 until BAND_COUNT) {
            z1[b].fill(0.0)
            z2[b].fill(0.0)
        }
    }

    fun isActive(): Boolean {
        if (kotlin.math.abs(replayGainDb) > 0.05f) return true
        if (!eqEnabled) return false
        if (kotlin.math.abs(preampDb) > 0.05f) return true
        val gains = bandGainsDb
        for (i in 0 until BAND_COUNT) {
            if (kotlin.math.abs(gains[i]) > 0.05f) return true
        }
        return false
    }

    private fun recomputeCoeffsIfNeeded() {
        val ver = coeffVersion
        if (ver == appliedCoeffVersion) return
        appliedCoeffVersion = ver

        val fs = sampleRateHz.toDouble().coerceAtLeast(8_000.0)
        val gains = bandGainsDb
        val next = arrayOfNulls<Coeffs>(BAND_COUNT)

        for (i in 0 until BAND_COUNT) {
            val db = if (eqEnabled) gains[i].toDouble() else 0.0
            if (kotlin.math.abs(db) < 0.05) {
                next[i] = null
                continue
            }
            val f0 = ISO_FREQS_HZ[i].toDouble().coerceAtMost(fs * 0.45)
            val w0 = 2.0 * PI * f0 / fs
            val cosW0 = cos(w0)
            val sinW0 = sin(w0)
            val a = 10.0.pow(db / 40.0)

            next[i] = when (i) {
                0 -> {
                    // Low-Shelf (31 Hz)
                    val q = 0.707
                    val alpha = sinW0 / (2.0 * q)
                    val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                    val a0 = (a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha
                    Coeffs(
                        b0 = (a * ((a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0,
                        b1 = (2.0 * a * ((a - 1.0) - (a + 1.0) * cosW0)) / a0,
                        b2 = (a * ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0,
                        a1 = (-2.0 * ((a - 1.0) + (a + 1.0) * cosW0)) / a0,
                        a2 = ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0,
                    )
                }
                BAND_COUNT - 1 -> {
                    // High-Shelf (16 kHz)
                    val q = 0.707
                    val alpha = sinW0 / (2.0 * q)
                    val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                    val a0 = (a + 1.0) - (a - 1.0) * cosW0 + twoSqrtAAlpha
                    Coeffs(
                        b0 = (a * ((a + 1.0) + (a - 1.0) * cosW0 + twoSqrtAAlpha)) / a0,
                        b1 = (-2.0 * a * ((a - 1.0) + (a + 1.0) * cosW0)) / a0,
                        b2 = (a * ((a + 1.0) + (a - 1.0) * cosW0 - twoSqrtAAlpha)) / a0,
                        a1 = (2.0 * ((a - 1.0) - (a + 1.0) * cosW0)) / a0,
                        a2 = ((a + 1.0) - (a - 1.0) * cosW0 - twoSqrtAAlpha) / a0,
                    )
                }
                else -> {
                    // 1-Octave Constant-Q Peaking EQ
                    val q = 1.41
                    val alpha = sinW0 / (2.0 * q)
                    val a0 = 1.0 + alpha / a
                    Coeffs(
                        b0 = (1.0 + alpha * a) / a0,
                        b1 = (-2.0 * cosW0) / a0,
                        b2 = (1.0 - alpha * a) / a0,
                        a1 = (-2.0 * cosW0) / a0,
                        a2 = (1.0 - alpha / a) / a0,
                    )
                }
            }
        }
        activeCoeffs = next
        val totalPreamp = (if (eqEnabled) preampDb.toDouble() else 0.0) + replayGainDb.toDouble()
        activePreampLinear = 10.0.pow(totalPreamp / 20.0)
    }

    private fun processSample(xIn: Double, ch: Int): Double {
        var y = xIn * activePreampLinear
        val coeffs = activeCoeffs
        for (b in 0 until BAND_COUNT) {
            val c = coeffs[b] ?: continue
            val s1 = z1[b][ch]
            val s2 = z2[b][ch]
            val out = c.b0 * y + s1
            z1[b][ch] = c.b1 * y - c.a1 * out + s2
            z2[b][ch] = c.b2 * y - c.a2 * out
            y = out
        }
        // Soft-knee limiter above 0.92 to prevent harsh digital clipping on heavy boosts
        val absY = kotlin.math.abs(y)
        if (absY > 0.92) {
            val sign = if (y >= 0.0) 1.0 else -1.0
            y = sign * (0.92 + 0.08 * tanh((absY - 0.92) / 0.08))
        }
        return y.coerceIn(-1.0, 1.0)
    }

    fun processToOutput(
        input: ByteBuffer,
        output: ByteBuffer,
        startPos: Int,
        limit: Int,
        channels: Int,
        encoding: Int,
        extraGain: Float,
    ) {
        recomputeCoeffsIfNeeded()
        val chCount = channels.coerceIn(1, MAX_CHANNELS)
        val extra = extraGain.toDouble()
        val isLe = input.order() == ByteOrder.LITTLE_ENDIAN
        var ch = 0

        when (encoding) {
            C.ENCODING_PCM_16BIT -> {
                var i = startPos
                while (i + 1 < limit) {
                    val b0 = input.get(i).toInt()
                    val b1 = input.get(i + 1).toInt()
                    val s = if (isLe) ((b1 shl 8) or (b0 and 0xFF)).toShort() else ((b0 shl 8) or (b1 and 0xFF)).toShort()
                    val x = (s / 32768.0) * extra
                    val y = (processSample(x, ch) * 32767.0).toInt().coerceIn(-32768, 32767)
                    if (isLe) {
                        output.put((y and 0xFF).toByte())
                        output.put(((y shr 8) and 0xFF).toByte())
                    } else {
                        output.put(((y shr 8) and 0xFF).toByte())
                        output.put((y and 0xFF).toByte())
                    }
                    ch = (ch + 1) % chCount
                    i += 2
                }
                input.position(limit)
            }
            C.ENCODING_PCM_24BIT -> {
                var i = startPos
                while (i + 2 < limit) {
                    val b0 = input.get(i).toInt() and 0xFF
                    val b1 = input.get(i + 1).toInt() and 0xFF
                    val b2 = input.get(i + 2).toInt() and 0xFF
                    var raw = if (isLe) (b0 or (b1 shl 8) or (b2 shl 16)) else ((b0 shl 16) or (b1 shl 8) or b2)
                    if ((raw and 0x800000) != 0) raw = raw or -0x1000000
                    val x = (raw / 8388608.0) * extra
                    val y = (processSample(x, ch) * 8388607.0).toInt().coerceIn(-8388608, 8388607)
                    if (isLe) {
                        output.put((y and 0xFF).toByte())
                        output.put(((y shr 8) and 0xFF).toByte())
                        output.put(((y shr 16) and 0xFF).toByte())
                    } else {
                        output.put(((y shr 16) and 0xFF).toByte())
                        output.put(((y shr 8) and 0xFF).toByte())
                        output.put((y and 0xFF).toByte())
                    }
                    ch = (ch + 1) % chCount
                    i += 3
                }
                input.position(limit)
            }
            C.ENCODING_PCM_32BIT -> {
                var i = startPos
                while (i + 3 < limit) {
                    val b0 = input.get(i).toInt() and 0xFF
                    val b1 = input.get(i + 1).toInt() and 0xFF
                    val b2 = input.get(i + 2).toInt() and 0xFF
                    val b3 = input.get(i + 3).toInt() and 0xFF
                    val raw = if (isLe) {
                        b0 or (b1 shl 8) or (b2 shl 16) or (b3 shl 24)
                    } else {
                        (b0 shl 24) or (b1 shl 16) or (b2 shl 8) or b3
                    }
                    val x = (raw / 2147483648.0) * extra
                    val y = (processSample(x, ch) * 2147483647.0).toLong().coerceIn(-2147483648L, 2147483647L).toInt()
                    if (isLe) {
                        output.put((y and 0xFF).toByte())
                        output.put(((y shr 8) and 0xFF).toByte())
                        output.put(((y shr 16) and 0xFF).toByte())
                        output.put(((y shr 24) and 0xFF).toByte())
                    } else {
                        output.put(((y shr 24) and 0xFF).toByte())
                        output.put(((y shr 16) and 0xFF).toByte())
                        output.put(((y shr 8) and 0xFF).toByte())
                        output.put((y and 0xFF).toByte())
                    }
                    ch = (ch + 1) % chCount
                    i += 4
                }
                input.position(limit)
            }
            C.ENCODING_PCM_FLOAT -> {
                var i = startPos
                while (i + 3 < limit) {
                    val x = input.getFloat(i).toDouble() * extra
                    val y = processSample(x, ch).toFloat()
                    output.putFloat(y)
                    ch = (ch + 1) % chCount
                    i += 4
                }
                input.position(limit)
            }
            else -> output.put(input)
        }
    }
}
