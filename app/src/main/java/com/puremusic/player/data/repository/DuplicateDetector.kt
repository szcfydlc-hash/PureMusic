package com.puremusic.player.data.repository

import com.puremusic.player.data.model.Song
import java.io.File
import java.util.Locale
import kotlin.math.abs

data class TrackSnapshot(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val filePath: String,
    val fileSizeBytes: Long,
)

data class DuplicateCandidate(
    val song: Song,
    val formatTag: String,
    val isLossless: Boolean,
    val fileSizeBytes: Long,
    val qualityScore: Int,
)

data class DuplicateGroup(
    val key: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val items: List<DuplicateCandidate>,
    val recommendedKeepId: Long,
) {
    val reclaimableBytes: Long
        get() = items.filter { it.song.id != recommendedKeepId }.sumOf { it.fileSizeBytes.coerceAtLeast(0L) }
}

data class DuplicateMetaGroup(
    val key: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val items: List<RankedTrackSnapshot>,
    val recommendedKeepId: Long,
) {
    val reclaimableBytes: Long
        get() = items.filter { it.snapshot.id != recommendedKeepId }.sumOf { it.snapshot.fileSizeBytes.coerceAtLeast(0L) }
}

data class RankedTrackSnapshot(
    val snapshot: TrackSnapshot,
    val formatTag: String,
    val isLossless: Boolean,
    val qualityScore: Int,
)

object DuplicateDetector {

    private val SUFFIX_BRACKET_REGEX = Regex(
        """\s*[\(\[【（](?:\d+|copy|dup|duplicate|副本|备份|flac|ape|wav|mp3|alac|aac|hi-?res|hires|320k|128k|sq|hq|mq|无损)[\)\]】）]\s*$""",
        RegexOption.IGNORE_CASE,
    )
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun normalizeKey(title: String, artist: String): String {
        val cleanTitle = cleanPart(title)
        val rawArtist = artist.trim()
        val cleanArtist = if (rawArtist.equals("<unknown>", ignoreCase = true) || rawArtist == "未知歌手") {
            ""
        } else {
            cleanPart(rawArtist)
        }
        return "$cleanTitle|$cleanArtist"
    }

    private fun cleanPart(raw: String): String {
        var s = raw.trim().lowercase(Locale.ROOT)
        while (true) {
            val next = s.replace(SUFFIX_BRACKET_REGEX, "").trim()
            if (next == s) break
            s = next
        }
        return s.replace(MULTI_SPACE_REGEX, " ").trim()
    }

    fun detectDuplicatesFromSnapshots(
        tracks: List<TrackSnapshot>,
        durationToleranceMs: Long = 2500L,
    ): List<DuplicateMetaGroup> {
        if (tracks.size < 2) return emptyList()

        val byKey = tracks.groupBy { normalizeKey(it.title, it.artist) }
            .filterKeys { key -> key.substringBefore('|').isNotBlank() }

        val groups = mutableListOf<DuplicateMetaGroup>()
        for ((key, bucket) in byKey) {
            if (bucket.size < 2) continue
            val sortedByDuration = bucket.sortedBy { it.durationMs }
            val clusters = mutableListOf<MutableList<TrackSnapshot>>()
            for (track in sortedByDuration) {
                val targetCluster = clusters.firstOrNull { cluster ->
                    abs(track.durationMs - cluster.first().durationMs) <= durationToleranceMs
                }
                if (targetCluster != null) {
                    targetCluster.add(track)
                } else {
                    clusters.add(mutableListOf(track))
                }
            }

            clusters.forEachIndexed { idx, cluster ->
                if (cluster.size < 2) return@forEachIndexed
                val ranked = cluster.map { snap ->
                    val ext = extractFormatTag(snap.filePath)
                    val (score, lossless) = scoreFormat(ext)
                    RankedTrackSnapshot(
                        snapshot = snap.copy(fileSizeBytes = snap.fileSizeBytes.coerceAtLeast(0L)),
                        formatTag = ext,
                        isLossless = lossless,
                        qualityScore = score,
                    )
                }.sortedWith(
                    compareByDescending<RankedTrackSnapshot> { it.qualityScore }
                        .thenByDescending { it.snapshot.fileSizeBytes }
                        .thenBy { it.snapshot.id },
                )
                val keep = ranked.first()
                groups.add(
                    DuplicateMetaGroup(
                        key = if (clusters.size > 1) "${key}#$idx" else key,
                        title = keep.snapshot.title,
                        artist = keep.snapshot.artist,
                        durationMs = keep.snapshot.durationMs,
                        items = ranked,
                        recommendedKeepId = keep.snapshot.id,
                    ),
                )
            }
        }

        return groups.sortedWith(
            compareByDescending<DuplicateMetaGroup> { it.reclaimableBytes }
                .thenByDescending { it.items.size }
                .thenBy { it.title.lowercase(Locale.ROOT) },
        )
    }

    fun detectDuplicates(
        songs: List<Song>,
        durationToleranceMs: Long = 2500L,
        fileSizeProvider: (Song) -> Long = defaultFileSizeProvider,
    ): List<DuplicateGroup> {
        val byId = songs.associateBy { it.id }
        val snapshots = songs.map { song ->
            TrackSnapshot(
                id = song.id,
                title = song.title,
                artist = song.artist,
                durationMs = song.durationMs,
                filePath = song.filePath,
                fileSizeBytes = fileSizeProvider(song).coerceAtLeast(0L),
            )
        }
        return detectDuplicatesFromSnapshots(snapshots, durationToleranceMs).map { metaGroup ->
            DuplicateGroup(
                key = metaGroup.key,
                title = metaGroup.title,
                artist = metaGroup.artist,
                durationMs = metaGroup.durationMs,
                items = metaGroup.items.mapNotNull { ranked ->
                    val song = byId[ranked.snapshot.id] ?: return@mapNotNull null
                    DuplicateCandidate(
                        song = song,
                        formatTag = ranked.formatTag,
                        isLossless = ranked.isLossless,
                        fileSizeBytes = ranked.snapshot.fileSizeBytes,
                        qualityScore = ranked.qualityScore,
                    )
                },
                recommendedKeepId = metaGroup.recommendedKeepId,
            )
        }.filter { it.items.size >= 2 }
    }

    internal fun extractFormatTag(filePath: String): String {
        val ext = filePath.substringAfterLast('.', "").trim().uppercase(Locale.US)
        return ext.ifBlank { "AUDIO" }
    }

    internal fun scoreFormat(formatTag: String): Pair<Int, Boolean> {
        return when (formatTag.uppercase(Locale.US)) {
            "DSF", "DFF", "DSD" -> 100 to true
            "WAV", "AIFF", "AIF" -> 95 to true
            "FLAC", "APE", "WV", "TTA" -> 90 to true
            "ALAC" -> 82 to true
            "M4A", "AAC", "OGG", "OPUS" -> 60 to false
            "MP3", "WMA" -> 40 to false
            else -> 30 to false
        }
    }

    val defaultFileSizeProvider: (Song) -> Long = { song ->
        runCatching {
            if (song.filePath.isNotBlank()) {
                File(song.filePath).takeIf { it.exists() }?.length() ?: 0L
            } else {
                0L
            }
        }.getOrDefault(0L)
    }
}
