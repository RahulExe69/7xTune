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
import androidx.datastore.preferences.core.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ProcessLifecycleOwner
import com.metrolist.music.constants.FloatingLyricsEnabledKey
import com.metrolist.music.utils.dataStore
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
        const val ACTION_SET_ENABLED = "com.sevenx.tune.action.SET_FLOATING_LYRICS_ENABLED"
        const val EXTRA_ENABLED = "com.sevenx.tune.extra.FLOATING_LYRICS_ENABLED"

        private const val MAX_PLAYING_REFRESH_INTERVAL_MS = 750L
        private const val IDLE_TICK_INTERVAL_MS = 1_000L
        private const val LOCKED_WINDOW_ALPHA = 0.70f
        private const val UNLOCKED_PANEL_FILL_ALPHA = 214
        private const val UNSYNCED_LINE_INTERVAL_MS = 4_000L
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var lockedControlView: View? = null
    private var musicService: MusicService? = null
    private var isMusicServiceBound = false
    private var trackingJob: Job? = null
    private var lyricsJob: Job? = null
    private var currentMetadata: MediaMetadata? = null
    private var timedLyrics: List<LyricsEntry> = emptyList()
    private var unsyncedLyrics: List<String> = emptyList()
    private var isLoadingLyrics = false
    private var isLocked = false
    private var isEnabled = false
    private var isAppForeground = true
    private var isOverlayAttached = false
    private var displayedLines: Triple<String, String, String>? = null
    private var lastPlaybackState: Boolean? = null

    private lateinit var headerView: LinearLayout
    private lateinit var controlsView: LinearLayout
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
                if (overlayView == null) return
                renderLyrics()
                val isPlaying = runCatching { musicService?.player?.isPlaying == true }.getOrDefault(false)
                handler.postDelayed(this, nextTickDelay(isPlaying))
            }
        }

    private val appLifecycleObserver =
        LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isAppForeground = true
                    updateOverlayVisibility()
                }
                Lifecycle.Event.ON_STOP -> {
                    isAppForeground = false
                    updateOverlayVisibility()
                }
                else -> Unit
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

        val appLifecycle = ProcessLifecycleOwner.get().lifecycle
        isAppForeground = appLifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        appLifecycle.addObserver(appLifecycleObserver)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        scope.launch {
            val requestedEnabled =
                when (intent?.action) {
                    ACTION_SET_ENABLED -> intent?.getBooleanExtra(EXTRA_ENABLED, false) ?: false
                    ACTION_TOGGLE -> !isEnabled
                    else -> runCatching {
                        dataStore.data.first()[FloatingLyricsEnabledKey] ?: false
                    }.getOrDefault(false)
                }

            if (!requestedEnabled) {
                isEnabled = false
                persistEnabled(false)
                stopSelf(startId)
                return@launch
            }

            if (!Settings.canDrawOverlays(this@FloatingLyricsService)) {
                isEnabled = false
                persistEnabled(false)
                if (intent != null) {
                    Toast.makeText(
                        this@FloatingLyricsService,
                        R.string.floating_lyrics_permission_required,
                        Toast.LENGTH_LONG,
                    ).show()
                }
                stopSelf(startId)
                return@launch
            }

            isEnabled = true
            persistEnabled(true)

            if (overlayView == null) {
                try {
                    createOverlay()
                } catch (error: Exception) {
                    android.util.Log.e("FloatingLyrics", "Unable to create floating lyrics overlay", error)
                    isEnabled = false
                    persistEnabled(false)
                    Toast.makeText(
                        this@FloatingLyricsService,
                        R.string.floating_lyrics_start_failed,
                        Toast.LENGTH_LONG,
                    ).show()
                    stopSelf(startId)
                    return@launch
                }
            }

            if (!isMusicServiceBound) {
                isMusicServiceBound =
                    bindService(
                        Intent(this@FloatingLyricsService, MusicService::class.java),
                        musicConnection,
                        BIND_AUTO_CREATE,
                    )
            }
            updateOverlayVisibility()
        }
        return START_STICKY
    }

    private suspend fun persistEnabled(enabled: Boolean) {
        runCatching {
            dataStore.edit { preferences ->
                preferences[FloatingLyricsEnabledKey] = enabled
            }
        }.onFailure { error ->
            android.util.Log.w("FloatingLyrics", "Unable to persist floating lyrics mode", error)
        }
    }

    private fun disableAndStop() {
        isEnabled = false
        updateOverlayVisibility()
        scope.launch {
            persistEnabled(false)
            stopSelf()
        }
    }

    /**
     * The overlay only attaches when mode is enabled and the app has left the foreground.
     * Removing the actual windows (rather than making them transparent) ensures they cannot
     * intercept touches while the user is using 7xTune.
     */
    private fun updateOverlayVisibility() {
        // The user can revoke overlay access from Android Settings while this service is alive.
        // Clear the persisted mode as well as the window so the Pulse toggle never lies about its state.
        if (isEnabled && !Settings.canDrawOverlays(this)) {
            isEnabled = false
            scope.launch { persistEnabled(false) }
        }

        val view = overlayView ?: return
        val shouldAttach =
            isEnabled &&
                !isAppForeground &&
                Settings.canDrawOverlays(this)

        if (shouldAttach && !isOverlayAttached) {
            val params = windowParams ?: return
            try {
                windowManager.addView(view, params)
                isOverlayAttached = true
                if (isLocked) showLockedControl()
                handler.removeCallbacks(ticker)
                handler.post(ticker)
            } catch (error: Exception) {
                android.util.Log.w("FloatingLyrics", "Unable to show floating lyrics overlay", error)
            }
        } else if (!shouldAttach && isOverlayAttached) {
            handler.removeCallbacks(ticker)
            removeLockedControl()
            runCatching { windowManager.removeView(view) }
            isOverlayAttached = false
        }
    }

    private fun createOverlay() {
        val card =
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(12), dp(16), dp(22))
                clipChildren = false
                clipToPadding = false
                background =
                    roundedBackground(
                        fill = Color.argb(UNLOCKED_PANEL_FILL_ALPHA, 21, 23, 31),
                        radius = dp(22).toFloat(),
                        stroke = Color.argb(46, 255, 255, 255),
                    )
                elevation = dp(12).toFloat()
            }

        headerView =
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
        headerView.addView(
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
        headerView.addView(lockButton, buttonLayoutParams())

        headerView.addView(
            iconButton(
                icon = R.drawable.close,
                description = getString(R.string.floating_lyrics_close),
            ) { disableAndStop() },
            buttonLayoutParams(),
        )
        card.addView(headerView, matchWidthWrapHeight())

        previousLineView =
            textView("", sizeSp = 12f, color = Color.argb(165, 255, 255, 255), maxLines = 1)
        currentLineView =
            textView("", sizeSp = 17f, color = Color.rgb(255, 215, 96), bold = true, maxLines = 4).apply {
                // Keep the panel geometry fixed; shrink long lines to fit the four-line lyric viewport.
                setAutoSizeTextTypeUniformWithConfiguration(
                    7,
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
        card.addView(currentLineView, fixedLineLayoutParams(height = dp(64), top = dp(4)))
        card.addView(nextLineView, fixedLineLayoutParams(height = dp(18), top = dp(4)))

        controlsView =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                clipChildren = false
                clipToPadding = false
                minimumHeight = dp(70)
                setPadding(0, 0, 0, dp(6))
            }
        controlsView.addView(
            iconButton(R.drawable.skip_previous, getString(R.string.floating_lyrics_previous)) {
                runCatching { musicService?.player?.seekToPreviousMediaItem() }
            },
            buttonLayoutParams(top = dp(6)),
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
        controlsView.addView(playPauseButton, buttonLayoutParams(top = dp(6), large = true))
        controlsView.addView(
            iconButton(R.drawable.skip_next, getString(R.string.floating_lyrics_next)) {
                runCatching { musicService?.player?.seekToNextMediaItem() }
            },
            buttonLayoutParams(top = dp(6)),
        )
        card.addView(controlsView, matchWidthWrapHeight())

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

        overlayView = card
        windowParams = params
        renderLyrics()
        updateOverlayVisibility()
    }

    /**
     * Locking is intentionally window-level: FLAG_NOT_TOUCHABLE lets every tap reach the app below.
     * Android 12+ also requires a sufficiently translucent application overlay for pass-through input.
     * A small separate unlock target remains available while the app is backgrounded; the Pulse
     * mode toggle can always disable the overlay entirely.
     */
    private fun setLocked(locked: Boolean) {
        if (isLocked == locked) return

        val params = windowParams ?: return
        val card = overlayView as? LinearLayout
        isLocked = locked

        if (locked) {
            // Keep the window's size and layout unchanged; only its appearance and touch handling change.
            // INVISIBLE preserves the header/control space so locking cannot move the lyric lines.
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            params.alpha = LOCKED_WINDOW_ALPHA
            headerView.visibility = View.INVISIBLE
            controlsView.visibility = View.INVISIBLE
            card?.background = GradientDrawable().apply { setColor(Color.TRANSPARENT) }
            card?.elevation = 0f
        } else {
            removeLockedControl()
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            params.alpha = 1f
            headerView.visibility = View.VISIBLE
            controlsView.visibility = View.VISIBLE
            card?.background =
                roundedBackground(
                    fill = Color.argb(UNLOCKED_PANEL_FILL_ALPHA, 21, 23, 31),
                    radius = dp(22).toFloat(),
                    stroke = Color.argb(46, 255, 255, 255),
                )
            card?.elevation = dp(12).toFloat()
        }

        lockButton.setImageResource(if (locked) R.drawable.lock else R.drawable.lock_open)
        lockButton.contentDescription =
            getString(if (locked) R.string.floating_lyrics_unlock else R.string.floating_lyrics_lock)

        if (isOverlayAttached) {
            card?.let { view -> runCatching { windowManager.updateViewLayout(view, params) } }
            if (locked) showLockedControl()
        } else {
            removeLockedControl()
        }
    }

    /**
     * A separate small overlay is necessary because FLAG_NOT_TOUCHABLE applies to the entire lyrics
     * window. It sits exactly where the lock button sits when unlocked, so lock/unlock never jumps.
     */
    private fun showLockedControl() {
        if (!isOverlayAttached || lockedControlView != null) return
        val mainParams = windowParams ?: return

        val unlockButton =
            iconButton(
                icon = R.drawable.lock,
                description = getString(R.string.floating_lyrics_unlock),
            ) { setLocked(false) }.apply {
                background = roundedBackground(Color.argb(64, 15, 17, 24), dp(20).toFloat())
                elevation = dp(4).toFloat()
            }
        val screenWidth = resources.displayMetrics.widthPixels
        val screenHeight = resources.displayMetrics.heightPixels
        val card = overlayView
        val controlParams =
            WindowManager.LayoutParams(
                dp(40),
                dp(40),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                // Place unlock exactly over the lock button's original spot.
                x = (mainParams.x + headerView.left + lockButton.left)
                    .coerceIn(0, max(0, screenWidth - dp(40)))
                y = (mainParams.y + headerView.top + lockButton.top)
                    .coerceIn(0, max(0, screenHeight - dp(40)))
                alpha = 1f
            }

        runCatching {
            windowManager.addView(unlockButton, controlParams)
            lockedControlView = unlockButton
        }.onFailure { error ->
            android.util.Log.w("FloatingLyrics", "Unable to show unlock control", error)
        }
    }

    private fun removeLockedControl() {
        lockedControlView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        lockedControlView = null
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

    /**
     * Refresh at lyric boundaries when possible, with a short polling ceiling so seeks and playback
     * state changes are still reflected quickly. This avoids needlessly rendering four times a second.
     */
    private fun nextTickDelay(isPlaying: Boolean): Long {
        if (!isPlaying) return IDLE_TICK_INTERVAL_MS

        val position = runCatching { musicService?.player?.currentPosition ?: 0L }.getOrDefault(0L)
        val nextTimestamp =
            when {
                timedLyrics.isNotEmpty() ->
                    timedLyrics.getOrNull(findTimedLyricIndex(position) + 1)?.time
                unsyncedLyrics.isNotEmpty() ->
                    ((position / UNSYNCED_LINE_INTERVAL_MS) + 1L) * UNSYNCED_LINE_INTERVAL_MS
                else -> null
            }
        val untilNextLine = nextTimestamp?.minus(position)?.takeIf { it > 0L }
        return (untilNextLine ?: MAX_PLAYING_REFRESH_INTERVAL_MS)
            .coerceIn(40L, MAX_PLAYING_REFRESH_INTERVAL_MS)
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
        LinearLayout.LayoutParams(if (large) dp(60) else dp(40), if (large) dp(60) else dp(40)).apply {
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
        ProcessLifecycleOwner.get().lifecycle.removeObserver(appLifecycleObserver)
        handler.removeCallbacks(ticker)
        trackingJob?.cancel()
        lyricsJob?.cancel()
        removeLockedControl()
        if (isOverlayAttached) {
            overlayView?.let { view -> runCatching { windowManager.removeView(view) } }
        }
        isOverlayAttached = false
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
