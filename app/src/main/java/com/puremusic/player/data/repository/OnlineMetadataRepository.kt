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
            val needOnline = mutableListOf<Song>()

            // Step 1: Instant zero-network local inference across the ENTIRE library (album siblings + artist/keyword rules)
            for (s in candidates) {
                val inherited = if (s.genre.isBlank()) albumKnownGenre[s.album.trim().lowercase()].orEmpty() else ""
                val ruleGenre = if (s.genre.isBlank() && inherited.isBlank()) inferGenreByLocalRules(s) else ""
                val localGenre = inherited.ifBlank { ruleGenre }
                if (localGenre.isNotBlank()) {
                    results.add(
                        AiMetadataSuggestion(
                            songId = s.id,
                            originalTitle = s.title,
                            originalArtist = s.artist,
                            originalAlbum = s.album,
                            originalGenre = s.genre,
                            suggestedArtist = s.artist,
                            suggestedAlbum = s.album,
                            suggestedGenre = localGenre,
                            selected = true,
                        ),
                    )
                } else {
                    needOnline.add(s)
                }
            }

            // Step 2: Concurrent free iTunes Search (CN store first for Chinese metadata, fallback global)
            val onlineBatch = needOnline.shuffled().take(36)
            val onlineResults = coroutineScope {
                onlineBatch.chunked(6).flatMap { batch ->
                    batch.map { s ->
                        async(Dispatchers.IO) {
                            runCatching {
                                val q = if (s.artist != "未知歌手") "${s.title} ${s.artist}" else s.title
                                val encoded = URLEncoder.encode(q, "UTF-8")
                                var first = JSONObject(
                                    httpGetText("https://itunes.apple.com/search?term=$encoded&country=CN&lang=zh_cn&entity=song&limit=1"),
                                ).optJSONArray("results")?.optJSONObject(0)
                                if (first == null) {
                                    first = JSONObject(
                                        httpGetText("https://itunes.apple.com/search?term=$encoded&entity=song&limit=1"),
                                    ).optJSONArray("results")?.optJSONObject(0)
                                }
                                first ?: return@runCatching null
                                val rawGenre = first.optString("primaryGenreName").trim()
                                val cnGenre = mapEnglishGenreToChinese(rawGenre).ifBlank { s.genre }
                                val colName = first.optString("collectionName").trim().ifBlank { s.album }
                                val artName = first.optString("artistName").trim().ifBlank { s.artist }
                                val finalAlbum = if (s.album == "未知专辑" || s.album.isBlank()) colName else s.album
                                val finalArtist = if (s.artist == "未知歌手" || s.artist.isBlank()) artName else s.artist
                                if (cnGenre != s.genre || finalAlbum != s.album || finalArtist != s.artist) {
                                    AiMetadataSuggestion(
                                        songId = s.id,
                                        originalTitle = s.title,
                                        originalArtist = s.artist,
                                        originalAlbum = s.album,
                                        originalGenre = s.genre,
                                        suggestedArtist = finalArtist,
                                        suggestedAlbum = finalAlbum,
                                        suggestedGenre = cnGenre,
                                        selected = true,
                                    )
                                } else null
                            }.getOrNull()
                        }
                    }.awaitAll().filterNotNull()
                }
            }
            results.addAll(onlineResults)
            results.distinctBy { it.songId }
        }
    }

    suspend fun analyzeLibraryMetadataWithAi(
        songs: List<Song>,
        settings: TranslationSettings,
    ): Result<List<AiMetadataSuggestion>> = withContext(Dispatchers.IO) {
        runCatching {
            val candidates = songs.filter {
                it.genre.isBlank() || it.album == "未知专辑" || it.artist == "未知歌手"
            }.ifEmpty { songs }
            if (candidates.isEmpty()) return@runCatching emptyList()
            if (settings.customApiKey.isBlank()) {
                error("请先在「设置 -> 在线翻译接口」选择 DeepSeek 等平台并填写 API Key")
            }

            // Shuffle so repeated scans cover fresh uncategorized tracks instead of sticking to the first 15
            val aiBatch = candidates.shuffled().take(20)
            val byId = aiBatch.associateBy { it.id }
            val results = mutableListOf<AiMetadataSuggestion>()
            val sysPrompt = "You are a Chinese music metadata archivist. For each song, output JSON array of {id, artist, album, genre}. " +
                "genre MUST be one of [流行, 摇滚, R&B, 爵士, 古典, 电子, 民谣, 说唱, OST, 古风, 纯音乐]. " +
                "Fix 未知专辑/未知歌手 using Simplified Chinese official names if known. Output ONLY raw JSON array."
            val listText = aiBatch.joinToString("\n") { s ->
                "${s.id}|${s.title}|${s.artist}|${s.album}"
            }
            val rawJson = callOpenAiJson(sysPrompt, listText, settings).getOrThrow()
            val cleanedJson = rawJson
                .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val arrStart = cleanedJson.indexOf('[')
            val arrEnd = cleanedJson.lastIndexOf(']')
            if (arrStart >= 0 && arrEnd > arrStart) {
                val arr = JSONArray(cleanedJson.substring(arrStart, arrEnd + 1))
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val sid = obj.optLong("id", -1L)
                    val orig = byId[sid] ?: continue
                    val newArtist = obj.optString("artist", orig.artist).trim().ifBlank { orig.artist }
                    val newAlbum = obj.optString("album", orig.album).trim().ifBlank { orig.album }
                    val newGenre = obj.optString("genre", orig.genre).trim().ifBlank { orig.genre }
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

            // Deduplicate duplicate file copies (same title + artist) & avoid recently generated songs
            val uniqueSongs = songs
                .distinctBy { "${it.title.trim().lowercase()}|${it.artist.trim().lowercase()}" }
            if (uniqueSongs.isEmpty()) error("当前曲库暂无歌曲")

            val freshFirst = uniqueSongs.filter { it.id !in recentAiPickedIds }.shuffled() +
                uniqueSongs.filter { it.id in recentAiPickedIds }.shuffled()

            if (settings.customApiKey.isBlank()) {
                val p = cleanPrompt.lowercase()
                val scored = freshFirst.filter { s ->
                    val inferred = s.genre.ifBlank { inferGenreByLocalRules(s) }
                    val hay = "${s.title} ${s.artist} ${s.album} $inferred ${s.filePath}".lowercase()
                    when {
                        "r&b" in p || "soul" in p -> "r&b" in hay || "soul" in hay
                        "摇滚" in p || "rock" in p -> "摇滚" in hay || "rock" in hay
                        "爵士" in p || "jazz" in p -> "爵士" in hay || "jazz" in hay
                        "民谣" in p || "雨" in p -> "民谣" in hay || "folk" in hay
                        "纯音乐" in p || "专注" in p || "古典" in p -> "纯音乐" in hay || "古典" in hay || "instrumental" in hay
                        "电子" in p || "运动" in p || "跑" in p || "节奏" in p -> "电子" in hay || "说唱" in hay || "r&b" in hay
                        "无损" in p || "hi-res" in p -> s.filePath.lowercase().let { ".flac" in it || ".ape" in it || ".wav" in it }
                        else -> p.split(" ", "、", "的").any { kw -> kw.length >= 2 && kw in hay }
                    }
                }
                val finalPicked = (scored + freshFirst.filter { it !in scored })
                    .distinctBy { it.id }
                    .take(20)
                finalPicked.forEach { recentAiPickedIds.add(it.id) }
                if (recentAiPickedIds.size > uniqueSongs.size * 0.75) recentAiPickedIds.clear()
                val shortTitle = cleanPrompt.replace(Regex("""挑\s*\d+\s*首"""), "").trim().take(12).ifBlank { "智能精选" }
                return@runCatching AiPlaylistResult(name = shortTitle, songIds = finalPicked.map { it.id })
            }

            // Build a diverse 130-song candidate pool (keyword-relevant + shuffled fresh songs across whole library)
            val p = cleanPrompt.lowercase()
            val relevant = freshFirst.filter { s ->
                val inferred = s.genre.ifBlank { inferGenreByLocalRules(s) }
                val hay = "${s.title} ${s.artist} ${s.album} $inferred".lowercase()
                p.split(" ", "、", "的", "和").any { kw -> kw.length >= 2 && kw in hay }
            }.take(45)
            val restPool = freshFirst.filter { it !in relevant }.take(130 - relevant.size)
            val pool = (relevant + restPool).shuffled()
            val validIds = pool.map { it.id }.toSet()

            val catalogText = pool.joinToString("\n") { s ->
                val g = s.genre.ifBlank { inferGenreByLocalRules(s) }.ifBlank { s.album }
                "${s.id}|${s.title}|${s.artist}|$g"
            }
            val sysPrompt = "You are a music curator. From the diverse local song catalog (id|title|artist|genre_or_album), " +
                "pick 15-22 DISTINCT songs that best match the user's mood/genre request and invent a poetic Chinese playlist title. " +
                "Do NOT repeat the same artist more than 3 times unless requested. " +
                "Return ONLY JSON: {\"name\": \"...\", \"songIds\": [123, 456]}."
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
            if (pickedIds.isEmpty()) error("未匹配到符合条件的本地歌曲，请换个描述试试")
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
