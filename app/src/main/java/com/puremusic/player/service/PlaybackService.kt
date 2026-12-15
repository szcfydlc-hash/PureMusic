package com.puremusic.player.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.BitmapLoader
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.puremusic.player.MainActivity
import com.puremusic.player.data.repository.MusicRepository
import com.puremusic.player.data.repository.PlaylistRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.media3.common.MediaMetadata
import com.puremusic.player.ui.components.AudioArtFetcher
import com.puremusic.player.widget.PureMusicWidgetProvider
import java.io.IOException
import java.net.URL
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null
    private var artworkExecutor: ExecutorService? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var isRestoringFromWidget = false

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        AudioEqualizerManager.init(this)

        val audioAttributes = AudioAttributes.Builder()
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .setUsage(C.USAGE_MEDIA)
            .build()

        // Gapless-ready continuous pre-buffering LoadControl (50s buffer, seamless track boundary)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000,
                50_000,
                1_000,
                2_000,
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val renderersFactory = object : DefaultRenderersFactory(this) {
            @Suppress("DEPRECATION")
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                return DefaultAudioSink.Builder(context)
                    .setEnableFloatOutput(true)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessors(arrayOf(SpectrumAudioProcessor()))
                    .build()
            }
        }
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(true)

        val mediaSourceFactory = DefaultMediaSourceFactory(this, createExtractorsFactory())
        val player = ExoPlayer.Builder(this, renderersFactory)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.pauseAtEndOfMediaItems = false

        if (player.audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
            AudioEqualizerManager.attachToSession(player.audioSessionId)
        }

        player.addListener(
            object : Player.Listener {
                override fun onAudioSessionIdChanged(audioSessionId: Int) {
                    if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                        AudioEqualizerManager.attachToSession(audioSessionId)
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (!isPlaying) AudioSpectrumBus.resetToIdle()
                    pushWidgetUpdate(player)
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    pushWidgetUpdate(player)
                }

                override fun onPlayerError(error: PlaybackException) {
                    val item = player.currentMediaItem
                    val uri = item?.localConfiguration?.uri
                    val cause = error.cause
                    Log.e(
                        TAG_PLAYBACK,
                        "Playback error: code=${error.errorCodeName}(${error.errorCode}), " +
                            "uri=$uri, cause=${cause?.javaClass?.name}: ${cause?.message}",
                        error,
                    )
                    if (cause != null) {
                        Log.e(TAG_PLAYBACK, "Playback error root cause stack:", cause)
                    }
                }
            },
        )

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val sessionActivityPendingIntent = PendingIntent.getActivity(
            this,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val executor = Executors.newFixedThreadPool(2)
        artworkExecutor = executor

        mediaSession = MediaSession.Builder(this, player)
            .setSessionActivity(sessionActivityPendingIntent)
            .setBitmapLoader(CacheBitmapLoader(AudioNotificationBitmapLoader(applicationContext, executor)))
            .build()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val player = mediaSession?.player
        val action = intent?.action
        when (action) {
            PureMusicWidgetProvider.ACTION_TOGGLE -> {
                if (player != null && player.mediaItemCount > 0) {
                    if (player.isPlaying) player.pause() else player.play()
                    pushWidgetUpdate(player)
                } else if (player != null) {
                    restoreAndTriggerFromWidget(player, action)
                }
            }
            PureMusicWidgetProvider.ACTION_NEXT -> {
                if (player != null && player.mediaItemCount > 0) {
                    player.seekToNextMediaItem()
                } else if (player != null) {
                    restoreAndTriggerFromWidget(player, action)
                }
            }
            PureMusicWidgetProvider.ACTION_PREV -> {
                if (player != null && player.mediaItemCount > 0) {
                    player.seekToPreviousMediaItem()
                } else if (player != null) {
                    restoreAndTriggerFromWidget(player, action)
                }
            }
        }
        return super.onStartCommand(intent, flags, startId)
    }

    private fun restoreAndTriggerFromWidget(player: Player, action: String) {
        if (isRestoringFromWidget) return
        isRestoringFromWidget = true
        serviceScope.launch {
            try {
                val (finalQueue, startIdx, startPosMs) = withContext(Dispatchers.IO) {
                    val musicRepo = MusicRepository(applicationContext)
                    val playlistRepo = PlaylistRepository(applicationContext)
                    val cueEnabled = runCatching { playlistRepo.cueSupportEnabledFlow.first() }.getOrDefault(true)
                    val songs = runCatching { musicRepo.loadLocalSongs(cueEnabled) }.getOrDefault(emptyList())
                    if (songs.isEmpty()) return@withContext Triple(emptyList(), 0, 0L)
                    val snap = runCatching { playlistRepo.loadPlaybackSnapshot() }.getOrNull()
                    if (snap != null) {
                        val lookup = songs.associateBy { it.id }
                        val restored = snap.queueIds.mapNotNull { lookup[it] }
                        val targetSong = snap.lastSongId?.let { lookup[it] } ?: restored.firstOrNull()
                        val queue = when {
                            restored.isNotEmpty() -> restored
                            targetSong != null -> listOf(targetSong)
                            else -> songs
                        }
                        var idx = if (targetSong != null) queue.indexOfFirst { it.id == targetSong.id }.coerceAtLeast(0) else 0
                        var pos = snap.lastPositionMs
                        if (action == PureMusicWidgetProvider.ACTION_NEXT && queue.size > 1) {
                            idx = (idx + 1) % queue.size
                            pos = 0L
                        } else if (action == PureMusicWidgetProvider.ACTION_PREV && queue.size > 1) {
                            idx = (idx - 1 + queue.size) % queue.size
                            pos = 0L
                        }
                        Triple(queue, idx, pos)
                    } else {
                        Triple(songs, 0, 0L)
                    }
                }
                if (finalQueue.isNotEmpty() && player.mediaItemCount == 0) {
                    val mediaItems = finalQueue.map { song ->
                        val b = MediaItem.Builder()
                            .setMediaId(song.id.toString())
                            .setUri(song.contentUri)
                            .setMediaMetadata(
                                MediaMetadata.Builder()
                                    .setTitle(song.title)
                                    .setArtist(song.artist)
                                    .setAlbumTitle(song.album)
                                    .setArtworkUri(song.albumArtUri)
                                    .build(),
                            )
                        if (song.clipEndMs > song.clipStartMs && song.clipEndMs > 0L) {
                            b.setClippingConfiguration(
                                MediaItem.ClippingConfiguration.Builder()
                                    .setStartPositionMs(song.clipStartMs.coerceAtLeast(0L))
                                    .setEndPositionMs(song.clipEndMs)
                                    .build(),
                            )
                        } else if (song.clipStartMs > 0L) {
                            b.setClippingConfiguration(
                                MediaItem.ClippingConfiguration.Builder()
                                    .setStartPositionMs(song.clipStartMs)
                                    .build(),
                            )
                        }
                        b.build()
                    }
                    player.setMediaItems(mediaItems, startIdx, startPosMs)
                    player.prepare()
                    player.play()
                    pushWidgetUpdate(player)
                }
            } finally {
                isRestoringFromWidget = false
            }
        }
    }

    private fun pushWidgetUpdate(player: Player) {
        val currentItem = player.currentMediaItem
        val metadata = currentItem?.mediaMetadata
        val count = player.mediaItemCount
        val idx = player.currentMediaItemIndex
        val prevArt = if (count > 1 && idx >= 0) {
            player.getMediaItemAt((idx - 1 + count) % count).mediaMetadata.artworkUri
        } else {
            null
        }
        val nextArt = if (count > 1 && idx >= 0) {
            player.getMediaItemAt((idx + 1) % count).mediaMetadata.artworkUri
        } else {
            null
        }
        val uriStr = currentItem?.localConfiguration?.uri?.toString()?.lowercase().orEmpty()
        val isLossless = listOf(".flac", ".ape", ".wav", ".alac", ".dsd", ".dsf", ".aiff")
            .any { uriStr.contains(it) }
        PureMusicWidgetProvider.pushState(
            context = this,
            title = metadata?.title?.toString(),
            artist = metadata?.artist?.toString(),
            isPlaying = player.isPlaying,
            artUri = metadata?.artworkUri,
            isLossless = isLossless,
            prevArtUri = prevArt,
            nextArtUri = nextArt,
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = mediaSession?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        AudioSpectrumBus.resetToIdle()
        AudioEqualizerManager.release()
        artworkExecutor?.shutdownNow()
        artworkExecutor = null
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }

    @OptIn(UnstableApi::class)
    private fun createExtractorsFactory(): ExtractorsFactory {
        val base = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)

        // Log native APE library availability (libapeJNI.so / MACLib) for diagnostics
        runCatching {
            val libCls = Class.forName("io.github.eugenedibtsev.media3.ape.ApeLibrary")
            val available = libCls.getMethod("isAvailable").invoke(null) as? Boolean ?: false
            val macVer = if (available) {
                libCls.getMethod("getMacLibVersion").invoke(null) as? String
            } else {
                null
            }
            if (available) {
                Log.i(TAG_PLAYBACK, "APE native decoder ready: libapeJNI.so loaded (MACLib=$macVer)")
            } else {
                Log.e(TAG_PLAYBACK, "APE native decoder unavailable: ApeLibrary.isAvailable() == false (check libapeJNI.so packaging)")
            }
        }.onFailure { err ->
            Log.w(TAG_PLAYBACK, "ApeLibrary class not found on classpath (media3-decoder-ape.aar missing?): ${err.javaClass.simpleName}: ${err.message}")
        }

        // Prefer ApeSupport.extractorsFactory(base) so ApeExtractor runs first while preserving base CBR seeking config
        val supportCandidates = listOf(
            "io.github.eugenedibtsev.media3.ape.ApeSupport",
            "io.github.eugenedibtsev.media3.decoder.ape.ApeSupport",
        )
        for (clsName in supportCandidates) {
            val factory = runCatching {
                val cls = Class.forName(clsName)
                runCatching {
                    cls.getMethod("extractorsFactory", ExtractorsFactory::class.java)
                        .invoke(null, base) as? ExtractorsFactory
                }.getOrNull() ?: (cls.getMethod("extractorsFactory").invoke(null) as? ExtractorsFactory)
            }.onFailure { err ->
                Log.w(TAG_PLAYBACK, "Failed to invoke $clsName.extractorsFactory: ${err.javaClass.simpleName}: ${err.message}")
            }.getOrNull()
            if (factory != null) {
                Log.i(TAG_PLAYBACK, "Registered APE ExtractorsFactory via $clsName (${factory.javaClass.name})")
                return factory
            }
        }

        Log.w(TAG_PLAYBACK, "Falling back to DefaultExtractorsFactory without ApeExtractor")
        return base
    }

    companion object {
        private const val TAG_PLAYBACK = "PureMusicPlayback"
    }
}

