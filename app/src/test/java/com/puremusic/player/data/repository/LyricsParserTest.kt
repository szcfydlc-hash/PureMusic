package com.puremusic.player.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsParserTest {

    @Test
    fun parsesStandardLrcAndMergesBilingualLines() {
        val lrc = """
            [ti:测试歌曲]
            [ar:测试歌手]
            [00:12.34]First line
            [00:12.34]第一行翻译
            [00:25.00]Second line
        """.trimIndent()

        val lines = LyricsRepository.parseLrc(lrc)
        assertEquals(2, lines.size)
        assertEquals(12_340L, lines[0].timeMs)
        assertEquals("First line", lines[0].primaryText)
        assertEquals("第一行翻译", lines[0].secondaryText)

        assertEquals(25_000L, lines[1].timeMs)
        assertEquals("Second line", lines[1].primaryText)
        assertNull(lines[1].secondaryText)
    }

    @Test
    fun parsesYrcWordByWordLyrics() {
        val yrc = "[1000,2000](1000,500,0)你(1500,500,0)好"
        val lines = LyricsRepository.parseLrc(yrc)
        assertEquals(1, lines.size)
        assertEquals(1_000L, lines[0].timeMs)
        assertEquals("你好", lines[0].primaryText)
        assertEquals(2, lines[0].words.size)
    }

    @Test
    fun handlesEmptyOrMalformedInputGracefully() {
        assertTrue(LyricsRepository.parseLrc("").isEmpty())
        assertTrue(LyricsRepository.parseLrc("   \n\n  ").isEmpty())
    }
}
