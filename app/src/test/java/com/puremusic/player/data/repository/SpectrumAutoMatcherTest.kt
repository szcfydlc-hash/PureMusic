package com.puremusic.player.data.repository

import com.puremusic.player.data.model.SpectrumStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class SpectrumAutoMatcherTest {

    @Test
    fun `matches rock and electronic genres to silk ribbon`() {
        assertEquals(SpectrumStyle.SILK_RIBBON, SpectrumAutoMatcher.matchSpectrum(genre = "Rock"))
        assertEquals(SpectrumStyle.SILK_RIBBON, SpectrumAutoMatcher.matchSpectrum(genre = "电子音乐"))
    }

    @Test
    fun `matches jazz and rnb genres to harmonic strings`() {
        assertEquals(SpectrumStyle.HARMONIC_STRINGS, SpectrumAutoMatcher.matchSpectrum(genre = "Jazz"))
        assertEquals(SpectrumStyle.HARMONIC_STRINGS, SpectrumAutoMatcher.matchSpectrum(genre = "Neo-Soul"))
    }

    @Test
    fun `matches classical folk and instrumental to dot matrix`() {
        assertEquals(SpectrumStyle.DOT_MATRIX, SpectrumAutoMatcher.matchSpectrum(genre = "古典音乐"))
        assertEquals(SpectrumStyle.DOT_MATRIX, SpectrumAutoMatcher.matchSpectrum(genre = "Folk"))
        assertEquals(SpectrumStyle.DOT_MATRIX, SpectrumAutoMatcher.matchSpectrum(genre = "纯音乐"))
    }

    @Test
    fun `matches ost and gufeng to ink mountain`() {
        assertEquals(SpectrumStyle.INK_MOUNTAIN, SpectrumAutoMatcher.matchSpectrum(genre = "Original Soundtrack"))
        assertEquals(SpectrumStyle.INK_MOUNTAIN, SpectrumAutoMatcher.matchSpectrum(genre = "古风"))
        assertEquals(SpectrumStyle.INK_MOUNTAIN, SpectrumAutoMatcher.matchSpectrum(title = "Interstellar OST"))
    }
}
