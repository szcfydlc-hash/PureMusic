package com.puremusic.player.data.repository

import com.puremusic.player.data.model.Song

data class ForgottenTrack(
    val song: Song,
    val playCount: Int,
    val daysSinceLastPlayed: Int,
)

data class ForgottenEntry(
    val songId: Long,
    val playCount: Int,
    val daysSinceLastPlayed: Int,
)

object ForgottenTracksFinder {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun findForgottenEntries(
        songIds: List<Long>,
        playCounts: Map<Long, Int>,
        lastPlayedAtMs: Map<Long, Long>,
        recentSongIds: List<Long> = emptyList(),
        nowMs: Long = System.currentTimeMillis(),
        minPlayCount: Int = 2,
        minIdleDays: Int = 14,
        limit: Int = 5,
    ): List<ForgottenEntry> {
        if (songIds.isEmpty() || playCounts.isEmpty() || limit <= 0) return emptyList()

        val recentTopSet = recentSongIds.take(10).toSet()
        val timestampedCandidates = mutableListOf<ForgottenEntry>()
        val legacyFallbackCandidates = mutableListOf<ForgottenEntry>()

        for (songId in songIds) {
            val count = playCounts[songId] ?: 0
            if (count < minPlayCount) continue

            val lastMs = lastPlayedAtMs[songId]
            if (lastMs != null && lastMs > 0L) {
                val idleDays = ((nowMs - lastMs).coerceAtLeast(0L) / MILLIS_PER_DAY).toInt()
                if (idleDays >= minIdleDays && songId !in recentTopSet) {
                    timestampedCandidates.add(
                        ForgottenEntry(
                            songId = songId,
                            playCount = count,
                            daysSinceLastPlayed = idleDays,
                        ),
                    )
                }
            } else if (count >= maxOf(minPlayCount + 1, 3) && songId !in recentTopSet) {
                legacyFallbackCandidates.add(
                    ForgottenEntry(
                        songId = songId,
                        playCount = count,
                        daysSinceLastPlayed = 0,
                    ),
                )
            }
        }

        val combined = timestampedCandidates.sortedWith(
            compareByDescending<ForgottenEntry> { it.playCount.toLong() * it.daysSinceLastPlayed.coerceAtLeast(1) }
                .thenByDescending { it.playCount }
                .thenByDescending { it.daysSinceLastPlayed },
        ) + legacyFallbackCandidates.sortedByDescending { it.playCount }

        return combined.take(limit)
    }

    fun findForgottenTracks(
        songs: List<Song>,
        playCounts: Map<Long, Int>,
        lastPlayedAtMs: Map<Long, Long>,
        recentSongIds: List<Long> = emptyList(),
        nowMs: Long = System.currentTimeMillis(),
        minPlayCount: Int = 2,
        minIdleDays: Int = 14,
        limit: Int = 5,
    ): List<ForgottenTrack> {
        val byId = songs.associateBy { it.id }
        return findForgottenEntries(
            songIds = songs.map { it.id },
            playCounts = playCounts,
            lastPlayedAtMs = lastPlayedAtMs,
            recentSongIds = recentSongIds,
            nowMs = nowMs,
            minPlayCount = minPlayCount,
            minIdleDays = minIdleDays,
            limit = limit,
        ).mapNotNull { entry ->
            val song = byId[entry.songId] ?: return@mapNotNull null
            ForgottenTrack(
                song = song,
                playCount = entry.playCount,
                daysSinceLastPlayed = entry.daysSinceLastPlayed,
            )
        }
    }
}
