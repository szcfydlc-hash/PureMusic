package com.puremusic.player.data.repository

import android.content.ContentUris
import android.content.Context
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaScannerConnection
import com.puremusic.player.data.model.AudioTechSpec
import java.util.Locale
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.puremusic.player.data.model.Album
import com.puremusic.player.data.model.Artist
import com.puremusic.player.data.model.MusicFolder
import com.puremusic.player.data.model.Song
import com.puremusic.player.data.model.SortOrder
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

class MusicRepository(private val context: Context) {

    private val albumArtBaseUri: Uri = Uri.parse("content://media/external/audio/albumart")
    private val audioExtensions = setOf("mp3", "flac", "wav", "m4a", "alac", "aac", "ogg", "opus", "wma", "ape", "aiff", "aif", "mka")

    suspend fun triggerMediaScanAndLoad(): List<Song> = withContext(Dispatchers.IO) {
        val roots = listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
        ).filter { it != null && it.exists() && it.isDirectory }

        val pathsToScan = buildList {
            for (dir in roots) {
                runCatching {
                    dir.walkTopDown()
                        .maxDepth(4)
                        .filter { it.isFile && it.extension.lowercase() in audioExtensions }
                        .take(150)
                        .forEach { add(it.absolutePath) }
                }
            }
        }

        if (pathsToScan.isNotEmpty()) {
            val done = CompletableDeferred<Unit>()
            val remaining = AtomicInteger(pathsToScan.size)
            runCatching {
                MediaScannerConnection.scanFile(
                    context,
                    pathsToScan.toTypedArray(),
                    null,
                ) { _, _ ->
                    if (remaining.decrementAndGet() <= 0 && !done.isCompleted) {
                        done.complete(Unit)
                    }
                }
            }.onFailure {
                if (!done.isCompleted) done.complete(Unit)
            }
            withTimeoutOrNull(2_500L) { done.await() }
        }

