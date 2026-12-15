package com.puremusic.player.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class GenreNormalizerTest {

    @Test
    fun soundtrackSynonymsCollapseIntoOst() {
        val variants = listOf("OST", "ost", "Soundtrack", "Original Soundtrack", "原声", "影视原声", "动漫原声")
        for (raw in variants) {
            assertEquals("Expected $raw -> OST", "OST", GenreNormalizer.normalize(raw))
        }
    }

    @Test
    fun chineseAndEnglishGenresNormalizeConsistently() {
        assertEquals("流行", GenreNormalizer.normalize("Mandopop"))
        assertEquals("流行", GenreNormalizer.normalize("华语流行"))
        assertEquals("摇滚", GenreNormalizer.normalize("Indie Rock"))
        assertEquals("R&B", GenreNormalizer.normalize("R&B/Soul"))
        assertEquals("爵士", GenreNormalizer.normalize("Bossa Nova"))
        assertEquals("古典", GenreNormalizer.normalize("Symphony"))
        assertEquals("电子", GenreNormalizer.normalize("EDM"))
        assertEquals("民谣", GenreNormalizer.normalize("Acoustic"))
        assertEquals("说唱", GenreNormalizer.normalize("Hip-Hop/Rap"))
        assertEquals("纯音乐", GenreNormalizer.normalize("Piano"))
        assertEquals("古风", GenreNormalizer.normalize("国风"))
    }

    @Test
    fun blankAndCustomTagsAreHandledSafely() {
        assertEquals("", GenreNormalizer.normalize(""))
        assertEquals("", GenreNormalizer.normalize("   "))
        assertEquals("Synthwave", GenreNormalizer.normalize("  Synthwave  "))
    }
}
