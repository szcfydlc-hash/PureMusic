package com.puremusic.player.data.repository

import com.puremusic.player.data.model.Song
import com.puremusic.player.data.model.SpectrumStyle
import java.util.Locale

object SpectrumAutoMatcher {

    fun matchSpectrumStyle(song: Song): SpectrumStyle =
        matchSpectrum(title = song.title, album = song.album, genre = song.genre)

    fun matchSpectrum(title: String = "", album: String = "", genre: String = ""): SpectrumStyle {
        val normalizedGenre = GenreNormalizer.normalize(genre)
        when (normalizedGenre) {
            "OST", "古风" -> return SpectrumStyle.INK_MOUNTAIN
            "爵士", "R&B" -> return SpectrumStyle.HARMONIC_STRINGS
            "民谣", "古典", "纯音乐" -> return SpectrumStyle.DOT_MATRIX
            "摇滚", "电子", "流行", "说唱" -> return SpectrumStyle.SILK_RIBBON
        }

        val combined = listOf(genre, title, album)
            .joinToString(" ")
            .lowercase(Locale.ROOT)

        return when {
            containsAny(combined, "ost", "soundtrack", "epic", "symphony", "原声", "影视", "史诗", "古风", "国风", "交响", "配乐") ->
                SpectrumStyle.INK_MOUNTAIN
            containsAny(combined, "jazz", "blues", "r&b", "soul", "bossa", "爵士", "蓝调", "布鲁斯", "灵魂") ->
                SpectrumStyle.HARMONIC_STRINGS
            containsAny(combined, "folk", "classical", "instrumental", "acoustic", "ambient", "piano", "民谣", "古典", "纯音乐", "轻音乐", "钢琴", "器乐") ->
                SpectrumStyle.DOT_MATRIX
            else -> SpectrumStyle.SILK_RIBBON
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { it in text }
    }
}
