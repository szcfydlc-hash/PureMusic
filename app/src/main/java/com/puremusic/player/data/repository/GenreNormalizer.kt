package com.puremusic.player.data.repository

/**
 * Pure genre synonym normalizer so equivalent tags (e.g. 原声 / Soundtrack -> OST)
 * never fragment library filter chips or AI catalog output.
 */
object GenreNormalizer {
    fun normalize(raw: String): String {
        val g = raw.trim()
        if (g.isBlank()) return ""
        val low = g.lowercase()
        return when {
            low in setOf("ost", "soundtrack", "original soundtrack", "film score", "score", "anime", "tv soundtrack", "原声", "原声带", "影视原声", "电影原声", "游戏原声", "动漫原声") ||
                "soundtrack" in low || "原声" in low -> "OST"
            low in setOf("pop", "mandopop", "cantopop", "c-pop", "j-pop", "k-pop", "chinese pop", "华语流行", "流行音乐", "欧美流行", "日韩流行", "流行") -> "流行"
            low in setOf("rock", "alternative", "indie", "indie rock", "metal", "punk", "hard rock", "摇滚乐", "独立摇滚", "摇滚") -> "摇滚"
            low in setOf("r&b", "r&b/soul", "soul", "rnb", "neo-soul", "节奏布鲁斯", "灵魂乐") -> "R&B"
            low in setOf("jazz", "smooth jazz", "bossa nova", "爵士乐", "爵士") -> "爵士"
            low in setOf("classical", "orchestral", "symphony", "古典音乐", "交响乐", "古典") -> "古典"
            low in setOf("electronic", "edm", "dance", "house", "techno", "synthpop", "电音", "舞曲", "电子音乐", "电子") -> "电子"
            low in setOf("folk", "acoustic", "singer/songwriter", "country", "民谣吉他", "乡村", "校园民谣", "民谣") -> "民谣"
            low in setOf("hip-hop", "hip hop", "hip-hop/rap", "rap", "trap", "嘻哈", "饶舌", "说唱") -> "说唱"
            low in setOf("instrumental", "new age", "easy listening", "ambient", "piano", "轻音乐", "器乐", "钢琴曲", "纯音乐") -> "纯音乐"
            low in setOf("古风", "国风", "中国风", "戏腔") -> "古风"
            else -> g
        }
    }
}
