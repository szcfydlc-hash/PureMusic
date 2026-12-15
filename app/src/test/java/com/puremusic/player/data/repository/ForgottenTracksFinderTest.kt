package com.puremusic.player.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ForgottenTracksFinderTest {

    @Test
    fun `finds high play count songs absent for at least minIdleDays`() {
        val dayMs = 86_400_000L
        val now = 200 * dayMs

        val result = ForgottenTracksFinder.findForgottenEntries(
            songIds = listOf(1L, 2L, 3L),
            playCounts = mapOf(1L to 20, 2L to 15, 3L to 30),
            lastPlayedAtMs = mapOf(
                1L to now - 90 * dayMs,
                2L to now - 3 * dayMs,
                3L to now - 40 * dayMs,
            ),
            recentSongIds = listOf(2L),
            nowMs = now,
            minPlayCount = 2,
            minIdleDays = 14,
        )

        assertEquals(2, result.size)
        assertEquals(1L, result[0].songId)
        assertEquals(90, result[0].daysSinceLastPlayed)
        assertEquals(3L, result[1].songId)
        assertEquals(40, result[1].daysSinceLastPlayed)
    }

    @Test
    fun `falls back to legacy high play count tracks without timestamps outside recent list`() {
        val result = ForgottenTracksFinder.findForgottenEntries(
            songIds = listOf(1L, 2L),
            playCounts = mapOf(1L to 8, 2L to 12),
            lastPlayedAtMs = emptyMap(),
            recentSongIds = listOf(2L),
        )

        assertEquals(1, result.size)
        assertEquals(1L, result[0].songId)
        assertEquals(0, result[0].daysSinceLastPlayed)
    }

    @Test
    fun `excludes low play count tracks`() {
        val dayMs = 86_400_000L
        val now = 100 * dayMs
        val result = ForgottenTracksFinder.findForgottenEntries(
            songIds = listOf(1L),
            playCounts = mapOf(1L to 1),
            lastPlayedAtMs = mapOf(1L to now - 60 * dayMs),
            nowMs = now,
        )

        assertTrue(result.isEmpty())
    }
}
