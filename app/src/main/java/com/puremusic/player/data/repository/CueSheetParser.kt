package com.puremusic.player.data.repository

import com.puremusic.player.data.model.Song
import java.io.File
import java.nio.charset.Charset

/**
 * Lightweight, zero-dependency .cue sheet parser for single-file lossless albums
 * (.flac / .ape / .wav + .cue). Automatically handles UTF-8 and GBK/GB18030 encodings.
 */
object CueSheetParser {

    data class CueTrack(
        val trackNumber: Int,
        val title: String,
        val performer: String,
        val startMs: Long,
    )

    private val timeRegex = Regex("""INDEX\s+01\s+(\d{1,3}):(\d{2}):(\d{2})""", RegexOption.IGNORE_CASE)
    private val trackRegex = Regex("""TRACK\s+(\d+)\s+AUDIO""", RegexOption.IGNORE_CASE)
    private val fileRegex = Regex("""FILE\s+"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val quotedValueRegex = Regex("\"([^\"]*)\"")

    fun expandSongsWithCue(rawSongs: List<Song>): List<Song> {
        if (rawSongs.isEmpty()) return rawSongs
        val result = ArrayList<Song>(rawSongs.size + 16)
        val dirCueCache = HashMap<String, List<Pair<File, String>>>()

        for (song in rawSongs) {
            val path = song.filePath
            if (path.isBlank() || song.durationMs < 60_000L) {
                result.add(song)
                continue
            }
            val audioFile = File(path)
            val parent = audioFile.parentFile
            if (parent == null || !audioFile.exists()) {
                result.add(song)
                continue
            }

            val cueFile = findMatchingCueFile(audioFile, parent, dirCueCache)
            if (cueFile == null) {
                result.add(song)
                continue
            }

            val parsed = runCatching { parseCueForAudio(cueFile, audioFile.name, song) }.getOrNull()
            if (parsed != null && parsed.size >= 2) {
                result.addAll(parsed)
            } else {
                result.add(song)
            }
        }
        return result
    }

    private fun findMatchingCueFile(
        audioFile: File,
        parent: File,
        dirCueCache: HashMap<String, List<Pair<File, String>>>,
    ): File? {
        val baseName = audioFile.nameWithoutExtension
        val directCue = File(parent, "$baseName.cue")
        if (directCue.exists() && directCue.isFile) return directCue

        val fullNameCue = File(parent, "${audioFile.name}.cue")
        if (fullNameCue.exists() && fullNameCue.isFile) return fullNameCue

        val dirKey = parent.absolutePath
        val cuesInDir = dirCueCache.getOrPut(dirKey) {
            parent.listFiles { f -> f.isFile && f.extension.equals("cue", ignoreCase = true) }
                ?.map { it to readCueText(it) }
                ?: emptyList()
        }
        for ((cue, text) in cuesInDir) {
            val refName = fileRegex.find(text)?.groupValues?.getOrNull(1)
            if (refName != null && File(refName).name.equals(audioFile.name, ignoreCase = true)) {
                return cue
            }
        }
        return null
    }

    private fun readCueText(file: File): String {
        val bytes = file.readBytes()
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        val utf8 = String(bytes, Charsets.UTF_8)
        // Heuristic: if UTF-8 replacement char appears, fallback to GB18030/GBK (common in Chinese lossless rips)
        if (utf8.contains('\uFFFD')) {
            val gbk = runCatching { Charset.forName("GB18030") }.getOrElse { Charset.forName("GBK") }
            return String(bytes, gbk)
        }
        return utf8
    }

    private fun parseCueForAudio(cueFile: File, audioFileName: String, baseSong: Song): List<Song> {
        val text = readCueText(cueFile)
        val lines = text.lines()

        var albumTitle = baseSong.album
        var albumPerformer = baseSong.artist
        var activeFileMatched = true
        var sawFileTag = false

        var currentTrackNum = -1
        var currentTitle: String? = null
        var currentPerformer: String? = null
        val tracks = mutableListOf<CueTrack>()

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            val fileMatch = fileRegex.find(line)
            if (fileMatch != null) {
                sawFileTag = true
                val targetName = File(fileMatch.groupValues[1]).name
                activeFileMatched = targetName.equals(audioFileName, ignoreCase = true) ||
                    File(targetName).nameWithoutExtension.equals(File(audioFileName).nameWithoutExtension, ignoreCase = true)
                continue
            }

            if (sawFileTag && !activeFileMatched && currentTrackNum < 0) continue

            val trackMatch = trackRegex.find(line)
            if (trackMatch != null) {
                if (sawFileTag && !activeFileMatched) {
                    currentTrackNum = -1
                    continue
                }
                currentTrackNum = trackMatch.groupValues[1].toIntOrNull() ?: -1
                currentTitle = null
                currentPerformer = null
                continue
            }

            if (line.startsWith("TITLE", ignoreCase = true)) {
                val value = extractValue(line, "TITLE")
                if (value.isNotBlank()) {
                    if (currentTrackNum < 0) albumTitle = value else currentTitle = value
                }
                continue
            }

            if (line.startsWith("PERFORMER", ignoreCase = true)) {
                val value = extractValue(line, "PERFORMER")
                if (value.isNotBlank()) {
                    if (currentTrackNum < 0) albumPerformer = value else currentPerformer = value
                }
                continue
            }

            if (currentTrackNum >= 0 && (!sawFileTag || activeFileMatched)) {
                val idxMatch = timeRegex.find(line)
                if (idxMatch != null) {
                    val mm = idxMatch.groupValues[1].toLongOrNull() ?: 0L
                    val ss = idxMatch.groupValues[2].toLongOrNull() ?: 0L
                    val ff = idxMatch.groupValues[3].toLongOrNull() ?: 0L
                    val startMs = (mm * 60L + ss) * 1000L + (ff * 1000L) / 75L
                    tracks.add(
                        CueTrack(
                            trackNumber = currentTrackNum,
                            title = currentTitle ?: "Track ${currentTrackNum.toString().padStart(2, '0')}",
                            performer = currentPerformer ?: albumPerformer,
                            startMs = startMs.coerceIn(0L, baseSong.durationMs),
                        ),
                    )
                    currentTrackNum = -1
                }
            }
        }

        if (tracks.size < 2) return emptyList()

        return tracks.mapIndexed { idx, track ->
            val nextStart = tracks.getOrNull(idx + 1)?.startMs ?: baseSong.durationMs
            val safeEnd = nextStart.coerceIn(track.startMs + 1_000L, baseSong.durationMs)
            val segDuration = (safeEnd - track.startMs).coerceAtLeast(1_000L)
            val virtualId = -(kotlin.math.abs(baseSong.id) * 1000L + track.trackNumber)
            baseSong.copy(
                id = virtualId,
                title = track.title,
                artist = track.performer,
                album = albumTitle,
                durationMs = segDuration,
                clipStartMs = track.startMs,
                clipEndMs = safeEnd,
            )
        }
    }

    private fun extractValue(line: String, keyword: String): String {
        val q = quotedValueRegex.find(line)?.groupValues?.getOrNull(1)
        if (q != null) return q.trim()
        return line.removePrefix(keyword).trim().trim('"')
    }
}
