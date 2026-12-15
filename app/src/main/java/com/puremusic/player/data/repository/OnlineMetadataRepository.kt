package com.puremusic.player.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.puremusic.player.data.model.LyricLine
import com.puremusic.player.data.model.Song
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import com.puremusic.player.data.model.TranslationSettings
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.Charset

data class OnlineLyricCandidate(
    val id: Long,
    val trackName: String,
    val artistName: String,
    val albumName: String,
    val durationSec: Int,
    val syncedLyrics: String?,
    val plainLyrics: String?,
) {
    val hasSynced: Boolean get() = !syncedLyrics.isNullOrBlank()
    val bestLyricsText: String get() = syncedLyrics?.takeIf { it.isNotBlank() } ?: plainLyrics.orEmpty()
    val previewLines: String
        get() = bestLyricsText
            .lineSequence()
            .map { it.replace(Regex("\\[\\d{1,2}:\\d{2}(?:[.:]\\d{1,3})?]"), "").trim() }
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("\n")
}

data class SongMetaOverride(
    val title: String,
    val artist: String,
    val album: String,
    val genre: String = "",
)

data class OnlineCoverCandidate(
    val trackName: String,
    val artistName: String,
    val albumName: String,
    val previewUrl: String,
    val highResUrl: String,
)

class OnlineMetadataRepository(private val context: Context) {

    private val coversDir: File
        get() = File(context.filesDir, "custom_covers").apply { if (!exists()) mkdirs() }

    private val metaFile: File
        get() = File(context.filesDir, "custom_metadata.json")

    private val lyricsDir: File
        get() = File(context.filesDir, "custom_lyrics").apply { if (!exists()) mkdirs() }