        loadLocalSongs()
    }

    suspend fun loadLocalSongs(
        cueSupportEnabled: Boolean = true,
        customFolders: Set<String> = emptySet(),
    ): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATE_ADDED)
            @Suppress("DEPRECATION")
            add(MediaStore.Audio.Media.DATA)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Audio.Media.RELATIVE_PATH)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            @Suppress("DEPRECATION")
            val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
            val relPathCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                cursor.getColumnIndex(MediaStore.Audio.Media.RELATIVE_PATH)
            } else {
                -1
            }
            val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
            } else {
                -1
            }

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol)?.let(::sanitizeTagText)?.takeIf { it.isNotBlank() } ?: "未知歌曲"
                val rawArtist = cursor.getString(artistCol)
                val cleanArtist = rawArtist?.let(::sanitizeTagText).orEmpty()
                val artist = if (cleanArtist.isBlank() || cleanArtist == "<unknown>") "未知歌手" else cleanArtist
                val rawAlbum = cursor.getString(albumCol)
                val cleanAlbum = rawAlbum?.let(::sanitizeTagText).orEmpty()
                val album = if (cleanAlbum.isBlank() || cleanAlbum == "<unknown>") "未知专辑" else cleanAlbum
                val albumId = cursor.getLong(albumIdCol)
                val durationMs = cursor.getLong(durationCol)
                val dateAddedSec = cursor.getLong(dateAddedCol)

                val filePath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                val relPath = if (relPathCol >= 0) cursor.getString(relPathCol).orEmpty() else ""
                val (folderName, folderPath) = parseFolderInfo(relPath.ifBlank { filePath }, useRelPath = relPath.isNotBlank())

                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id,
                )
                val albumArtUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentUri
                } else {
                    ContentUris.withAppendedId(albumArtBaseUri, albumId)
                }

                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        albumId = albumId,
                        durationMs = durationMs,
                        contentUri = contentUri,
                        albumArtUri = albumArtUri,
                        folderName = folderName,
                        folderPath = folderPath,
                        filePath = filePath,
                        dateAddedSec = dateAddedSec,
                        genre = normalizeGenre(if (genreCol >= 0) cursor.getString(genreCol) else null),
                    ),
                )
            }
        }
        // Dual-engine supplemental filesystem scan for .ape & MediaStore-missed lossless files
        val supplemental = scanDirectAudioFiles(songs, customFolders)
        if (supplemental.isNotEmpty()) {
            songs.addAll(supplemental)
        }
        if (cueSupportEnabled) CueSheetParser.expandSongsWithCue(songs) else songs
    }

    private val directScanExtensions = setOf("ape", "flac", "wav", "alac", "m4a", "mp3", "ogg", "opus", "aiff", "dsf", "dff")
    private val trackPrefixRegex = Regex("""^\d{1,3}\s*[-._\s]\s*""")

    private fun scanDirectAudioFiles(
        existingSongs: List<Song>,
        customFolders: Set<String>,
    ): List<Song> {
        val seenPaths = HashSet<String>(existingSongs.size * 2)
        val candidateDirs = LinkedHashSet<File>()
        existingSongs.forEach { s ->
            if (s.filePath.isNotBlank()) {
                seenPaths.add(s.filePath.lowercase())
                File(s.filePath).parentFile?.takeIf { it.isDirectory }?.let { candidateDirs.add(it) }
            }
        }

        // Default public audio roots
        listOf(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
        ).filter { it.exists() && it.isDirectory }.forEach { candidateDirs.add(it) }

        // User-added custom scan folders
        customFolders.forEach { rawPath ->
            val resolved = resolveFolderPath(rawPath)
            val dir = File(resolved)
            if (dir.exists() && dir.isDirectory) {
                candidateDirs.add(dir)
            }
        }

        val discovered = mutableListOf<Song>()
        val visitedDirs = HashSet<String>()

        fun walk(dir: File, depth: Int) {
            if (depth > 6) return
            val canonical = runCatching { dir.canonicalPath }.getOrDefault(dir.absolutePath)
            if (!visitedDirs.add(canonical)) return
            val name = dir.name
            if (name.startsWith(".") || canonical.contains("/Android/data", ignoreCase = true)) return

            val children = dir.listFiles() ?: return
            for (child in children) {
                if (child.isDirectory) {
                    walk(child, depth + 1)
                } else if (child.isFile) {
                    val ext = child.extension.lowercase()
                    if (ext !in directScanExtensions) continue
                    val absPath = child.absolutePath
                    if (!seenPaths.add(absPath.lowercase())) continue
                    if (child.length() < 16_384L) continue // skip tiny corrupted/empty stubs

                    val rawBase = child.nameWithoutExtension.trim()
                    val parentName = child.parentFile?.name?.trim().orEmpty().ifBlank { "本地音乐" }
                    val parts = rawBase.split(" - ", limit = 2)
                    val (artist, title) = if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                        parts[0].trim() to trackPrefixRegex.replace(parts[1].trim(), "").ifBlank { parts[1].trim() }
                    } else {
                        "未知歌手" to trackPrefixRegex.replace(rawBase, "").ifBlank { rawBase }
                    }
                    val folderPath = child.parentFile?.absolutePath ?: ""
                    val stableId = (kotlin.math.abs(absPath.hashCode().toLong()) + 9_000_000_000L)
                    val stableAlbumId = (kotlin.math.abs(folderPath.hashCode().toLong()) + 8_000_000_000L)
                    val fileUri = Uri.fromFile(child)

                    discovered.add(
                        Song(
                            id = stableId,
                            title = title,
                            artist = artist,
                            album = parentName,
                            albumId = stableAlbumId,
                            durationMs = 0L,
                            contentUri = fileUri,
                            albumArtUri = fileUri,
                            folderName = parentName,
                            folderPath = folderPath,
                            filePath = absPath,
                            dateAddedSec = child.lastModified() / 1000L,
                            genre = "",
                        ),
                    )
                }
            }
        }

        candidateDirs.forEach { walk(it, 0) }
        return discovered
    }

    private fun resolveFolderPath(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.startsWith("/")) return trimmed
        val decoded = runCatching { Uri.decode(trimmed) }.getOrDefault(trimmed)
        val treeIdx = decoded.indexOf("/tree/")
        if (treeIdx >= 0) {
            val docId = decoded.substring(treeIdx + 6)
            if (docId.startsWith("primary:", ignoreCase = true)) {
                val rel = docId.substringAfter(":")
                return File(Environment.getExternalStorageDirectory(), rel).absolutePath
            }
            val colonIdx = docId.indexOf(':')
            if (colonIdx > 0) {
                val vol = docId.substring(0, colonIdx)
                val rel = docId.substring(colonIdx + 1)
                return "/storage/$vol/$rel"
            }
        }
        return trimmed
    }

    fun sortSongs(songs: List<Song>, order: SortOrder): List<Song> = when (order) {
        SortOrder.TITLE -> songs.sortedBy { it.title.lowercase() }
        SortOrder.ARTIST -> songs.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
        SortOrder.DURATION -> songs.sortedByDescending { it.durationMs }
        SortOrder.DATE_ADDED -> songs.sortedByDescending { it.dateAddedSec }
    }

    private val albumNoiseRegex = Regex(
        "\\s*(?:\\((?:deluxe|remastered|explicit|bonus|special|standard|hi-res|24bit|flac|ape|cd\\d+|disc\\s*\\d+)[^)]*\\)|\\[(?:flac|ape|wav|24bit|hi-res|deluxe|cd\\d+)[^\\]]*\\])\\s*$",
        RegexOption.IGNORE_CASE,
    )

    private fun normalizeAlbumKey(album: String, fallbackAlbumId: Long): String {
        var cleaned = album.trim()
        while (true) {
            val next = albumNoiseRegex.replace(cleaned, "").trim()
            if (next == cleaned) break
            cleaned = next
        }
        if (cleaned.isBlank() || cleaned == "未知专辑") return "__unknown_$fallbackAlbumId"
        return cleaned.lowercase().replace(Regex("\\s+"), " ")
    }

    private fun normalizeArtistKey(artist: String): String {
        val cleaned = artist.trim()
        if (cleaned.isBlank() || cleaned == "未知歌手") return "未知歌手"
        return cleaned.lowercase().replace(Regex("\\s+"), " ")
    }

    fun groupByAlbums(songs: List<Song>): List<Album> {
        val usedIds = HashSet<Long>()
        return songs
            .groupBy { normalizeAlbumKey(it.album, it.albumId) }
            .entries
            .map { (normKey, albumSongs) ->
                val representative = albumSongs.firstOrNull { it.album.isNotBlank() && it.album != "未知专辑" }
                    ?: albumSongs.first()
                val bestName = albumSongs
                    .map { it.album.trim() }
                    .filter { it.isNotBlank() && it != "未知专辑" }
                    .groupingBy { it }
                    .eachCount()
                    .maxByOrNull { it.value }
                    ?.key ?: representative.album
                var uniqueId = representative.albumId
                if (!usedIds.add(uniqueId)) {
                    uniqueId = normKey.hashCode().toLong()
                    while (!usedIds.add(uniqueId)) uniqueId++
                }
                Album(
                    id = uniqueId,
                    name = bestName,
                    artist = representative.artist,
                    albumArtUri = representative.albumArtUri,
                    songs = albumSongs.sortedBy { it.title.lowercase() },
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun groupByArtists(songs: List<Song>): List<Artist> = songs
        .groupBy { normalizeArtistKey(it.artist) }
        .values
        .map { artistSongs ->
            val displayName = artistSongs
                .map { it.artist.trim() }
                .filter { it.isNotBlank() }
                .groupingBy { it }
                .eachCount()
                .maxByOrNull { it.value }
                ?.key ?: artistSongs.first().artist
            Artist(
                name = displayName,
                albumCount = artistSongs.map { normalizeAlbumKey(it.album, it.albumId) }.distinct().size,
                songs = artistSongs.sortedBy { it.title.lowercase() },
            )
        }
        .sortedBy { it.name.lowercase() }

    fun groupByFolders(songs: List<Song>): List<MusicFolder> = songs
        .groupBy { it.folderPath }
        .entries
        .map { (path, folderSongs) ->
            MusicFolder(
                name = folderSongs.first().folderName,
                path = path,
                songs = folderSongs.sortedBy { it.title.lowercase() },
            )
        }
        .sortedBy { it.name.lowercase() }

    private fun sanitizeTagText(raw: String): String {
        if (!raw.contains('\\')) return raw.trim()
        return raw
            .replace("\\(", "(")
            .replace("\\)", ")")
            .replace("\\[", "[")
            .replace("\\]", "]")
            .replace("\\'", "'")
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .trim()
    }

    private fun parseFolderInfo(rawPath: String, useRelPath: Boolean): Pair<String, String> {
        if (rawPath.isBlank()) return "本地音乐" to "/"
        return if (useRelPath) {
            val trimmed = rawPath.trimEnd('/')
            val name = trimmed.substringAfterLast('/', "本地音乐").ifBlank { "本地音乐" }
            name to trimmed.ifBlank { "/" }
        } else {
            val parent = File(rawPath).parentFile
            val name = parent?.name?.ifBlank { "本地音乐" } ?: "本地音乐"
            val path = parent?.absolutePath ?: "/"
            name to path
        }
    }

    suspend fun extractAudioTechSpec(song: Song): AudioTechSpec = withContext(Dispatchers.IO) {
        val ext = song.filePath.substringAfterLast('.', "").uppercase(Locale.US)
        val extractor = MediaExtractor()
        var sampleRate = 0
        var bitrateKbps = 0
        var mimeFormat = ext
        try {
            extractor.setDataSource(context, song.contentUri, null)
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                        sampleRate = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    }
                    if (fmt.containsKey(MediaFormat.KEY_BIT_RATE)) {
                        bitrateKbps = fmt.getInteger(MediaFormat.KEY_BIT_RATE) / 1000
                    }
                    if (mimeFormat.isBlank()) {
                        mimeFormat = when {
                            mime.contains("flac") -> "FLAC"
                            mime.contains("mpeg") -> "MP3"
                            mime.contains("mp4a") -> "AAC"
                            mime.contains("raw") -> "WAV"
                            mime.contains("opus") -> "OPUS"
                            mime.contains("vorbis") -> "OGG"
                            else -> "AUDIO"
                        }
                    }
                    break
                }
            }
        } catch (_: Exception) {
        } finally {
            runCatching { extractor.release() }
        }
        if (bitrateKbps <= 0 && song.filePath.isNotBlank() && song.durationMs > 1000L) {
            val bytes = runCatching { File(song.filePath).length() }.getOrDefault(0L)
            if (bytes > 0L) {
                bitrateKbps = ((bytes * 8L) / song.durationMs).toInt()
            }
        }
        val lossless = mimeFormat in setOf("FLAC", "WAV", "ALAC", "APE", "DSD")
        val hiRes = (lossless && sampleRate >= 48_000) || bitrateKbps >= 900
        AudioTechSpec(
            format = mimeFormat.ifBlank { "AUDIO" },
            sampleRateHz = sampleRate,
            bitrateKbps = bitrateKbps,
            isHiRes = hiRes,
        )
    }

    private fun normalizeGenre(raw: String?): String {
        val cleaned = raw
            ?.replace(Regex("""^\(\d+\)\s*"""), "")
            ?.trim()
            .orEmpty()
        if (cleaned.length <= 1) return ""
        val lower = cleaned.lowercase()
        if (lower == "<unknown>" || lower == "unknown" || lower == "other" || lower == "misc" || lower == "none" || lower.all { it.isDigit() }) {
            return ""
        }
        return when {
            lower.contains("singer") || lower.contains("songwriter") || lower.contains("folk") ||
                lower.contains("acoustic") || lower.contains("民谣") -> "民谣"
            lower.contains("electronic") || lower.contains("electronica") || lower.contains("edm") ||
                lower.contains("trip-hop") || lower.contains("trip hop") || lower.contains("downtempo") ||
                lower.contains("house") || lower.contains("techno") || lower.contains("trance") ||
                lower.contains("dubstep") || lower.contains("drum & bass") || lower.contains("chillwave") ||
                lower.contains("lo-fi") || lower.contains("lofi") || lower.contains("synth") ||
                lower.contains("电子") -> "电子"
            lower.contains("new age") || lower.contains("ambient") || lower.contains("easy listening") ||
                lower.contains("instrumental") || lower.contains("lounge") || lower.contains("chillout") ||
                lower.contains("piano") || lower.contains("world") || lower.contains("meditation") ||
                lower.contains("轻音乐") || lower.contains("纯音乐") || lower.contains("器乐") ||
                lower.contains("新世纪") -> "轻音乐"
            lower.contains("indie") || lower.contains("alternative") || lower.contains("shoegaze") ||
                lower.contains("dream pop") || lower.contains("post-rock") || lower.contains("britpop") ||
                lower.contains("独立") || lower.contains("另类") -> "独立"
            lower.contains("soundtrack") || lower.contains("ost") || lower.contains("score") ||
                lower.contains("film") || lower.contains("movie") || lower.contains("game") ||
                lower.contains("anime") || lower.contains("原声") || lower.contains("影视") ||
                lower.contains("动漫") || lower.contains("游戏") -> "原声"
            lower.contains("jazz") || lower.contains("swing") || lower.contains("bossa") ||
                lower.contains("fusion") || lower.contains("爵士") -> "爵士"
            lower.contains("metal") || lower.contains("金属") -> "金属"
            lower.contains("rock") || lower.contains("punk") || lower.contains("grunge") ||
                lower.contains("摇滚") -> "摇滚"
            lower.contains("classical") || lower.contains("orchestra") || lower.contains("symphony") ||
                lower.contains("opera") || lower.contains("baroque") || lower.contains("chamber") ||
                lower.contains("古典") || lower.contains("交响") -> "古典"
            lower.contains("hip-hop") || lower.contains("hip hop") || lower.contains("hiphop") ||
                lower.contains("rap") || lower.contains("trap") || lower.contains("说唱") ||
                lower.contains("嘻哈") -> "说唱"
            lower.contains("r&b") || lower.contains("rnb") || lower.contains("soul") ||
                lower.contains("funk") || lower.contains("节奏布鲁斯") || lower.contains("灵魂") -> "R&B"
            lower.contains("blues") || lower.contains("蓝调") || lower.contains("布鲁斯") -> "蓝调"
            lower.contains("country") || lower.contains("americana") || lower.contains("bluegrass") ||
                lower.contains("乡村") -> "乡村"
            lower.contains("pop") || lower.contains("top 40") || lower.contains("top40") ||
                lower.contains("dance") || lower.contains("vocal") || lower.contains("ballad") ||
                lower.contains("adult contemporary") || lower.contains("流行") || lower.contains("华语") ||
                lower.contains("国语") || lower.contains("粤语") -> "流行"
            else -> ""
        }
    }
}
