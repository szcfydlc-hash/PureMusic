package com.puremusic.player.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateDetectorTest {

    @Test
    fun `detectDuplicates groups copy suffixes and recommends lossless over lossy`() {
        val flac = TrackSnapshot(1L, "夜曲", "周杰伦", 226_000L, "/Music/周杰伦 - 夜曲.flac", 42_000_000L)
        val mp3 = TrackSnapshot(2L, "夜曲 (1)", "周杰伦", 226_800L, "/Download/夜曲(1).mp3", 9_500_000L)

        val groups = DuplicateDetector.detectDuplicatesFromSnapshots(listOf(mp3, flac))

        assertEquals(1, groups.size)
        val group = groups.first()
        assertEquals(1L, group.recommendedKeepId)
        assertEquals(2, group.items.size)
        assertEquals("FLAC", group.items.first().formatTag)
        assertTrue(group.items.first().isLossless)
        assertEquals(9_500_000L, group.reclaimableBytes)
    }

    @Test
    fun `detectDuplicates separates tracks whose durations differ beyond tolerance`() {
        val radioEdit = TrackSnapshot(1L, "Hotel California", "Eagles", 240_000L, "/Music/hc_edit.flac", 30_000_000L)
        val liveFull = TrackSnapshot(2L, "Hotel California", "Eagles", 432_000L, "/Music/hc_live.mp3", 12_000_000L)

        val groups = DuplicateDetector.detectDuplicatesFromSnapshots(listOf(radioEdit, liveFull))

        assertTrue(groups.isEmpty())
    }

    @Test
    fun `detectDuplicates picks larger file when quality scores tie`() {
        val mp3High = TrackSnapshot(10L, "渡口", "蔡琴", 183_000L, "/Music/dukou_320.mp3", 11_000_000L)
        val mp3Low = TrackSnapshot(11L, "渡口 [MP3]", "蔡琴", 183_500L, "/Music/dukou_128.mp3", 4_200_000L)

        val groups = DuplicateDetector.detectDuplicatesFromSnapshots(listOf(mp3Low, mp3High))

        assertEquals(1, groups.size)
        assertEquals(10L, groups.first().recommendedKeepId)
    }
}