    private fun normalizeLyricQuery(raw: String): String {
        return raw
            .replace(Regex("""[(\[（【][^)\]）】]*(?:live|伴奏|纯音乐|remaster|remix|ver\.?|版|主题曲|插曲|片尾曲|片头曲|feat\.?|ft\.?)[^)\]）】]*[)\]）】]""", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("""[(\[（【][^)\]）】]{1,28}[)\]）】]"""), " ")
            .replace(Regex("""\b(?:feat\.?|ft\.?)\s+.*$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun parseLrclibResponse(body: String, fallbackTitle: String): List<OnlineLyricCandidate> {
        val arr = JSONArray(body)
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val synced = obj.optString("syncedLyrics").takeIf { it.isNotBlank() && it != "null" }
                val plain = obj.optString("plainLyrics").takeIf { it.isNotBlank() && it != "null" }
                if (synced.isNullOrBlank() && plain.isNullOrBlank()) continue
                add(
                    OnlineLyricCandidate(
                        id = obj.optLong("id", i.toLong()),
                        trackName = obj.optString("trackName").ifBlank { fallbackTitle },
                        artistName = obj.optString("artistName").ifBlank { "未知歌手" },
                        albumName = obj.optString("albumName").orEmpty(),
                        durationSec = obj.optDouble("duration", 0.0).toInt(),
                        syncedLyrics = synced,
                        plainLyrics = plain,
                    ),
                )
            }
        }
    }

    suspend fun searchOnlineLyrics(query: String): Result<List<OnlineLyricCandidate>> = withContext(Dispatchers.IO) {
        val rawQuery = query.trim()
        if (rawQuery.isEmpty()) return@withContext Result.success(emptyList())
        val cleaned = normalizeLyricQuery(rawQuery).ifBlank { rawQuery }
        runCatching {
            val merged = LinkedHashMap<Long, OnlineLyricCandidate>()
            // Pass 1: Cleaned full query ("Title Artist")
            val primaryUrl = "https://lrclib.net/api/search?q=${URLEncoder.encode(cleaned, "UTF-8")}"
            parseLrclibResponse(httpGetText(primaryUrl), cleaned).forEach { merged[it.id] = it }

            // Pass 2: Fallback title-only fuzzy match for Chinese/mixed tracks when full query misses
            val syncedHits = merged.values.count { it.hasSynced }
            val titleOnly = cleaned.split(Regex("""\s+[-–—]\s+|\s+""")).firstOrNull()?.trim().orEmpty()
            if (syncedHits < 2 && titleOnly.isNotBlank() && titleOnly != cleaned) {
                runCatching {
                    val fallbackUrl = "https://lrclib.net/api/search?track_name=${URLEncoder.encode(titleOnly, "UTF-8")}"
                    parseLrclibResponse(httpGetText(fallbackUrl), titleOnly).forEach { merged.putIfAbsent(it.id, it) }
                }
            }

            merged.values
                .sortedWith(compareByDescending<OnlineLyricCandidate> { it.hasSynced })
                .take(18)
        }
    }

    suspend fun searchOnlineCovers(query: String): Result<List<OnlineCoverCandidate>> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty()) return@withContext Result.success(emptyList())
        runCatching {
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            val endpoint = "https://itunes.apple.com/search?term=$encoded&entity=song&limit=18"
            val body = httpGetText(endpoint)
            val root = JSONObject(body)
            val results = root.optJSONArray("results") ?: JSONArray()
            val seen = HashSet<String>()
            buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val art100 = obj.optString("artworkUrl100")
                    if (art100.isBlank()) continue
                    val highRes = art100.replace("100x100bb", "600x600bb")
                    if (!seen.add(highRes)) continue
                    add(
                        OnlineCoverCandidate(
                            trackName = obj.optString("trackName").ifBlank { cleanQuery },
                            artistName = obj.optString("artistName").ifBlank { "未知歌手" },
                            albumName = obj.optString("collectionName").ifBlank { obj.optString("trackName") },
                            previewUrl = art100.replace("100x100bb", "300x300bb"),
                            highResUrl = highRes,
                        ),
                    )
                }
            }.take(12)
        }
    }

    suspend fun saveCustomCoverFromUrl(songId: Long, imageUrl: String): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = httpGetBytes(imageUrl)
            saveCompressedCoverBytes(songId, bytes)
        }.getOrNull()
    }

    suspend fun saveCustomCoverFromUri(songId: Long, sourceUri: Uri): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@runCatching null
            saveCompressedCoverBytes(songId, bytes)
        }.getOrNull()
    }

    suspend fun clearCustomCover(songId: Long) = withContext(Dispatchers.IO) {
        coversDir.listFiles()?.forEach { f ->
            if (f.name.startsWith("song_${songId}_") || f.name == "song_${songId}.jpg") {
                runCatching { f.delete() }
            }
        }
    }

    suspend fun savePlaylistCoverFromUri(playlistId: String, sourceUri: Uri): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@runCatching null
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching null
            val maxDim = 800
            val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
                val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
                val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
                val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, w, h, true).also {
                    if (it != decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            val safePrefix = "playlist_${playlistId}_"
            coversDir.listFiles()?.forEach { f ->
                if (f.name.startsWith(safePrefix)) runCatching { f.delete() }
            }
            val outFile = File(coversDir, "${safePrefix}${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            scaled.recycle()
            Uri.fromFile(outFile)
        }.getOrNull()
    }

    suspend fun clearPlaylistCover(playlistId: String) = withContext(Dispatchers.IO) {
        val safePrefix = "playlist_${playlistId}_"
        coversDir.listFiles()?.forEach { f ->
            if (f.name.startsWith(safePrefix)) runCatching { f.delete() }
        }
    }

    suspend fun loadAllPlaylistCovers(): Map<String, Uri> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<String, Uri>()
        val files = coversDir.listFiles()?.sortedBy { it.lastModified() } ?: return@withContext result
        for (file in files) {
            if (!file.isFile || !file.name.startsWith("playlist_")) continue
            val rest = file.name.removePrefix("playlist_")
            val playlistId = rest.substringBeforeLast("_")
            if (playlistId.isNotBlank()) {
                result[playlistId] = Uri.fromFile(file)
            }
        }
        result
    }

    suspend fun loadAllCustomCovers(): Map<Long, Uri> = withContext(Dispatchers.IO) {
        val result = mutableMapOf<Long, Uri>()
        val files = coversDir.listFiles()?.sortedBy { it.lastModified() } ?: return@withContext result
        for (file in files) {
            if (!file.isFile || !file.name.startsWith("song_")) continue
            val idStr = file.name.removePrefix("song_").substringBefore("_").substringBefore(".")
            val songId = idStr.toLongOrNull() ?: continue
            result[songId] = Uri.fromFile(file)
        }
        result
    }

    suspend fun saveCustomLyricsText(songId: Long, rawText: String): Boolean = withContext(Dispatchers.IO) {
        if (rawText.isBlank()) return@withContext false
        runCatching {
            val target = File(lyricsDir, "song_${songId}.lrc")
            target.writeText(rawText.trim(), Charsets.UTF_8)
            true
        }.getOrDefault(false)
    }

    suspend fun saveCustomLyricsFromUri(songId: Long, sourceUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@runCatching false
            val utf8 = bytes.toString(Charsets.UTF_8)
            val decoded = if (!utf8.contains('\uFFFD')) {
                utf8
            } else {
                runCatching { bytes.toString(Charset.forName("GBK")) }.getOrDefault(utf8)
            }
            if (decoded.isBlank()) return@runCatching false
            File(lyricsDir, "song_${songId}.lrc").writeText(decoded.trim(), Charsets.UTF_8)
            true
        }.getOrDefault(false)
    }

    suspend fun loadAllMetaOverrides(): Map<Long, SongMetaOverride> = withContext(Dispatchers.IO) {
        if (!metaFile.exists()) return@withContext emptyMap()
        runCatching {
            val root = JSONObject(metaFile.readText(Charsets.UTF_8))
            val map = mutableMapOf<Long, SongMetaOverride>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val songId = key.toLongOrNull() ?: continue
                val obj = root.optJSONObject(key) ?: continue
                map[songId] = SongMetaOverride(
                    title = obj.optString("title"),
                    artist = obj.optString("artist"),
                    album = obj.optString("album"),
                    genre = obj.optString("genre"),
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun saveMetaOverride(songId: Long, override: SongMetaOverride) = withContext(Dispatchers.IO) {
        runCatching {
            val root = if (metaFile.exists()) {
                runCatching { JSONObject(metaFile.readText(Charsets.UTF_8)) }.getOrDefault(JSONObject())
            } else {
                JSONObject()
            }
            val obj = JSONObject().apply {
                put("title", override.title.trim())
                put("artist", override.artist.trim())
                put("album", override.album.trim())
                put("genre", override.genre.trim())
            }
            root.put(songId.toString(), obj)
            metaFile.writeText(root.toString(), Charsets.UTF_8)
        }
    }

    suspend fun clearMetaOverride(songId: Long) = withContext(Dispatchers.IO) {
        runCatching {
            if (!metaFile.exists()) return@runCatching
            val root = JSONObject(metaFile.readText(Charsets.UTF_8))
            root.remove(songId.toString())
            metaFile.writeText(root.toString(), Charsets.UTF_8)
        }
    }

    suspend fun clearCustomLyrics(songId: Long) = withContext(Dispatchers.IO) {
        val target = File(lyricsDir, "song_${songId}.lrc")
        if (target.exists()) runCatching { target.delete() }
    }

    suspend fun translateLyricsToBilingualLrc(
        lines: List<LyricLine>,
        settings: TranslationSettings = TranslationSettings(),
    ): Result<String> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext Result.failure(IllegalArgumentException("暂无可翻译歌词"))
        val srcLang = detectSourceLanguage(lines)
            ?: return@withContext Result.failure(IllegalStateException("当前歌词已是中文，无需翻译"))

        val uniqueTexts = lines.map { it.primaryText.trim() }.filter { it.isNotBlank() }.distinct()
        if (uniqueTexts.isEmpty()) return@withContext Result.failure(IllegalArgumentException("暂无有效歌词文本"))

        val translatedMapResult: Result<Map<String, String>> = if (settings.customApiKey.isNotBlank()) {
            translateWithCustomOpenAiApi(uniqueTexts, settings)
        } else {
            translateWithMyMemoryApi(uniqueTexts, srcLang)
        }

        translatedMapResult.mapCatching { map ->
            buildString {
                lines.forEach { line ->
                    val tag = formatLrcTimestamp(line.timeMs)
                    val primary = line.primaryText.trim()
                    append(tag).append(primary).append('\n')
                    val translated = map[primary]?.trim()?.takeIf { it.isNotBlank() && !it.equals(primary, ignoreCase = true) }
                        ?: line.secondaryText?.trim()?.takeIf { it.isNotBlank() }
                    if (!translated.isNullOrBlank()) {
                        append(tag).append(translated).append('\n')
                    }
                }
            }
        }
    }

    private fun detectSourceLanguage(lines: List<LyricLine>): String? {
        val sample = lines.joinToString(" ") { it.primaryText }
        var cjk = 0
        var jpKana = 0
        var koHangul = 0
        var cyrillic = 0
        var latin = 0
        for (ch in sample) {
            when (ch.code) {
                in 0x3040..0x30FF -> jpKana++
                in 0xAC00..0xD7AF -> koHangul++
                in 0x0400..0x04FF -> cyrillic++
                in 0x4E00..0x9FFF -> cjk++
                in 0x0041..0x007A -> latin++
            }
        }
        return when {
            jpKana >= 4 -> "ja"
            koHangul >= 4 -> "ko"
            cyrillic >= 6 -> "ru"
            cjk > latin && jpKana == 0 && koHangul == 0 -> null
            else -> "en"
        }
    }

    private fun translateWithMyMemoryApi(
        texts: List<String>,
        srcLang: String,
    ): Result<Map<String, String>> = runCatching {
        val langPair = "$srcLang|zh-CN"
        val out = LinkedHashMap<String, String>(texts.size)
        val sep = " ||| "
        var i = 0
        while (i < texts.size) {
            val batch = mutableListOf<String>()
            var charLen = 0
            while (i < texts.size && batch.size < 8) {
                val nextLen = texts[i].length + sep.length
                if (batch.isNotEmpty() && charLen + nextLen > 420) break
                batch.add(texts[i])
                charLen += nextLen
                i++
            }
            val joined = batch.joinToString(sep)
            val url = "https://api.mymemory.translated.net/get?q=${URLEncoder.encode(joined, "UTF-8")}&langpair=${URLEncoder.encode(langPair, "UTF-8")}"
            val body = runCatching { httpGetText(url) }.getOrNull() ?: continue
            val root = JSONObject(body)
            val translatedText = root.optJSONObject("responseData")?.optString("translatedText").orEmpty()
            if (translatedText.isNotBlank()) {
                val parts = translatedText.split(Regex("""\s*\|\|\|\s*"""))
                if (parts.size == batch.size) {
                    batch.indices.forEach { idx ->
                        val cleaned = parts[idx].trim()
                        if (cleaned.isNotBlank()) out[batch[idx]] = cleaned
                    }
                } else {
                    for (line in batch) {
                        val singleUrl = "https://api.mymemory.translated.net/get?q=${URLEncoder.encode(line, "UTF-8")}&langpair=${URLEncoder.encode(langPair, "UTF-8")}"
                        val sBody = runCatching { httpGetText(singleUrl) }.getOrNull() ?: continue
                        val sTrans = JSONObject(sBody).optJSONObject("responseData")?.optString("translatedText").orEmpty().trim()
                        if (sTrans.isNotBlank()) out[line] = sTrans
                    }
                }
            }
        }
        if (out.isEmpty()) error("公开翻译接口暂不可用，请检查网络或配置自定义 API Key")
        out
    }

    private fun translateWithCustomOpenAiApi(
        texts: List<String>,
        settings: TranslationSettings,
    ): Result<Map<String, String>> = runCatching {
        val base = settings.customBaseUrl.trim().ifBlank { "https://api.openai.com/v1" }.trimEnd('/')
        val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val model = settings.customModel.trim().ifBlank { "gpt-4o-mini" }
        val out = LinkedHashMap<String, String>(texts.size)

        texts.chunked(30).forEach { chunk ->
            val numbered = chunk.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
            val messages = JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", "You are a poetic song lyric translator. Translate each numbered line into natural Simplified Chinese. Keep the exact numbering (1. 2. ...) and line count. Output only the translated lines.")
                })
                put(JSONObject().apply {
                    put("role", "user")
                    put("content", numbered)
                })
            }
            val payload = JSONObject().apply {
                put("model", model)
                put("temperature", 0.2)
                put("messages", messages)
            }
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer ${settings.customApiKey.trim()}")
            }
            try {
                conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val code = conn.responseCode
                val respText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (code !in 200..299) error("自定义接口返回 HTTP $code")
                val content = JSONObject(respText)
                    .optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    .orEmpty()
                val respLines = content.lines().map { it.trim() }.filter { it.isNotBlank() }
                respLines.forEachIndexed { idx, rawLine ->
                    val stripped = rawLine.replace(Regex("""^\d+[\.\)、:]\s*"""), "").trim()
                    if (idx < chunk.size && stripped.isNotBlank()) {
                        out[chunk[idx]] = stripped
                    }
                }
            } finally {
                conn.disconnect()
            }
        }
        if (out.isEmpty()) error("自定义接口未返回有效译文，请检查配置")
        out
    }

    private fun formatLrcTimestamp(timeMs: Long): String {
        val safe = timeMs.coerceAtLeast(0L)
        val minutes = safe / 60_000L
        val seconds = (safe % 60_000L) / 1_000L
        val hundredths = (safe % 1_000L) / 10L
        return String.format(Locale.US, "[%02d:%02d.%02d]", minutes, seconds, hundredths)
    }

    private fun saveCompressedCoverBytes(songId: Long, rawBytes: ByteArray): Uri? {
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        val maxDim = 900
        val scaled = if (decoded.width > maxDim || decoded.height > maxDim) {
            val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height)
            val w = (decoded.width * ratio).toInt().coerceAtLeast(1)
            val h = (decoded.height * ratio).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
                if (it != decoded) decoded.recycle()
            }
        } else {
            decoded
        }
        // Remove previous cover files for this song so Coil never serves a stale URI
        coversDir.listFiles()?.forEach { f ->
            if (f.name.startsWith("song_${songId}_") || f.name == "song_${songId}.jpg") {
                runCatching { f.delete() }
            }
        }
        val outFile = File(coversDir, "song_${songId}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
        }
        scaled.recycle()
        return Uri.fromFile(outFile)
    }

    private fun httpGetText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            setRequestProperty("User-Agent", "PureMusic/8.2.0 (Android)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    data class AiMetadataSuggestion(
        val songId: Long,
        val originalTitle: String,
        val originalArtist: String,
        val originalAlbum: String,
        val originalGenre: String,
        val suggestedArtist: String,
        val suggestedAlbum: String,
        val suggestedGenre: String,
        val selected: Boolean = true,
    )

    data class AiPlaylistResult(
        val name: String,
        val songIds: List<Long>,
    )

    private fun callOpenAiJson(
        systemPrompt: String,
        userPrompt: String,
        settings: TranslationSettings,
    ): Result<String> = runCatching {
        val apiKey = settings.customApiKey.trim()
        if (apiKey.isBlank()) {
            error("请先在「设置 -> 歌词与翻译 -> 自定义接口」中填写 API Key")
        }
        val base = settings.customBaseUrl.trim().ifBlank { "https://api.openai.com/v1" }.trimEnd('/')
        val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val model = settings.customModel.trim().ifBlank { "gpt-4o-mini" }

        val messages = JSONArray().apply {
            put(JSONObject().apply {
                put("role", "system")
                put("content", systemPrompt)
            })
            put(JSONObject().apply {
                put("role", "user")
                put("content", userPrompt)
            })
        }
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.2)
            put("messages", messages)
        }
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Authorization", "Bearer $apiKey")
        }
        try {
            conn.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val respText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (code !in 200..299) error("AI 接口返回 HTTP $code")
            JSONObject(respText)
                .optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
                .trim()
        } finally {
            conn.disconnect()
        }
    }

    private val recentAiPickedIds = LinkedHashSet<Long>()

    private fun inferGenreByLocalRules(song: Song): String {
        val hay = "${song.title} ${song.artist} ${song.album} ${song.filePath}".lowercase()
        return when {
            listOf("dj", "remix", "edm", "electro", "club", "house", "techno", "dubstep", "电音").any { it in hay } -> "电子"
            listOf("ost", "原声", "主题曲", "插曲", "片尾曲", "soundtrack", "movie", "anime").any { it in hay } -> "OST"
            listOf("钢琴", "纯音乐", "轻音乐", "伴奏", "instrumental", "piano", "violin", "久石让", "坂本龙一", "bandari", "理查德", "贝多芬", "莫扎特", "肖邦").any { it in hay } ->
                if (listOf("贝多芬", "莫扎特", "肖邦", "巴赫", "交响", "symphony", "concerto").any { it in hay }) "古典" else "纯音乐"
            listOf("jazz", "爵士", "blues", "蓝调", "norah jones", "chet baker", "小野丽莎").any { it in hay } -> "爵士"
            listOf("rap", "hip-hop", "hiphop", "说唱", "嘻哈", "eminem", "kendrick", "drake", "热狗", "gai").any { it in hay } -> "说唱"
            listOf("rock", "metal", "punk", "摇滚", "beyond", "五月天", "linkin park", "coldplay", "nirvana", "queen", "汪峰", "许巍", "朴树", "逃跑计划").any { it in hay } -> "摇滚"
            listOf("folk", "民谣", "赵雷", "陈粒", "宋冬野", "好妹妹", "房东的猫", "李志", "马頔").any { it in hay } -> "民谣"
            listOf("r&b", "soul", "陶喆", "方大同", "王力宏", "rihanna", "weeknd", "bruno mars", "sistar", "cassie", "ne-yo", "usher", "alicia keys").any { it in hay } -> "R&B"
            listOf("古风", "戏腔", "银临", "河图", "霍尊", "等什么君", "双笙").any { it in hay } -> "古风"
            listOf("周杰伦", "林俊杰", "陈奕迅", "邓紫棋", "孙燕姿", "梁静茹", "张学友", "王菲", "游鸿明", "蔡依林", "薛之谦", "毛不易", "张杰", "李荣浩", "taylor swift", "adele", "ed sheeran", "charlie puth").any { it in hay } -> "流行"
            else -> ""
        }
    }

    private fun mapEnglishGenreToChinese(raw: String): String {
        val g = raw.lowercase()
        return when {
            "r&b" in g || "soul" in g -> "R&B"
            "hip-hop" in g || "rap" in g -> "说唱"
            "rock" in g || "metal" in g || "punk" in g || "alternative" in g -> "摇滚"
            "jazz" in g || "blues" in g -> "爵士"
            "classical" in g || "orchestra" in g -> "古典"
            "electronic" in g || "dance" in g || "house" in g || "edm" in g || "techno" in g -> "电子"
            "folk" in g || "country" in g || "singer/songwriter" in g || "acoustic" in g -> "民谣"
            "soundtrack" in g || "anime" in g || "ost" in g -> "OST"
            "instrumental" in g || "new age" in g -> "纯音乐"
            "pop" in g || "mandopop" in g || "cantopop" in g || "k-pop" in g || "j-pop" in g || "流行" in g -> "流行"
            else -> if (raw.isNotBlank()) "流行" else ""
        }
    }

    suspend fun quickOrganizeLibraryFree(
        songs: List<Song>,
    ): Result<List<AiMetadataSuggestion>> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = songs.filter {
                it.genre.isBlank() || it.album == "未知专辑" || it.artist == "未知歌手"
            }.ifEmpty { songs }
            if (candidates.isEmpty()) return@runCatching emptyList()

            val albumKnownGenre = songs
                .filter { it.genre.isNotBlank() && it.album.isNotBlank() && it.album != "未知专辑" }
                .groupBy { it.album.trim().lowercase() }
                .mapValues { (_, list) ->
                    list.groupingBy { it.genre.trim() }.eachCount().maxByOrNull { it.value }?.key.orEmpty()
                }

            val results = mutableListOf<AiMetadataSuggestion>()

            // Step 1: Smart filename/folder parsing + zero-network local inference
            val needOnline = mutableListOf<Song>()
            val localDrafts = mutableMapOf<Long, AiMetadataSuggestion>()

            for (s in candidates) {
                val (parsedTitle, parsedArtist, parsedAlbum) = parseLocalMetadataClues(s)
                val artistMissing = isMissingTag(s.artist, "未知歌手")
                val albumMissing = isMissingTag(s.album, "未知专辑")

                val bestArtist = if (artistMissing && parsedArtist.isNotBlank()) parsedArtist else s.artist
                val bestAlbum = if (albumMissing && parsedAlbum.isNotBlank()) parsedAlbum else s.album
                val inherited = if (s.genre.isBlank() && !isMissingTag(bestAlbum, "未知专辑")) {
                    albumKnownGenre[bestAlbum.trim().lowercase()].orEmpty()
                } else ""
                val ruleGenre = if (s.genre.isBlank() && inherited.isBlank()) {
                    inferGenreByLocalRules(s.copy(title = parsedTitle, artist = bestArtist, album = bestAlbum))
                } else ""
                val localGenre = s.genre.ifBlank { inherited.ifBlank { ruleGenre } }

                if (bestArtist != s.artist || bestAlbum != s.album || localGenre != s.genre) {
                    localDrafts[s.id] = AiMetadataSuggestion(
                        songId = s.id,
                        originalTitle = s.title,
                        originalArtist = s.artist,
                        originalAlbum = s.album,
                        originalGenre = s.genre,
                        suggestedArtist = bestArtist,
                        suggestedAlbum = bestAlbum,
                        suggestedGenre = localGenre,
                        selected = true,
                    )
                }

                // Always query verified iTunes if genre, album, or artist is STILL missing!
                val stillMissingMeta = localGenre.isBlank() ||
                    isMissingTag(bestAlbum, "未知专辑") ||
                    isMissingTag(bestArtist, "未知歌手")
                if (stillMissingMeta) {
                    needOnline.add(s.copy(title = parsedTitle, artist = bestArtist, album = bestAlbum))
                }
            }

            // Step 2: Concurrent verified iTunes Search (limit=12 + strict title/artist/duration scoring, zero blind guessing!)
            val onlineBatch = needOnline.shuffled().take(36)
            val onlineResults = coroutineScope {
                onlineBatch.chunked(6).flatMap { batch ->
                    batch.map { s ->
                        async(Dispatchers.IO) {
                            runCatching {
                                val orig = candidates.firstOrNull { it.id == s.id } ?: s
                                val bestMatch = findBestVerifiedItunesMatch(s) ?: return@runCatching null
                                val rawGenre = bestMatch.optString("primaryGenreName").trim()
                                val cnGenre = mapEnglishGenreToChinese(rawGenre).ifBlank {
                                    localDrafts[s.id]?.suggestedGenre.orEmpty().ifBlank { orig.genre }
                                }
                                val colName = cleanItunesCollectionName(bestMatch.optString("collectionName").trim())
                                val artName = bestMatch.optString("artistName").trim()

                                val draft = localDrafts[s.id]
                                val curArtist = draft?.suggestedArtist ?: orig.artist
                                val curAlbum = draft?.suggestedAlbum ?: orig.album

                                val finalArtist = if (isMissingTag(curArtist, "未知歌手") && artName.isNotBlank()) artName else curArtist
                                val finalAlbum = if (isMissingTag(curAlbum, "未知专辑") && colName.isNotBlank()) colName else curAlbum
                                val finalGenre = if (orig.genre.isBlank() && cnGenre.isNotBlank()) cnGenre else (draft?.suggestedGenre ?: orig.genre)

                                if (finalGenre != orig.genre || finalAlbum != orig.album || finalArtist != orig.artist) {
                                    AiMetadataSuggestion(
                                        songId = orig.id,
                                        originalTitle = orig.title,
                                        originalArtist = orig.artist,
                                        originalAlbum = orig.album,
                                        originalGenre = orig.genre,
                                        suggestedArtist = finalArtist,
                                        suggestedAlbum = finalAlbum,
                                        suggestedGenre = finalGenre,
                                        selected = true,
                                    )
                                } else null
                            }.getOrNull()
                        }
                    }.awaitAll().filterNotNull()
                }
            }

            val merged = LinkedHashMap<Long, AiMetadataSuggestion>()
            localDrafts.values.forEach { merged[it.songId] = it }
            onlineResults.forEach { merged[it.songId] = it }
            merged.values.toList()
        }
    }

    private fun isMissingTag(value: String, placeholder: String): Boolean {
        val v = value.trim()
        if (v.isBlank() || v == placeholder) return true
        val low = v.lowercase()
        return low in setOf("unknown", "unknown artist", "unknown album", "<unknown>", "未知", "群星", "various artists", "null", "n/a")
    }

    private fun normalizeForMatch(text: String): String {
        return text.lowercase()
            .replace(Regex("""[\(\[（【][^)\]）】]*[\)\]）】]"""), " ")
            .replace(Regex("""[^\p{L}\p{N}]"""), "")
            .trim()
    }

    private fun cleanItunesCollectionName(raw: String): String {
        return raw
            .replace(Regex("""\s*-\s*(Single|EP)$""", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun parseLocalMetadataClues(song: Song): Triple<String, String, String> {
        var cleanTitle = song.title.trim()
            .replace(Regex("""^\d{1,3}[\.\-\s_、]+"""), "")
            .replace(Regex("""\.(flac|mp3|wav|ape|m4a|ogg|aac|dsf)$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""[\[\(（【]\s*(无损|hi-?res|flac|320k|sq|hq|母带|试音碟|24bit|96khz|48khz)\s*[\]\)）】]""", RegexOption.IGNORE_CASE), "")
            .trim()

        var parsedArtist = ""
        if (isMissingTag(song.artist, "未知歌手") && " - " in cleanTitle) {
            val parts = cleanTitle.split(" - ", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parsedArtist = parts[0].trim()
                cleanTitle = parts[1].trim()
            }
        }

        // Extract album clue from parent folder if it looks like "Artist - Album" or a dedicated album folder
        var parsedAlbum = ""
        if (isMissingTag(song.album, "未知专辑") && song.folderName.isNotBlank()) {
            val fn = song.folderName.trim()
            val genericFolders = setOf("music", "download", "downloads", "audio", "qqmusic", "cloudmusic", "kugou", "kuwo", "音乐", "下载", "本地音乐", "外部打开")
            if (fn.lowercase() !in genericFolders && fn.length in 2..40) {
                parsedAlbum = if (" - " in fn) fn.substringAfter(" - ").trim() else fn
            }
        }
        return Triple(cleanTitle.ifBlank { song.title }, parsedArtist, parsedAlbum)
    }

    private fun findBestVerifiedItunesMatch(song: Song): JSONObject? {
        val artistKnown = !isMissingTag(song.artist, "未知歌手")
        val query = if (artistKnown) "${song.title} ${song.artist}" else song.title
        val encoded = URLEncoder.encode(query, "UTF-8")

        val cnArr = runCatching {
            JSONObject(
                httpGetText("https://itunes.apple.com/search?term=$encoded&country=CN&lang=zh_cn&entity=song&limit=12"),
            ).optJSONArray("results")
        }.getOrNull()

        val globalArr = if (cnArr == null || cnArr.length() == 0) {
            runCatching {
                JSONObject(
                    httpGetText("https://itunes.apple.com/search?term=$encoded&entity=song&limit=12"),
                ).optJSONArray("results")
            }.getOrNull()
        } else null

        val arr = if (cnArr != null && cnArr.length() > 0) cnArr else globalArr ?: return null
        val targetTitleNorm = normalizeForMatch(song.title)
        val targetArtistNorm = if (artistKnown) normalizeForMatch(song.artist) else ""
        val origTitleLow = song.title.lowercase()
        val junkWords = listOf("karaoke", "tribute", "instrumental", "remix", "dj版", "伴奏", "铃声", "cover", "8d")

        var bestObj: JSONObject? = null
        var bestScore = Int.MIN_VALUE

        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val candTitle = item.optString("trackName").trim()
            val candArtist = item.optString("artistName").trim()
            val candTitleNorm = normalizeForMatch(candTitle)
            val candArtistNorm = normalizeForMatch(candArtist)
            if (candTitleNorm.isBlank()) continue

            var score = 0
            // 1. Title similarity (mandatory gate)
            when {
                candTitleNorm == targetTitleNorm -> score += 55
                candTitleNorm.contains(targetTitleNorm) || targetTitleNorm.contains(candTitleNorm) -> score += 30
                else -> continue // Reject completely unrelated song titles immediately
            }

            // 2. Artist verification (prevents karaoke / cover hijacking)
            if (artistKnown && targetArtistNorm.isNotBlank()) {
                when {
                    candArtistNorm == targetArtistNorm -> score += 50
                    candArtistNorm.contains(targetArtistNorm) || targetArtistNorm.contains(candArtistNorm) -> score += 32
                    else -> score -= 45
                }
            }

            // 3. Acoustic duration fingerprint check
            val candDur = item.optLong("trackTimeMillis", 0L)
            if (song.durationMs > 10_000L && candDur > 10_000L) {
                val diffMs = kotlin.math.abs(candDur - song.durationMs)
                score += when {
                    diffMs <= 6_000L -> 35
                    diffMs <= 15_000L -> 18
                    diffMs <= 30_000L -> 5
                    diffMs >= 50_000L -> -30
                    else -> 0
                }
            }

            // 4. Penalize karaoke / remix / tribute unless user's track itself says so
            val candLow = "$candTitle ${item.optString("collectionName")}".lowercase()
            for (jw in junkWords) {
                if (jw in candLow && jw !in origTitleLow) {
                    score -= 35
                    break
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestObj = item
            }
        }
        // Strict confidence threshold: refuse low-confidence guesses!
        return if (bestScore >= 45) bestObj else null
    }

    suspend fun analyzeLibraryMetadataWithAi(
        songs: List<Song>,
        settings: TranslationSettings,
    ): Result<List<AiMetadataSuggestion>> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = songs.filter {
                it.genre.isBlank() || isMissingTag(it.album, "未知专辑") || isMissingTag(it.artist, "未知歌手")
            }.ifEmpty { songs }
            if (candidates.isEmpty()) return@runCatching emptyList()
            if (settings.customApiKey.isBlank()) {
                error("请先在「设置 -> 在线翻译接口」选择 DeepSeek 等平台并填写 API Key")
            }

            val allowedGenres = setOf("流行", "摇滚", "R&B", "爵士", "古典", "电子", "民谣", "说唱", "OST", "古风", "纯音乐")
            val aiBatch = candidates.shuffled().take(20)
            val byId = aiBatch.associateBy { it.id }

            // Pre-enrich with local folder/filename clues + verified iTunes grounding hints
            val hintsById = coroutineScope {
                aiBatch.chunked(5).flatMap { chunk ->
                    chunk.map { s ->
                        async(Dispatchers.IO) {
                            val (pTitle, pArtist, pAlbum) = parseLocalMetadataClues(s)
                            val probe = s.copy(
                                title = pTitle,
                                artist = if (isMissingTag(s.artist, "未知歌手") && pArtist.isNotBlank()) pArtist else s.artist,
                                album = if (isMissingTag(s.album, "未知专辑") && pAlbum.isNotBlank()) pAlbum else s.album,
                            )
                            val verified = runCatching { findBestVerifiedItunesMatch(probe) }.getOrNull()
                            val itAlbum = verified?.optString("collectionName")?.trim()?.let { cleanItunesCollectionName(it) }.orEmpty()
                            val itArtist = verified?.optString("artistName")?.trim().orEmpty()
                            val itGenre = verified?.optString("primaryGenreName")?.trim()?.let { mapEnglishGenreToChinese(it) }.orEmpty()
                            s.id to "cleanTitle=$pTitle;folder=${s.folderName};durSec=${s.durationMs / 1000};itunesArtist=$itArtist;itunesAlbum=$itAlbum;itunesGenre=$itGenre"
                        }
                    }.awaitAll()
                }.toMap()
            }

            val sysPrompt = "You are a strict, high-precision Chinese music metadata archivist.\n" +
                "For each song line (id|title|artist|album|currentGenre|verifiedHints), output a JSON array of objects: {id, artist, album, genre}.\n" +
                "STRICT ACCURACY RULES:\n" +
                "1. genre MUST be one of [流行, 摇滚, R&B, 爵士, 古典, 电子, 民谣, 说唱, OST, 古风, 纯音乐].\n" +
                "2. Prioritize verifiedHints (itunesArtist/itunesAlbum/itunesGenre and folder name) when non-empty.\n" +
                "3. NEVER fabricate or guess an album or artist if you are not 100% certain — keep the original value instead.\n" +
                "4. NEVER overwrite a valid non-empty album or artist unless it is missing/unknown/garbled.\n" +
                "5. Use official Simplified Chinese names for Chinese songs/artists/albums. Output ONLY raw JSON array."

            val listText = aiBatch.joinToString("\n") { s ->
                "${s.id}|${s.title}|${s.artist}|${s.album}|${s.genre}|${hintsById[s.id].orEmpty()}"
            }

            val rawJson = callOpenAiJson(sysPrompt, listText, settings).getOrThrow()
            val cleanedJson = rawJson
                .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val arrStart = cleanedJson.indexOf('[')
            val arrEnd = cleanedJson.lastIndexOf(']')
            val results = mutableListOf<AiMetadataSuggestion>()
            if (arrStart >= 0 && arrEnd > arrStart) {
                val arr = JSONArray(cleanedJson.substring(arrStart, arrEnd + 1))
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sid = obj.optLong("id", -1L)
                    val orig = byId[sid] ?: continue

                    val rawArtist = obj.optString("artist", orig.artist).trim()
                    val rawAlbum = obj.optString("album", orig.album).trim()
                    val rawGenre = obj.optString("genre", orig.genre).trim()

                    // Guard against AI hallucinations / overwriting already-valid tags
                    val newArtist = if (isMissingTag(orig.artist, "未知歌手") && !isMissingTag(rawArtist, "未知歌手")) rawArtist else orig.artist
                    val newAlbum = if (isMissingTag(orig.album, "未知专辑") && !isMissingTag(rawAlbum, "未知专辑")) rawAlbum else orig.album
                    val newGenre = if (rawGenre in allowedGenres) rawGenre else orig.genre

                    if (newArtist != orig.artist || newAlbum != orig.album || newGenre != orig.genre) {
                        results.add(
                            AiMetadataSuggestion(
                                songId = orig.id,
                                originalTitle = orig.title,
                                originalArtist = orig.artist,
                                originalAlbum = orig.album,
                                originalGenre = orig.genre,
                                suggestedArtist = newArtist,
                                suggestedAlbum = newAlbum,
                                suggestedGenre = newGenre,
                                selected = true,
                            ),
                        )
                    }
                }
            }
            results
        }
    }

    suspend fun generateAiPlaylistFromPrompt(
        prompt: String,
        songs: List<Song>,
        settings: TranslationSettings,
    ): Result<AiPlaylistResult> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPrompt = prompt.trim()
            if (cleanPrompt.isBlank()) error("请输入你想创建的歌单描述")

            val uniqueSongs = songs
                .distinctBy { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" }
            if (uniqueSongs.isEmpty()) error("当前曲库暂无歌曲")

            // Parse optional requested count (e.g., "挑 15 首")
            val requestedCount = Regex("""(\d{1,2})\s*首""").find(cleanPrompt)?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(3, 40) ?: 20

            val freshFirst = uniqueSongs.filter { it.id !in recentAiPickedIds }.shuffled() +
                uniqueSongs.filter { it.id in recentAiPickedIds }.shuffled()

            val p = cleanPrompt.lowercase()
            val stopWords = setOf("挑", "首", "适合", "听的", "的歌", "歌单", "音乐", "帮我", "创建", "生成", "一个", "一些", "推荐")
            val rawTokens = p
                .replace(Regex("""挑\s*\d+\s*首"""), " ")
                .split(Regex("""[\s,，、。/+\-_的]+"""))
                .map { it.trim() }
                .filter { it.length >= 2 && it !in stopWords }

            // Strict multi-factor relevance scorer (NEVER pads with random unrelated songs!)
            fun scoreSongForPrompt(s: Song): Int {
                val inferred = s.genre.ifBlank { inferGenreByLocalRules(s) }
                val titleLow = s.title.lowercase()
                val artistLow = s.artist.lowercase()
                val albumLow = s.album.lowercase()
                val folderLow = s.folderName.lowercase()
                val genreLow = inferred.lowercase()
                val hay = "$titleLow $artistLow $albumLow $genreLow $folderLow ${s.filePath.lowercase()}"
                var score = 0

                // Direct artist / title / album / folder keyword hits
                for (kw in rawTokens) {
                    if (kw in artistLow) score += 60
                    else if (kw in titleLow) score += 50
                    else if (kw in albumLow || kw in folderLow) score += 40
                    else if (kw in genreLow) score += 38
                    else if (kw in hay) score += 22
                }

                // Semantic genre & mood matching
                if (("r&b" in p || "节奏布鲁斯" in p || "soul" in p) && ("r&b" in hay || "soul" in hay)) score += 36
                if (("摇滚" in p || "rock" in p) && ("摇滚" in hay || "rock" in hay)) score += 36
                if (("爵士" in p || "jazz" in p || "慵懒" in p || "微醺" in p || "咖啡" in p) && ("爵士" in hay || "jazz" in hay)) score += 36
                if (("民谣" in p || "folk" in p || "雨" in p || "治愈" in p || "安静" in p) && ("民谣" in hay || "folk" in hay)) score += 36
                if (("纯音乐" in p || "专注" in p || "学习" in p || "古典" in p || "钢琴" in p || "轻音乐" in p) && ("纯音乐" in hay || "古典" in hay || "instrumental" in hay || "piano" in hay)) score += 36
                if (("电子" in p || "电音" in p || "运动" in p || "晨跑" in p || "跑步" in p || "节奏" in p || "健身" in p) && ("电子" in hay || "说唱" in hay || "edm" in hay || "hip" in hay || "dance" in hay)) score += 36
                if (("说唱" in p || "rap" in p || "嘻哈" in p) && ("说唱" in hay || "rap" in hay || "hip" in hay)) score += 36
                if (("古风" in p || "国风" in p || "戏腔" in p) && ("古风" in hay || "国风" in hay)) score += 36
                if (("ost" in p || "影视" in p || "原声" in p || "动漫" in p) && ("ost" in hay || "soundtrack" in hay)) score += 36
                if (("无损" in p || "hi-res" in p || "flac" in p || "母带" in p) && (".flac" in hay || ".ape" in hay || ".wav" in hay || ".dsf" in hay)) score += 34
                if (("粤语" in p || "港乐" in p) && ("粤" in hay || "陈奕迅" in hay || "张国荣" in hay || "王菲" in hay || "beyond" in hay || "李克勤" in hay || "张学友" in hay)) score += 34

                return score
            }

            val scoredPairs = freshFirst
                .map { s -> s to scoreSongForPrompt(s) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }

            if (settings.customApiKey.isBlank()) {
                if (scoredPairs.isEmpty()) {
                    error("曲库中暂未匹配到符合「$cleanPrompt」的歌曲，建议先做一次曲库编目或换个歌手/曲风关键词试试")
                }
                val finalPicked = scoredPairs.take(requestedCount).map { it.first }
                finalPicked.forEach { recentAiPickedIds.add(it.id) }
                if (recentAiPickedIds.size > uniqueSongs.size * 0.75) recentAiPickedIds.clear()
                val shortTitle = cleanPrompt.replace(Regex("""挑\s*\d+\s*首"""), "").replace("适合", "").replace("的歌", "").trim().take(12).ifBlank { "智能精选" }
                return@runCatching AiPlaylistResult(name = shortTitle, songIds = finalPicked.map { it.id })
            }

            // LLM mode: feed strictly high-relevance candidates first; NEVER force unrelated padding!
            val relevantSongs = scoredPairs.map { it.first }.take(70)
            val pool = if (relevantSongs.size >= 10) {
                relevantSongs
            } else {
                (relevantSongs + freshFirst.filter { it !in relevantSongs }.take(75 - relevantSongs.size))
            }
            val validIds = pool.map { it.id }.toSet()

            val catalogText = pool.joinToString("\n") { s ->
                val g = s.genre.ifBlank { inferGenreByLocalRules(s) }.ifBlank { s.album }
                "${s.id}|${s.title}|${s.artist}|$g"
            }
            val sysPrompt = "You are a strict, high-precision music curator. From the local song catalog (id|title|artist|genre_or_album), " +
                "pick ONLY songs that GENUINELY match the user's request (up to $requestedCount songs). " +
                "STRICT RULE: NEVER pad with unrelated songs just to reach a target count! " +
                "If only 4 songs genuinely match, return ONLY those 4 IDs. If none match, return empty songIds: []. " +
                "Invent a concise, poetic Chinese playlist title. " +
                """Return ONLY JSON: {"name": "...", "songIds": [123, 456]}."""
            val userMsg = "User request: $cleanPrompt\n\nCatalog:\n$catalogText"
            val rawJson = callOpenAiJson(sysPrompt, userMsg, settings).getOrThrow()
            val objStart = rawJson.indexOf('{')
            val objEnd = rawJson.lastIndexOf('}')
            if (objStart < 0 || objEnd <= objStart) error("AI 未返回有效歌单数据")
            val obj = JSONObject(rawJson.substring(objStart, objEnd + 1))
            val name = obj.optString("name").trim().ifBlank { "AI 精选歌单" }
            val idsArr = obj.optJSONArray("songIds") ?: JSONArray()
            val pickedIds = mutableListOf<Long>()
            for (i in 0 until idsArr.length()) {
                val id = idsArr.optLong(i, -1L)
                if (id in validIds && id !in pickedIds) pickedIds.add(id)
            }
            if (pickedIds.isEmpty()) error("曲库中未找到真正符合「$cleanPrompt」的歌曲，请换个描述试试")
            pickedIds.forEach { recentAiPickedIds.add(it) }
            if (recentAiPickedIds.size > uniqueSongs.size * 0.75) recentAiPickedIds.clear()
            AiPlaylistResult(name = name, songIds = pickedIds)
        }
    }

    private fun httpGetBytes(urlString: String): ByteArray {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "PureMusic/8.2.0 (Android)")
        }
        return try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }
}