@UnstableApi
private class AudioNotificationBitmapLoader(
    private val context: Context,
    private val executor: ExecutorService,
) : BitmapLoader {

    override fun supportsMimeType(mimeType: String): Boolean {
        return mimeType.startsWith("image/")
    }

    override fun decodeBitmap(data: ByteArray): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        executor.execute {
            try {
                val bmp = BitmapFactory.decodeByteArray(data, 0, data.size)
                if (bmp != null) {
                    future.set(bmp)
                } else {
                    future.setException(IOException("Unable to decode artwork bytes"))
                }
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }

    override fun loadBitmap(uri: Uri): ListenableFuture<Bitmap> {
        val future = SettableFuture.create<Bitmap>()
        executor.execute {
            try {
                val uriStr = uri.toString()
                val bmp: Bitmap? = when {
                    uriStr.contains("/audio/media/") -> {
                        AudioArtFetcher.loadPerSongBitmap(context, uri, 512)
                    }
                    uri.scheme == "http" || uri.scheme == "https" -> {
                        URL(uriStr).openStream().use { BitmapFactory.decodeStream(it) }
                    }
                    else -> {
                        context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it)
                        }
                    }
                }
                if (bmp != null) {
                    future.set(bmp)
                } else {
                    future.setException(IOException("No artwork found for $uri"))
                }
            } catch (t: Throwable) {
                future.setException(t)
            }
        }
        return future
    }
}
