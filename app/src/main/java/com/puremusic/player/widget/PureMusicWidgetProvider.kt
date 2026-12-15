package com.puremusic.player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.puremusic.player.MainActivity
import com.puremusic.player.R
import com.puremusic.player.service.PlaybackService
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

open class PureMusicWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgetsForLayout(
            context = context,
            manager = appWidgetManager,
            appWidgetIds = appWidgetIds,
            layoutRes = R.layout.widget_pure_music,
            highRes = false,
            title = cachedTitle,
            artist = cachedArtist,
            isPlaying = cachedIsPlaying,
            artUri = cachedArtUri,
            isLossless = cachedIsLossless,
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TOGGLE, ACTION_NEXT, ACTION_PREV -> {
                val serviceIntent = Intent(context, PlaybackService::class.java).apply {
                    action = intent.action
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    runCatching { context.startForegroundService(serviceIntent) }
                } else {
                    runCatching { context.startService(serviceIntent) }
                }
            }
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.puremusic.player.WIDGET_TOGGLE"
        const val ACTION_NEXT = "com.puremusic.player.WIDGET_NEXT"
        const val ACTION_PREV = "com.puremusic.player.WIDGET_PREV"

        @Volatile internal var cachedTitle: String? = null
        @Volatile internal var cachedArtist: String? = null
        @Volatile internal var cachedIsPlaying: Boolean = false
        @Volatile internal var cachedArtUri: Uri? = null
        @Volatile private var cachedPrevArtUri: Uri? = null
        @Volatile private var cachedNextArtUri: Uri? = null
        @Volatile internal var cachedIsLossless: Boolean = false
        @Volatile private var lastFingerprint: String = ""

        private val renderExecutor = Executors.newSingleThreadScheduledExecutor()
        private var pendingTask: ScheduledFuture<*>? = null

        fun pushState(
            context: Context,
            title: String?,
            artist: String?,
            isPlaying: Boolean,
            artUri: Uri? = null,
            isLossless: Boolean = false,
            prevArtUri: Uri? = null,
            nextArtUri: Uri? = null,
        ) {
            if (!title.isNullOrBlank()) cachedTitle = title
            if (!artist.isNullOrBlank()) cachedArtist = artist
            cachedIsPlaying = isPlaying
            if (artUri != null) cachedArtUri = artUri
            if (prevArtUri != null) cachedPrevArtUri = prevArtUri
            if (nextArtUri != null) cachedNextArtUri = nextArtUri
            cachedIsLossless = isLossless

            val fp = "${cachedTitle}|${cachedArtist}|${cachedIsPlaying}|${cachedArtUri}|${cachedPrevArtUri}|${cachedNextArtUri}|${cachedIsLossless}"
            if (fp == lastFingerprint) return
            lastFingerprint = fp

            val appCtx = context.applicationContext
            synchronized(this) {
                pendingTask?.cancel(false)
                pendingTask = renderExecutor.schedule({
                    dispatchWidgetRefresh(appCtx)
                }, 45L, TimeUnit.MILLISECONDS)
            }
        }

        private fun dispatchWidgetRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val shelfIds = manager.getAppWidgetIds(ComponentName(context, PureMusicWidgetProvider::class.java))
            if (shelfIds.isNotEmpty()) {
                updateWidgetsForLayout(
                    context = context,
                    manager = manager,
                    appWidgetIds = shelfIds,
                    layoutRes = R.layout.widget_pure_music,
                    highRes = false,
                    title = cachedTitle,
                    artist = cachedArtist,
                    isPlaying = cachedIsPlaying,
                    artUri = cachedArtUri,
                    isLossless = cachedIsLossless,
                )
            }

            val turntableIds = manager.getAppWidgetIds(ComponentName(context, PureMusicWidgetLargeProvider::class.java))
            if (turntableIds.isNotEmpty()) {
                updateWidgetsForLayout(
                    context = context,
                    manager = manager,
                    appWidgetIds = turntableIds,
                    layoutRes = R.layout.widget_pure_music_4x2,
                    highRes = true,
                    title = cachedTitle,
                    artist = cachedArtist,
                    isPlaying = cachedIsPlaying,
                    artUri = cachedArtUri,
                    isLossless = cachedIsLossless,
                )
            }
        }

        internal fun updateWidgetsForLayout(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray,
            layoutRes: Int,
            highRes: Boolean,
            title: String? = null,
            artist: String? = null,
            isPlaying: Boolean = false,
            artUri: Uri? = null,
            isLossless: Boolean = false,
        ) {
            if (appWidgetIds.isEmpty()) return
            val openAppIntent = PendingIntent.getActivity(
                context,
                10,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val artworkBitmap = if (highRes) {
                renderTurntableDeckBitmap(context, artUri, isPlaying)
            } else {
                renderWalnutVinylShelfBitmap(context, artUri)
            }

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, layoutRes)
                val safeTitle = title?.takeIf { it.isNotBlank() } ?: "简约音乐"
                val safeArtist = artist?.takeIf { it.isNotBlank() } ?: "PureMusic"
                if (highRes) {
                    views.setTextViewText(R.id.widget_title, safeTitle)
                    views.setTextViewText(R.id.widget_artist, safeArtist)
                    views.setViewVisibility(R.id.widget_badge, if (isLossless) View.VISIBLE else View.GONE)
                } else {
                    views.setTextViewText(R.id.widget_title, "$safeTitle · $safeArtist")
                    views.setViewVisibility(R.id.widget_badge, View.GONE)
                }
                views.setImageViewBitmap(R.id.widget_art, artworkBitmap)
                views.setImageViewResource(
                    R.id.widget_play_pause,
                    if (isPlaying) R.drawable.ic_widget_pause else R.drawable.ic_widget_play,
                )
                views.setOnClickPendingIntent(R.id.widget_root, openAppIntent)
                views.setOnClickPendingIntent(R.id.widget_play_pause, actionPendingIntent(context, ACTION_TOGGLE, 11))
                views.setOnClickPendingIntent(R.id.widget_next, actionPendingIntent(context, ACTION_NEXT, 12))
                views.setOnClickPendingIntent(R.id.widget_prev, actionPendingIntent(context, ACTION_PREV, 13))
                manager.updateAppWidget(widgetId, views)
            }
        }

        /**
         * Style 1: Floating Warm-Ceramic Vinyl Shelf Desk Ornament.
         * Smoothly rounded backing rail with zero harsh side clipping and true 1:1 album sleeves.
         */
        private fun renderWalnutVinylShelfBitmap(context: Context, uri: Uri?): Bitmap {
            val w = 720
            val h = 290
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // 1. Soft ceramic-linen shelf rail aligned flush to bottom edge
            val railTop = h * 0.56f
            val railRect = RectF(24f, railTop, w - 24f, h - 2f)
            paint.shader = LinearGradient(
                0f, railTop, 0f, h.toFloat(),
                intArrayOf(Color.parseColor("#EFECE5"), Color.parseColor("#E3DDD2"), Color.parseColor("#D8D1C4")),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawRoundRect(railRect, 18f, 18f, paint)
            paint.shader = null

            // 2. Flanking recessed neighbor sleeves using REAL previous & next album covers
            val sideInt = 208
            val sideTop = (h - sideInt - 6).toFloat()
            val leftX = 48f
            val rightX = w - 48f - sideInt
            val leftSleeve = RectF(leftX, sideTop, leftX + sideInt, sideTop + sideInt)
            val rightSleeve = RectF(rightX, sideTop, rightX + sideInt, sideTop + sideInt)

            val prevRaw = (cachedPrevArtUri ?: uri)?.let { loadRawBitmap(context, it, sideInt) }
            val nextRaw = (cachedNextArtUri ?: uri)?.let { loadRawBitmap(context, it, sideInt) }
            val prevBmp = roundedCoverBitmap(prevRaw, sideInt, 14f)
            val nextBmp = roundedCoverBitmap(nextRaw, sideInt, 14f)
            canvas.drawBitmap(prevBmp, leftX, sideTop, null)
            canvas.drawBitmap(nextBmp, rightX, sideTop, null)
            prevBmp.recycle()
            nextBmp.recycle()

            paint.color = Color.argb(82, 26, 25, 24)
            canvas.drawRoundRect(leftSleeve, 14f, 14f, paint)
            paint.color = Color.argb(95, 26, 25, 24)
            canvas.drawRoundRect(rightSleeve, 14f, 14f, paint)

            val rimP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.6f
                color = Color.argb(72, 255, 250, 240)
            }
            canvas.drawRoundRect(leftSleeve, 14f, 14f, rimP)
            canvas.drawRoundRect(rightSleeve, 14f, 14f, rimP)

            // 3. Peeking glossy 180g matte-black vinyl disc behind hero sleeve
            val heroSize = 266
            val heroLeft = (w - heroSize) / 2f - 24f
            val heroTop = (h - heroSize - 4).toFloat()
            val discR = heroSize * 0.44f
            val discCx = heroLeft + heroSize * 0.94f
            val discCy = heroTop + heroSize * 0.50f
            drawGroovedVinylDisc(canvas, discCx, discCy, discR, centerCover = null)

            // 4. Soft feathered cast shadow from hero sleeve onto vinyl & back rail
            paint.color = Color.argb(72, 20, 18, 16)
            canvas.drawRoundRect(RectF(heroLeft + 8f, heroTop + 6f, heroLeft + heroSize + 8f, heroTop + heroSize + 4f), 16f, 16f, paint)

            // 5. Crisp hero album sleeve standing cleanly in center
            val rawCover = uri?.let { loadRawBitmap(context, it, heroSize) }
            val coverBmp = roundedCoverBitmap(rawCover, heroSize, 16f)
            canvas.drawBitmap(coverBmp, heroLeft, heroTop, null)
            coverBmp.recycle()

            rimP.color = Color.argb(90, 255, 252, 246)
            canvas.drawRoundRect(RectF(heroLeft, heroTop, heroLeft + heroSize, heroTop + heroSize), 16f, 16f, rimP)

            return out
        }

        /**
         * Style 2: Seamless Turntable Vinyl Disc directly on the warm-ceramic card (zero boxy grey plate!)
         * with dynamic tonearm engagement (rests on vinyl when playing, parks outward when paused).
         */
        private fun renderTurntableDeckBitmap(context: Context, uri: Uri?, isPlaying: Boolean): Bitmap {
            val size = 360
            val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)

            // 1. Subtle soft-feathered platter shadow directly on transparent background (no harsh square cut!)
            val cx = size * 0.47f
            val cy = size * 0.51f
            val wellR = size * 0.425f
            paint.shader = RadialGradient(
                cx + 4f, cy + 8f, wellR * 1.07f,
                intArrayOf(Color.argb(78, 22, 20, 18), Color.argb(26, 22, 20, 18), Color.TRANSPARENT),
                floatArrayOf(0.84f, 0.94f, 1.0f),
                Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx + 4f, cy + 8f, wellR * 1.07f, paint)
            paint.shader = null

            // Subtle machined aluminum platter rim
            paint.color = Color.parseColor("#DDD7CC")
            canvas.drawCircle(cx, cy, wellR, paint)

            // 2. 180g matte-black grooved vinyl disc with current album cover on center label
            val rawCover = uri?.let { loadRawBitmap(context, it, 160) }
            drawGroovedVinylDisc(canvas, cx, cy, wellR * 0.965f, centerCover = rawCover)
            rawCover?.recycle()

            // 3. Precision miniature tonearm (engaged on groove when playing, parked neatly outside when paused)
            val pivotX = size * 0.865f
            val pivotY = size * 0.175f
            val headX = if (isPlaying) size * 0.695f else size * 0.875f
            val headY = if (isPlaying) size * 0.685f else size * 0.725f
            val ctrlX = if (isPlaying) size * 0.835f else size * 0.915f
            val ctrlY = size * 0.46f

            val armShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = 8.5f
                color = Color.argb(65, 0, 0, 0)
            }
            val armPath = Path().apply {
                moveTo(pivotX, pivotY)
                quadTo(ctrlX, ctrlY, headX, headY)
            }
            canvas.save()
            canvas.translate(3f, 5f)
            canvas.drawPath(armPath, armShadow)
            canvas.restore()

            val armPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeWidth = 7f
                shader = LinearGradient(
                    pivotX, pivotY, headX, headY,
                    intArrayOf(Color.parseColor("#E5E2DC"), Color.parseColor("#9A9893"), Color.parseColor("#D4D1CB")),
                    null, Shader.TileMode.CLAMP,
                )
            }
            canvas.drawPath(armPath, armPaint)

            paint.color = Color.parseColor("#54524E")
            canvas.drawCircle(pivotX, pivotY, 19f, paint)
            paint.shader = RadialGradient(
                pivotX - 4f, pivotY - 4f, 17f,
                intArrayOf(Color.parseColor("#ECEAE6"), Color.parseColor("#9E9C97")),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(pivotX, pivotY, 14f, paint)
            paint.shader = null
            paint.color = Color.parseColor("#252422")
            canvas.drawCircle(pivotX, pivotY, 4.5f, paint)

            canvas.save()
            canvas.translate(headX, headY)
            canvas.rotate(if (isPlaying) 40f else 12f)
            paint.color = Color.parseColor("#2C2B29")
            canvas.drawRoundRect(RectF(-9.5f, -14f, 9.5f, 14f), 4f, 4f, paint)
            paint.color = Color.parseColor("#DAD8D3")
            canvas.drawRoundRect(RectF(-5.5f, -9.5f, 5.5f, 5.5f), 2f, 2f, paint)
            canvas.restore()

            return out
        }

        private fun drawGroovedVinylDisc(
            canvas: Canvas,
            cx: Float,
            cy: Float,
            radius: Float,
            centerCover: Bitmap?,
        ) {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            paint.color = Color.parseColor("#0D0D0F")
            canvas.drawCircle(cx, cy, radius, paint)

            val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val sweep = SweepGradient(
                cx, cy,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(84, 240, 236, 228),
                    Color.TRANSPARENT,
                    Color.argb(74, 240, 236, 228),
                    Color.TRANSPARENT,
                ),
                floatArrayOf(0.0f, 0.14f, 0.30f, 0.64f, 0.85f),
            )
            sweepPaint.shader = sweep
            canvas.drawCircle(cx, cy, radius * 0.96f, sweepPaint)

            val groovePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.2f
            }
            for (rFrac in listOf(0.42f, 0.50f, 0.58f, 0.66f, 0.74f, 0.82f, 0.90f, 0.95f)) {
                groovePaint.color = Color.argb(if (rFrac > 0.85f) 46 else 30, 245, 242, 236)
                canvas.drawCircle(cx, cy, radius * rFrac, groovePaint)
            }

            val labelR = radius * 0.36f
            if (centerCover != null) {
                val lblSize = (labelR * 2).toInt().coerceAtLeast(16)
                val scaled = Bitmap.createScaledBitmap(centerCover, lblSize, lblSize, true)
                val masked = Bitmap.createBitmap(lblSize, lblSize, Bitmap.Config.ARGB_8888)
                val mc = Canvas(masked)
                val mp = Paint(Paint.ANTI_ALIAS_FLAG)
                mc.drawCircle(lblSize / 2f, lblSize / 2f, lblSize / 2f, mp)
                mp.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                mc.drawBitmap(scaled, 0f, 0f, mp)
                canvas.drawBitmap(masked, cx - lblSize / 2f, cy - lblSize / 2f, null)
                if (scaled != centerCover) scaled.recycle()
                masked.recycle()
            } else {
                paint.color = Color.parseColor("#8A3A2E")
                canvas.drawCircle(cx, cy, labelR, paint)
            }

            paint.color = Color.parseColor("#E5E2DC")
            canvas.drawCircle(cx, cy, radius * 0.06f, paint)
            paint.color = Color.parseColor("#18181A")
            canvas.drawCircle(cx, cy, radius * 0.025f, paint)
        }

        private fun roundedCoverBitmap(raw: Bitmap?, sizePx: Int, radiusPx: Float): Bitmap {
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
            if (raw == null) {
                paint.shader = LinearGradient(
                    0f, 0f, sizePx.toFloat(), sizePx.toFloat(),
                    intArrayOf(Color.parseColor("#4B4742"), Color.parseColor("#2A2825")),
                    null, Shader.TileMode.CLAMP,
                )
                canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
                return out
            }
            val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
            canvas.drawRoundRect(rect, radiusPx, radiusPx, paint)
            paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            canvas.drawBitmap(scaled, 0f, 0f, paint)
            if (scaled != raw) scaled.recycle()
            return out
        }

        private fun loadRawBitmap(context: Context, uri: Uri, targetPx: Int): Bitmap? {
            return runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val embedded = retriever.embeddedPicture
                    if (embedded != null && embedded.isNotEmpty()) {
                        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(embedded, 0, embedded.size, opts)
                        val maxSide = maxOf(opts.outWidth, opts.outHeight)
                        var sample = 1
                        while (maxSide / sample > targetPx * 2) sample *= 2
                        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                        return BitmapFactory.decodeByteArray(embedded, 0, embedded.size, decodeOpts)
                    }
                } finally {
                    runCatching { retriever.release() }
                }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.getOrNull()
        }

        private fun actionPendingIntent(context: Context, action: String, reqCode: Int): PendingIntent {
            val intent = Intent(context, PureMusicWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                reqCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
