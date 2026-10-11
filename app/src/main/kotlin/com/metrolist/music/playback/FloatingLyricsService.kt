/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.playback

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.metrolist.music.R
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.lyrics.LyricsEntry
import com.metrolist.music.lyrics.LyricsUtils
import com.metrolist.music.models.MediaMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.min

/**
 * Resso-inspired floating lyrics overlay, opened explicitly from Pulse.
 * Uses 7xTune's own player and lyric providers; no notification-listener access is needed.
 */
class FloatingLyricsService : Service() {
    companion object {
        const val ACTION_TOGGLE = "com.sevenx.tune.action.TOGGLE_FLOATING_LYRICS"
        private const val TICK_INTERVAL_MS = 250L
        private const val IDLE_TICK_INTERVAL_MS = 1_000L
        private const val LOCKED_WINDOW_ALPHA = 0.75f
        private const val UNSYNCED_LINE_INTERVAL_MS = 4_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var musicService: MusicService? = null
    private var isMusicServiceBound = false
    private var trackingJob: Job? = null
    private var lyricsJob: Job? = null
    private var currentMetadata: MediaMetadata? = null
    private var timedLyrics: List<LyricsEntry> = emptyList()
    private var unsyncedLyrics: List<String> = emptyList()
    private var isLoadingLyrics = false
    private var isLocked = false
    private var displayedLines: Triple<String, String, String>? = null
    private var lastPlaybackState: Boolean? = null

    private lateinit var titleView: TextView
    private lateinit var artistView: TextView
    private lateinit var previousLineView: TextView
    private lateinit var currentLineView: TextView
    private lateinit var nextLineView: TextView
    private lateinit var playPauseButton: ImageButton
    private lateinit var lockButton: ImageButton

    private val ticker =
        object : Runnable {
            override fun run() {
                renderLyrics()
                if (overlayView != null) {
                    val isPlaying = runCatching { musicService?.player?.isPlaying == true }.getOrDefault(false)
                    handler.postDelayed(this, if (isPlaying) TICK_INTERVAL_MS else IDLE_TICK_INTERVAL_MS)
                }
            }
        }

    private val musicConnection =
        object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
                val serviceBinder = binder as? MusicService.MusicBinder ?: return
                musicService = serviceBinder.service
                trackingJob?.cancel()
                trackingJob =
                    scope.launch {
                        serviceBinder.service.currentMediaMetadata.collectLatest { metadata ->
                            currentMetadata = metadata
                            titleView.text = metadata?.title ?: getString(R.string.floating_lyrics_no_track)
                            artistView.text = metadata?.artists?.joinToString(", ") { it.name }.orEmpty()
                            lyricsJob?.cancelAndJoin()
                            timedLyrics = emptyList()
                            unsyncedLyrics = emptyList()
                            isLoadingLyrics = metadata != null
                            renderLyrics()
                            if (metadata != null) {
                                lyricsJob = launch { loadLyrics(serviceBinder.service, metadata) }
                            }
                        }
                    }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                trackingJob?.cancel()
                trackingJob = null
                musicService = null
            }
        }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_TOGGLE && overlayView != null) {
            // A locked overlay is deliberately untouchable, so Pulse is the safe way to unlock it.
            // Once unlocked, pressing the Pulse action again closes the overlay as before.
            if (isLocked) {
                setLocked(false)
            } else {
                stopSelf()
            }
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(this, R.string.floating_lyrics_permission_required, Toast.LENGTH_LONG).show()
            stopSelf()
            return START_NOT_STICKY
        }

        if (overlayView == null) {
            try {
                createOverlay()
            } catch (error: Exception) {
                android.util.Log.e("FloatingLyrics", "Unable to create floating lyrics overlay", error)
                Toast.makeText(this, R.string.floating_lyrics_start_failed, Toast.LENGTH_LONG).show()
                stopSelf()
                return START_NOT_STICKY
            }
        }

        if (!isMusicServiceBound) {
            isMusicServiceBound =
                bindService(
                    Intent(this, MusicService::class.java),
                    musicConnection,
                    BIND_AUTO_CREATE,
                )
        }
        handler.removeCallbacks(ticker)
        handler.post(ticker)
        return START_NOT_STICKY
    }

    private fun createOverlay() {
        val card =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(18))
                clipChildren = false
                clipToPadding = false
                background =
                    roundedBackground(
                        fill = Color.argb(238, 21, 23, 31),
                        radius = dp(22).toFloat(),
                        stroke = Color.argb(46, 255, 255, 255),
                    )
                elevation = dp(12).toFloat()
            }

        val header =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
        val titleBlock =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
            }
        titleView =
            textView(
                getString(R.string.floating_lyrics_no_track),
                sizeSp = 14f,
                color = Color.WHITE,
                bold = true,
                maxLines = 1,
            )
        artistView =
            textView(
                "",
                sizeSp = 11f,
                color = Color.LTGRAY,
                maxLines = 1,
            )
        titleBlock.addView(titleView, matchWidthWrapHeight())
        titleBlock.addView(artistView, matchWidthWrapHeight())
        titleBlock.setOnTouchListener { _, event -> handleDrag(event) }
        header.addView(
            titleBlock,
            LinearLayout.LayoutParams(0, dp(42), 1f),
        )

        lockButton =
            iconButton(
                icon = R.drawable.lock_open,
                description = getString(R.string.floating_lyrics_lock),
            ) {
                setLocked(!isLocked)
            }
        header.addView(lockButton, buttonLayoutParams())

        header.addView(
            iconButton(
                icon = R.drawable.close,
                description = getString(R.string.floating_lyrics_close),
            ) { stopSelf() },
            buttonLayoutParams(),
        )
        card.addView(header, matchWidthWrapHeight())

        previousLineView =
            textView("", sizeSp = 12f, color = Color.argb(165, 255, 255, 255), maxLines = 1)
        currentLineView =
            textView("", sizeSp = 17f, color = Color.rgb(255, 215, 96), bold = true, maxLines = 3).apply {
                // Keep the panel geometry fixed; shrink long lines to fit the same three-line viewport.
                setAutoSizeTextTypeUniformWithConfiguration(
                    9,
                    17,
                    1,
                    TypedValue.COMPLEX_UNIT_SP,
                )
            }
        nextLineView =
            textView("", sizeSp = 12f, color = Color.argb(165, 255, 255, 255), maxLines = 1)
        previousLineView.gravity = Gravity.CENTER
        currentLineView.gravity = Gravity.CENTER
        nextLineView.gravity = Gravity.CENTER
        card.addView(previousLineView, fixedLineLayoutParams(height = dp(18), top = dp(12)))
        card.addView(currentLineView, fixedLineLayoutParams(height = dp(56), top = dp(4)))
        card.addView(nextLineView, fixedLineLayoutParams(height = dp(18), top = dp(4)))

        val controls =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                clipChildren = false
                clipToPadding = false
                setPadding(0, 0, 0, dp(2))
            }
        controls.addView(
            iconButton(R.drawable.skip_previous, getString(R.string.floating_lyrics_previous)) {
                runCatching { musicService?.player?.seekToPreviousMediaItem() }
            },
            buttonLayoutParams(top = dp(8)),
        )
        playPauseButton =
            iconButton(R.drawable.play, getString(R.string.play)) {
                val player = runCatching { musicService?.player }.getOrNull() ?: return@iconButton
                if (player.isPlaying || player.playWhenReady) player.pause() else player.play()
                updatePlaybackButton()
            }.apply {
                background =
                    GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.argb(36, 255, 255, 255))
                    }
            }
        controls.addView(playPauseButton, buttonLayoutParams(top = dp(8), large = true))
        controls.addView(
            iconButton(R.drawable.skip_next, getString(R.string.floating_lyrics_next)) {
                runCatching { musicService?.player?.seekToNextMediaItem() }
            },
            buttonLayoutParams(top = dp(8)),
        )
        card.addView(controls, matchWidthWrapHeight())

        val screenWidth = resources.displayMetrics.widthPixels
        val overlayWidth = min(dp(328), max(dp(240), screenWidth - dp(24)))
        val params =
            WindowManager.LayoutParams(
                overlayWidth,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = dp(12)
                y = dp(104)
                alpha = 1f
            }

        windowManager.addView(card, params)
        overlayView = card
        windowParams = params
        renderLyrics()
    }

    /**
     * Locking is intentionally window-level: FLAG_NOT_TOUCHABLE lets every tap reach the app below.
     * Android 12+ also requires a sufficiently translucent application overlay for pass-through input.
     * Because the whole window becomes untouchable, unlock is handled by the Pulse action.
     */
    private fun setLocked(locked: Boolean) {
        if (isLocked == locked) return
        isLocked = locked

        val params = windowParams ?: return
        val card = overlayView as? LinearLayout
        if (locked) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.alpha = LOCKED_WINDOW_ALPHA
            card?.background =
                GradientDrawable().apply {
                    cornerRadius = dp(22).toFloat()
                    setColor(Color.TRANSPARENT)
                }
            card?.elevation = 0f
        } else {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            params.alpha = 1f
            card?.background =
                roundedBackground(
                    fill = Color.argb(238, 21, 23, 31),
                    radius = dp(22).toFloat(),
                    stroke = Color.argb(46, 255, 255, 255),
                )
            card?.elevation = dp(12).toFloat()
        }

        lockButton.setImageResource(if (locked) R.drawable.lock else R.drawable.lock_open)
        lockButton.contentDescription =
            getString(if (locked) R.string.floating_lyrics_unlock else R.string.floating_lyrics_lock)
        card?.let { view -> runCatching { windowManager.updateViewLayout(view, params) } }
    }

    private suspend fun loadLyrics(service: MusicService, metadata: MediaMetadata) {
        val result =
            withContext(Dispatchers.IO) {
                val stored =
                    runCatching { service.database.lyrics(metadata.id).first()?.lyrics }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() && it != LyricsEntity.LYRICS_NOT_FOUND }
                val rawLyrics =
                    stored ?: runCatching { service.lyricsHelper.getLyrics(metadata).lyrics }
                        .getOrDefault(LyricsEntity.LYRICS_NOT_FOUND)
                val parsed =
                    withContext(Dispatchers.Default) {
                        if (rawLyrics == LyricsEntity.LYRICS_NOT_FOUND) {
                            emptyList()
                        } else {
                            LyricsUtils.parseLyrics(rawLyrics).filter { it.text.isNotBlank() }
                        }
                    }
                val plain =
                    if (parsed.isEmpty() && rawLyrics != LyricsEntity.LYRICS_NOT_FOUND) {
                        rawLyrics.lines()
                            .map { it.trim() }
                            .filter { it.isNotBlank() && !it.matches(Regex("^\\[[^]]*]$")) }
                    } else {
                        emptyList()
                    }
                parsed to plain
            }

        if (currentMetadata?.id != metadata.id) return
        timedLyrics = result.first
        unsyncedLyrics = result.second
        isLoadingLyrics = false
        renderLyrics()
    }

    private fun renderLyrics() {
        val metadata = currentMetadata
        val position = runCatching { musicService?.player?.currentPosition ?: 0L }.getOrDefault(0L)
        updatePlaybackButton()

        when {
            metadata == null -> setLyricsLines("", getString(R.string.floating_lyrics_no_track), "")
            isLoadingLyrics -> setLyricsLines("", getString(R.string.floating_lyrics_loading), "")
            timedLyrics.isNotEmpty() -> {
                val index = findTimedLyricIndex(position).coerceAtLeast(0)
                setLyricsLines(
                    timedLyrics.getOrNull(index - 1)?.text.orEmpty(),
                    timedLyrics[index].text,
                    timedLyrics.getOrNull(index + 1)?.text.orEmpty(),
                )
            }
            unsyncedLyrics.isNotEmpty() -> {
                val index = ((position / UNSYNCED_LINE_INTERVAL_MS).toInt() % unsyncedLyrics.size)
                setLyricsLines(
                    unsyncedLyrics.getOrNull(index - 1).orEmpty(),
                    unsyncedLyrics[index],
                    unsyncedLyrics.getOrNull(index + 1).orEmpty(),
                )
            }
            else -> setLyricsLines("", getString(R.string.floating_lyrics_not_found), "")
        }
    }

    /** Binary search avoids scanning every lyric line four times per second on long tracks. */
    private fun findTimedLyricIndex(position: Long): Int {
        var low = 0
        var high = timedLyrics.lastIndex
        var result = 0

        while (low <= high) {
            val middle = (low + high) ushr 1
            if (timedLyrics[middle].time <= position) {
                result = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return result
    }

    private fun setLyricsLines(previous: String, current: String, next: String) {
        if (!::previousLineView.isInitialized) return
        val nextLines = Triple(previous, current, next)
        if (displayedLines == nextLines) return
        displayedLines = nextLines
        previousLineView.text = previous
        currentLineView.text = current
        nextLineView.text = next
    }

    private fun updatePlaybackButton() {
        if (!::playPauseButton.isInitialized) return
        val isPlaying = runCatching { musicService?.player?.playWhenReady == true }.getOrDefault(false)
        if (lastPlaybackState == isPlaying) return
        lastPlaybackState = isPlaying
        playPauseButton.setImageResource(if (isPlaying) R.drawable.pause else R.drawable.play)
        playPauseButton.contentDescription =
            getString(if (isPlaying) R.string.pause else R.string.play)
    }

    private fun handleDrag(event: MotionEvent): Boolean {
        if (isLocked) return false
        val params = windowParams ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                dragStartRawX = event.rawX
                dragStartRawY = event.rawY
                dragStartWindowX = params.x
                dragStartWindowY = params.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val view = overlayView ?: return true
                val screenWidth = resources.displayMetrics.widthPixels
                val screenHeight = resources.displayMetrics.heightPixels
                params.x =
                    (dragStartWindowX + (event.rawX - dragStartRawX).toInt())
                        .coerceIn(0, max(0, screenWidth - view.width))
                params.y =
                    (dragStartWindowY + (event.rawY - dragStartRawY).toInt())
                        .coerceIn(0, max(0, screenHeight - view.height))
                runCatching { windowManager.updateViewLayout(view, params) }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> return true
        }
        return false
    }

    private var dragStartRawX = 0f
    private var dragStartRawY = 0f
    private var dragStartWindowX = 0
    private var dragStartWindowY = 0

    private fun textView(
        value: String,
        sizeSp: Float,
        color: Int,
        bold: Boolean = false,
        maxLines: Int,
    ) = TextView(this).apply {
        text = value
        setTextColor(color)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
        this.maxLines = maxLines
        ellipsize = android.text.TextUtils.TruncateAt.END
        if (bold) setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER_VERTICAL
        includeFontPadding = false
    }

    private fun iconButton(
        icon: Int,
        description: String,
        onClick: () -> Unit,
    ) = ImageButton(this).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(Color.WHITE)
        contentDescription = description
        scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        setPadding(dp(9), dp(9), dp(9), dp(9))
        background = roundedBackground(Color.argb(28, 255, 255, 255), dp(24).toFloat())
        setOnClickListener { onClick() }
    }

    private fun buttonLayoutParams(top: Int = 0, large: Boolean = false) =
        LinearLayout.LayoutParams(if (large) dp(52) else dp(40), if (large) dp(52) else dp(40)).apply {
            marginStart = dp(4)
            if (top > 0) topMargin = top
        }

    private fun matchWidthWrapHeight() =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

    private fun marginLayoutParams(top: Int) =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            topMargin = top
        }

    private fun fixedLineLayoutParams(height: Int, top: Int) =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, height).apply {
            topMargin = top
        }

    private fun roundedBackground(
        fill: Int,
        radius: Float,
        stroke: Int? = null,
    ) = GradientDrawable().apply {
        setColor(fill)
        cornerRadius = radius
        stroke?.let { setStroke(dp(1), it) }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        trackingJob?.cancel()
        lyricsJob?.cancel()
        if (overlayView != null) {
            overlayView?.let { view -> runCatching { windowManager.removeView(view) } }
        }
        overlayView = null
        if (isMusicServiceBound) {
            runCatching { unbindService(musicConnection) }
            isMusicServiceBound = false
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
