package com.puremusic.player.data.repository

import android.content.Context
import com.puremusic.player.data.model.Song
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap

/**
 * Fast header-only parser for ReplayGain tags (FLAC VorbisComment & MP3 ID3v2 TXXX).
 * Reads only the leading metadata header without decoding audio frames.
 */
object ReplayGainParser {

    private val cache = ConcurrentHashMap<Long, Float>()
    private val dbRegex = Regex("""([+-]?\d+(?:\.\d+)?)\s*dB""", RegexOption.IGNORE_CASE)

    fun readTrackGainDb(context: Context, song: Song?): Float {
        if (song == null) return 0f
        cache[song.id]?.let { return it }

        val parsed = runCatching {
            context.contentResolver.openInputStream(song.contentUri)?.use { stream ->
                parseHeaderGainDb(stream)
            } ?: 0f
        }.getOrDefault(0f).coerceIn(-12f, 12f)

        cache[song.id] = parsed
        return parsed
    }

    private fun parseHeaderGainDb(stream: InputStream): Float {
        val header = ByteArray(4)
        if (stream.read(header) < 4) return 0f
        val magic = String(header, StandardCharsets.ISO_8859_1)

        return when {
            magic == "fLaC" -> parseFlacVorbisReplayGain(stream)
            magic.startsWith("ID3") -> parseId3v2ReplayGain(header[3].toInt() and 0xFF, stream)
            else -> 0f
        }
    }

    private fun parseFlacVorbisReplayGain(stream: InputStream): Float {
        var trackGain: Float? = null
        var albumGain: Float? = null
        var isLast = false
        val blockHeader = ByteArray(4)

        while (!isLast) {
            if (readFully(stream, blockHeader) < 4) break
            val b0 = blockHeader[0].toInt() and 0xFF
            isLast = (b0 and 0x80) != 0
            val blockType = b0 and 0x7F
            val length = ((blockHeader[1].toInt() and 0xFF) shl 16) or
                ((blockHeader[2].toInt() and 0xFF) shl 8) or
                (blockHeader[3].toInt() and 0xFF)

            if (length <= 0 || length > 512_000) break

            if (blockType == 4) {
                val data = ByteArray(length)
                if (readFully(stream, data) < length) break
                val comments = extractVorbisComments(data)
                for (c in comments) {
                    val eq = c.indexOf('=')
                    if (eq <= 0) continue
                    val key = c.substring(0, eq).trim().uppercase()
                    val valStr = c.substring(eq + 1).trim()
                    if (key == "REPLAYGAIN_TRACK_GAIN") {
                        trackGain = parseDbValue(valStr)
                    } else if (key == "REPLAYGAIN_ALBUM_GAIN") {
                        albumGain = parseDbValue(valStr)
                    }
                }
                break
            } else {
                skipFully(stream, length.toLong())
            }
        }
        return trackGain ?: albumGain ?: 0f
    }

    private fun extractVorbisComments(data: ByteArray): List<String> {
        var pos = 0
        fun readLeInt(): Int {
            if (pos + 4 > data.size) return -1
            val v = (data[pos].toInt() and 0xFF) or
                ((data[pos + 1].toInt() and 0xFF) shl 8) or
                ((data[pos + 2].toInt() and 0xFF) shl 16) or
                ((data[pos + 3].toInt() and 0xFF) shl 24)
            pos += 4
            return v
        }
        val vendorLen = readLeInt()
        if (vendorLen < 0 || pos + vendorLen > data.size) return emptyList()
        pos += vendorLen
        val count = readLeInt()
        if (count <= 0 || count > 512) return emptyList()
        val list = ArrayList<String>(count)
        repeat(count) {
            val len = readLeInt()
            if (len < 0 || pos + len > data.size) return list
            list.add(String(data, pos, len, StandardCharsets.UTF_8))
            pos += len
        }
        return list
    }

    private fun parseId3v2ReplayGain(majorVersion: Int, stream: InputStream): Float {
        val restHeader = ByteArray(6)
        if (readFully(stream, restHeader) < 6) return 0f
        val tagSize = ((restHeader[2].toInt() and 0x7F) shl 21) or
            ((restHeader[3].toInt() and 0x7F) shl 14) or
            ((restHeader[4].toInt() and 0x7F) shl 7) or
            (restHeader[5].toInt() and 0x7F)
        if (tagSize <= 0) return 0f
        val readLimit = tagSize.coerceAtMost(262_144)
        val tagBytes = ByteArray(readLimit)
        val actual = readFully(stream, tagBytes)
        if (actual <= 10) return 0f

        var pos = 0
        var trackGain: Float? = null
        var albumGain: Float? = null

        while (pos + 10 <= actual) {
            val frameId = String(tagBytes, pos, 4, StandardCharsets.ISO_8859_1)
            if (frameId[0] == '\u0000') break
            val frameSize = if (majorVersion >= 4) {
                ((tagBytes[pos + 4].toInt() and 0x7F) shl 21) or
                    ((tagBytes[pos + 5].toInt() and 0x7F) shl 14) or
                    ((tagBytes[pos + 6].toInt() and 0x7F) shl 7) or
                    (tagBytes[pos + 7].toInt() and 0x7F)
            } else {
                ((tagBytes[pos + 4].toInt() and 0xFF) shl 24) or
                    ((tagBytes[pos + 5].toInt() and 0xFF) shl 16) or
                    ((tagBytes[pos + 6].toInt() and 0xFF) shl 8) or
                    (tagBytes[pos + 7].toInt() and 0xFF)
            }
            pos += 10
            if (frameSize <= 0 || pos + frameSize > actual) break

            if (frameId == "TXXX") {
                val payload = decodeTxxx(tagBytes, pos, frameSize)
                if (payload != null) {
                    val (desc, value) = payload
                    val key = desc.trim().lowercase()
                    if (key == "replaygain_track_gain") trackGain = parseDbValue(value)
                    else if (key == "replaygain_album_gain") albumGain = parseDbValue(value)
                }
            }
            pos += frameSize
        }
        return trackGain ?: albumGain ?: 0f
    }

    private fun decodeTxxx(buf: ByteArray, offset: Int, len: Int): Pair<String, String>? {
        if (len < 2) return null
        val enc = buf[offset].toInt() and 0xFF
        val charset = when (enc) {
            0 -> StandardCharsets.ISO_8859_1
            1 -> StandardCharsets.UTF_16
            2 -> StandardCharsets.UTF_16BE
            else -> StandardCharsets.UTF_8
        }
        val text = String(buf, offset + 1, len - 1, charset)
        val sep = text.indexOf('\u0000')
        if (sep <= 0) return null
        return text.substring(0, sep) to text.substring(sep + 1).trimEnd('\u0000')
    }

    private fun parseDbValue(str: String): Float? {
        val m = dbRegex.find(str)
        val numStr = m?.groupValues?.getOrNull(1) ?: str.trim()
        return numStr.toFloatOrNull()
    }

    private fun readFully(stream: InputStream, dest: ByteArray): Int {
        var total = 0
        while (total < dest.size) {
            val n = stream.read(dest, total, dest.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }

    private fun skipFully(stream: InputStream, bytes: Long) {
        var remaining = bytes
        while (remaining > 0) {
            val skipped = stream.skip(remaining)
            if (skipped <= 0) {
                if (stream.read() < 0) break
                remaining--
            } else {
                remaining -= skipped
            }
        }
    }
}
