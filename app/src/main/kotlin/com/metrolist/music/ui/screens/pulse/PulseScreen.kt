package com.metrolist.music.ui.screens.pulse

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sqrt
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.media3.common.PlaybackParameters
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.metrolist.music.LocalPlayerConnection
import com.metrolist.music.constants.FloatingLyricsEnabledKey
import com.metrolist.music.constants.SmartBackgroundAudioGainMbKey
import com.metrolist.music.constants.PulseShakeSensitivity
import com.metrolist.music.constants.PulseShakeSensitivityKey
import com.metrolist.music.R
import com.metrolist.music.extensions.metadata
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.playback.queues.ListQueue
import com.metrolist.music.playback.FloatingLyricsService
import com.metrolist.music.viewmodels.PulseTrack
import com.metrolist.music.viewmodels.PulseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.utils.rememberEnumPreference

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PulseScreen() {
    val viewModel: PulseViewModel = hiltViewModel()
    val context = LocalContext.current
    val (floatingLyricsEnabled, onFloatingLyricsEnabledChange) =
        rememberPreference(FloatingLyricsEnabledKey, defaultValue = false)
    val (pulseBoostGainMb, onPulseBoostGainMbChange) = rememberPreference(
        SmartBackgroundAudioGainMbKey,
        defaultValue = 600,
    )
    val pulseBoostEnabled = pulseBoostGainMb >= 1000
    val onTogglePulseBoost: () -> Unit = {
        onPulseBoostGainMbChange(if (pulseBoostEnabled) 600 else 1000)
    }
    val (pulseShakeSensitivity, _) = rememberEnumPreference(
        PulseShakeSensitivityKey,
        defaultValue = PulseShakeSensitivity.NORMAL,
    )

    val setFloatingLyricsEnabled: (Boolean) -> Unit = { enabled ->
        onFloatingLyricsEnabledChange(enabled)
        context.startService(
            Intent(context, FloatingLyricsService::class.java)
                .setAction(FloatingLyricsService.ACTION_SET_ENABLED)
                .putExtra(FloatingLyricsService.EXTRA_ENABLED, enabled),
        )
    }

    val overlayPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (Settings.canDrawOverlays(context)) {
                setFloatingLyricsEnabled(true)
            } else {
                Toast.makeText(context, R.string.floating_lyrics_permission_required, Toast.LENGTH_LONG).show()
            }
        }

    val onFloatingLyrics: () -> Unit = {
        if (floatingLyricsEnabled) {
            setFloatingLyricsEnabled(false)
        } else if (Settings.canDrawOverlays(context)) {
            setFloatingLyricsEnabled(true)
        } else {
            overlayPermissionLauncher.launch(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${context.packageName}"),
                ),
            )
        }
    }
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val playerConnection = LocalPlayerConnection.current
    val latestPlayerConnection = rememberUpdatedState(playerConnection)
    var shakeToSkipEnabled by rememberSaveable { mutableStateOf(false) }
    var originalPlaybackParameters by remember { mutableStateOf<PlaybackParameters?>(null) }

    DisposableEffect(playerConnection) {
        onDispose {
            originalPlaybackParameters?.let { parameters ->
                runCatching { playerConnection?.player?.setPlaybackParameters(parameters) }
            }
        }
    }
    val currentSongState = playerConnection?.currentSong?.collectAsStateWithLifecycle()
    val currentSong = currentSongState?.value
    val effectivelyPlayingState = playerConnection?.isEffectivelyPlaying?.collectAsStateWithLifecycle()
    val isEffectivelyPlaying = effectivelyPlayingState?.value == true
    val queueWindowsState =
        playerConnection?.queueWindows?.collectAsStateWithLifecycle(initialValue = emptyList())
    val queueWindows = queueWindowsState?.value.orEmpty()
    val currentWindowIndexState =
        playerConnection?.currentWindowIndex?.collectAsStateWithLifecycle(initialValue = -1)
    val currentWindowIndex = currentWindowIndexState?.value ?: -1
    val currentPlaybackId =
        queueWindows.getOrNull(currentWindowIndex)?.mediaItem?.mediaId ?: currentSong?.id

    // Register sensors only while this Pulse screen is active and the user has enabled the feature.
    DisposableEffect(shakeToSkipEnabled, pulseShakeSensitivity, context) {
        if (!shakeToSkipEnabled) {
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            val sensor =
                sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
                    ?: sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            if (sensor == null) {
                Toast.makeText(context, R.string.pulse_shake_sensor_unavailable, Toast.LENGTH_SHORT).show()
                onDispose { }
            } else {
                var gravityX = 0f
                var gravityY = 0f
                var gravityInitialized = false
                var lastTriggerAt = 0L
                var isArmed = true

                val listener =
                    object : SensorEventListener {
                        override fun onSensorChanged(event: SensorEvent) {
                            val rawX = event.values[0]
                            val rawY = event.values[1]
                            val x: Float
                            val y: Float

                            if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                                if (!gravityInitialized) {
                                    gravityX = rawX
                                    gravityY = rawY
                                    gravityInitialized = true
                                }
                                gravityX = 0.8f * gravityX + 0.2f * rawX
                                gravityY = 0.8f * gravityY + 0.2f * rawY
                                x = rawX - gravityX
                                y = rawY - gravityY
                            } else {
                                x = rawX
                                y = rawY
                            }

                            val accelerationMagnitude = sqrt(x * x + y * y)
                            // Re-arm only after the phone settles, so one shake cannot skip several tracks.
                            if (accelerationMagnitude < 2.4f) {
                                isArmed = true
                                return
                            }

                            // Only interpret side-to-side shakes as track navigation; ignore mostly vertical motion.
                            if (!isArmed || accelerationMagnitude < pulseShakeSensitivity.triggerThreshold || abs(x) < abs(y)) return

                            val now = SystemClock.elapsedRealtime()
                            if (now - lastTriggerAt < 1_000L) return
                            lastTriggerAt = now
                            isArmed = false

                            val player = latestPlayerConnection.value?.player ?: return
                            // Side-to-side shake direction selects the action instead of always skipping forward.
                            runCatching {
                                if (x < 0f) player.seekToPreviousMediaItem()
                                else player.seekToNextMediaItem()
                            }
                        }

                        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                    }

                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
                onDispose { sensorManager.unregisterListener(listener) }
            }
        }
    }

    // Loading Pulse recommendations must never mutate active playback.
    // Radio seeding here caused the current track to change just by opening Pulse.
    LaunchedEffect(currentSong?.id) {
        viewModel.loadInitial(currentSong?.id)
    }

    when {
        isLoading && tracks.isEmpty() && queueWindows.isEmpty() -> PulseLoading()
        tracks.isEmpty() && queueWindows.isEmpty() -> PulseEmpty(onRetry = {
            viewModel.refresh(currentSong?.id)
            playerConnection?.startRadioSeamlessly()
        })
        else -> {
            val mixTracks =
                remember(queueWindows, currentPlaybackId) {
                    queueWindows
                        .mapNotNull { window ->
                            window.mediaItem.metadata?.let { metadata ->
                                PulseTrack(
                                    song = metadata.toYTItem(),
                                    reason =
                                        if (metadata.id == currentPlaybackId) {
                                            "Now playing"
                                        } else {
                                            "From your current mix"
                                        },
                                )
                            }
                        }
                        .distinctBy { it.song.id }
                }

            val displayTracks =
                if (mixTracks.isNotEmpty()) {
                    mixTracks
                } else {
                    tracks
                }

            if (displayTracks.isEmpty()) {
                PulseLoading()
            } else {
                val initialPage =
                    remember(displayTracks, currentPlaybackId) {
                        displayTracks.indexOfFirst { it.song.id == currentPlaybackId }.coerceAtLeast(0)
                    }
                val pagerState =
                    rememberPagerState(
                        initialPage = initialPage,
                        pageCount = { displayTracks.size },
                    )
                var hasSwiped by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(pagerState.currentPage) {
                    if (pagerState.currentPage > 0) {
                        hasSwiped = true
                    }
                }

                LaunchedEffect(pagerState, currentPlaybackId, displayTracks) {
                    val currentId = currentPlaybackId ?: return@LaunchedEffect
                    val targetPage = displayTracks.indexOfFirst { it.song.id == currentId }
                    if (targetPage >= 0 && targetPage != pagerState.currentPage) {
                        pagerState.animateScrollToPage(targetPage)
                    }
                }

                val latestTracks = rememberUpdatedState(displayTracks)
                val latestCurrentSong = rememberUpdatedState(currentSong)

                LaunchedEffect(pagerState, playerConnection, mixTracks) {
                    if (playerConnection == null) return@LaunchedEffect
                    // Ignore the initial page: it is only the screen's starting position,
                    // not a user request to start a recommended track.
                    var lastHandledPage = pagerState.currentPage
                    snapshotFlow { pagerState.isScrollInProgress to pagerState.currentPage }
                        .filter { !it.first }
                        .collect { (_, page) ->
                            if (page == lastHandledPage) return@collect
                            lastHandledPage = page

                            val currentTracks = latestTracks.value
                            val track = currentTracks.getOrNull(page) ?: return@collect
                            if (track.song.id != latestCurrentSong.value?.id) {
                                if (mixTracks.size >= 2) {
                                    playerConnection.playMediaItemById(track.song.id)
                                } else {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = track.song.title,
                                            items = listOf(track.song.toMediaMetadata().toMediaItem()),
                                        ),
                                    )
                                }
                            }

                            if (mixTracks.size < 2 && page >= currentTracks.size - 4) {
                                viewModel.loadMore(track.song.id)
                            }
                        }
                }

            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val pageOffset =
                    ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                        .coerceIn(-1f, 1f)
                val pageScale = 1f - (abs(pageOffset) * 0.045f)
                val pageAlpha = 1f - (abs(pageOffset) * 0.12f)

                PulsePage(
                    modifier =
                        Modifier.graphicsLayer {
                            scaleX = pageScale
                            scaleY = pageScale
                            alpha = pageAlpha
                        },
                    track = displayTracks[page],
                    isCurrentPage = page == pagerState.currentPage,
                    isPlaying = isEffectivelyPlaying && currentPlaybackId == displayTracks[page].song.id,
                    isLiked = currentSong?.id == displayTracks[page].song.id && currentSong?.song?.liked == true,
                    onLike = {
                        playerConnection?.toggleLike()
                    },
                    onAddToQueue = {
                        val item = displayTracks[page].song.toMediaMetadata().toMediaItem()
                        playerConnection?.addToQueue(item)
                    },
                    onTogglePlayPause = {
                        playerConnection?.togglePlayPause()
                    },
                    onHoldPlaybackSpeed = { holding ->
                        val player = playerConnection?.player ?: return@PulsePage
                        if (holding) {
                            if (originalPlaybackParameters == null) {
                                originalPlaybackParameters = player.playbackParameters
                                player.setPlaybackParameters(
                                    PlaybackParameters(2f, player.playbackParameters.pitch),
                                )
                            }
                        } else {
                            originalPlaybackParameters?.let(player::setPlaybackParameters)
                            originalPlaybackParameters = null
                        }
                    },
                    onFloatingLyrics = onFloatingLyrics,
                    floatingLyricsEnabled = floatingLyricsEnabled,
                    pulseBoostEnabled = pulseBoostEnabled,
                    onTogglePulseBoost = onTogglePulseBoost,
                    shakeToSkipEnabled = shakeToSkipEnabled,
                    onToggleShakeToSkip = {
                        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
                        val hasMotionSensor =
                            sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION) != null ||
                                sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null

                        if (shakeToSkipEnabled || hasMotionSensor) {
                            val enabled = !shakeToSkipEnabled
                            shakeToSkipEnabled = enabled
                            Toast.makeText(
                                context,
                                if (enabled) R.string.pulse_shake_to_skip_enabled else R.string.pulse_shake_to_skip_disabled,
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            Toast.makeText(context, R.string.pulse_shake_sensor_unavailable, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }

                if (!hasSwiped) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Text(
                            text = "↑  Swipe",
                            modifier =
                                Modifier.padding(
                                    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp,
                                ),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                }

                if (isLoadingMore) {
                    CircularProgressIndicator(
                        modifier =
                            Modifier
                                .padding(WindowInsets.statusBars.asPaddingValues())
                                .size(18.dp),
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PulsePage(
    track: PulseTrack,
    modifier: Modifier = Modifier,
    isCurrentPage: Boolean,
    isPlaying: Boolean,
    isLiked: Boolean,
    onLike: () -> Unit,
    onAddToQueue: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onHoldPlaybackSpeed: (Boolean) -> Unit,
    onFloatingLyrics: () -> Unit,
    floatingLyricsEnabled: Boolean,
    pulseBoostEnabled: Boolean,
    onTogglePulseBoost: () -> Unit,
    shakeToSkipEnabled: Boolean,
    onToggleShakeToSkip: () -> Unit,
) {
    val latestTogglePlayPause = rememberUpdatedState(onTogglePlayPause)
    val latestHoldPlaybackSpeed = rememberUpdatedState(onHoldPlaybackSpeed)
    var isSpeedBoostActive by remember(track.song.id) { mutableStateOf(false) }
    val playbackPlayer = LocalPlayerConnection.current?.player

    val playbackPosition by produceState(
        initialValue = 0L,
        key1 = playbackPlayer,
        key2 = isCurrentPage,
    ) {
        if (playbackPlayer == null) {
            value = 0L
        } else {
            while (isCurrentPage) {
                value = playbackPlayer.currentPosition.coerceAtLeast(0L)
                delay(250L)
            }
        }
    }
    val playbackDuration = playbackPlayer?.duration?.takeIf { it > 0L } ?: 0L
    var seekProgress by remember(track.song.id) { mutableStateOf<Float?>(null) }
    val progressFraction =
        if (playbackDuration > 0L) {
            (seekProgress ?: (playbackPosition.toFloat() / playbackDuration.toFloat())).coerceIn(0f, 1f)
        } else {
            0f
        }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(Color.Black)
                .pointerInput(track.song.id, isCurrentPage) {
                    var speedHoldStarted = false
                    detectTapGestures(
                        onTap = {
                            if (isCurrentPage) latestTogglePlayPause.value()
                        },
                        onLongPress = {
                            if (isCurrentPage) {
                                speedHoldStarted = true
                                isSpeedBoostActive = true
                                latestHoldPlaybackSpeed.value(true)
                            }
                        },
                        onPress = {
                            try {
                                tryAwaitRelease()
                            } finally {
                                if (speedHoldStarted) {
                                    latestHoldPlaybackSpeed.value(false)
                                    isSpeedBoostActive = false
                                    speedHoldStarted = false
                                }
                            }
                        },
                    )
                },
    ) {
        val highQualityThumbnail =
            remember(track.song.thumbnail) {
                track.song.toMediaMetadata().thumbnailUrl?.takeIf { it.isNotBlank() }
                    ?: track.song.thumbnail
            }

        AsyncImage(
            model = highQualityThumbnail,
            contentDescription = track.song.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.45f to Color.Transparent,
                            0.72f to Color.Black.copy(alpha = 0.15f),
                            1f to Color.Black.copy(alpha = 0.92f),
                        ),
                    ),
        )

        if (isCurrentPage) {
            IconButton(
                onClick = onTogglePlayPause,
                modifier =
                    Modifier
                        .align(Alignment.Center)
                        .size(72.dp),
            ) {
                if (!isPlaying) {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.28f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.play),
                            contentDescription = stringResource(R.string.play),
                            tint = Color.White,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(R.string.pulse).uppercase(),
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(WindowInsets.statusBars.asPaddingValues())
                    .padding(start = 18.dp, top = 10.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White.copy(alpha = 0.88f),
        )

        if (isSpeedBoostActive) {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(WindowInsets.statusBars.asPaddingValues())
                        .padding(end = 18.dp, top = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xD51A1030))
                        .border(1.dp, Color(0xFFB56BFF), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
            ) {
                Text(
                    text = "2× SPEED",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE3C5FF),
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(
                        start = 18.dp,
                        end = 82.dp,
                        top = 20.dp,
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 82.dp,
                    ),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = track.reason.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.78f),
            )
            Text(
                text = track.song.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
            )
            Text(
                text = track.song.artists.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1,
            )

            PulseProgressBar(
                progress = progressFraction,
                enabled = playbackDuration > 0L && isCurrentPage,
                onProgressChange = { seekProgress = it },
                onSeekFinished = { finalProgress ->
                    if (playbackDuration > 0L) {
                        val target = (finalProgress * playbackDuration).toLong()
                        playbackPlayer?.seekTo(target.coerceIn(0L, playbackDuration))
                    }
                    seekProgress = null
                },
                modifier = Modifier.padding(top = 6.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatPulseTime((progressFraction * playbackDuration).toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Text(
                    text = formatPulseTime(playbackDuration),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
            PulseWaveform(
                isPlaying = isPlaying,
                modifier = Modifier.padding(top = 4.dp, bottom = 1.dp),
            )
            Text(
                text = stringResource(R.string.pulse_swipe_hint),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
            )
        }

        Column(
            modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = 12.dp,
                        bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 88.dp,
                    ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PulseAction(
                icon = if (isLiked) R.drawable.favorite else R.drawable.favorite_border,
                contentDescription = stringResource(if (isLiked) R.string.action_remove_like else R.string.action_like),
                onClick = onLike,
            )
            PulseAction(
                icon = R.drawable.add,
                contentDescription = stringResource(R.string.add_to_queue),
                onClick = onAddToQueue,
            )
            PulseAction(
                icon = R.drawable.lyrics,
                contentDescription =
                    stringResource(
                        if (floatingLyricsEnabled) R.string.floating_lyrics_mode_enabled
                        else R.string.floating_lyrics_mode_disabled,
                    ),
                onClick = onFloatingLyrics,
                selected = floatingLyricsEnabled,
            )
            PulseAction(
                icon = R.drawable.volume_up,
                contentDescription = stringResource(R.string.pulse_sound_boost),
                onClick = onTogglePulseBoost,
                selected = pulseBoostEnabled,
            )
            PulseAction(
                icon = R.drawable.phone_shake,
                contentDescription =
                    stringResource(
                        if (shakeToSkipEnabled) R.string.pulse_shake_to_skip_enabled
                        else R.string.pulse_shake_to_skip,
                    ),
                onClick = onToggleShakeToSkip,
                selected = shakeToSkipEnabled,
            )
        }
    }
}

@Composable
private fun PulseProgressBar(
    progress: Float,
    enabled: Boolean,
    onProgressChange: (Float) -> Unit,
    onSeekFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackHeight = 4.dp
    val activeColor = Color(0xFFB15CFF)
    val thumbColor = Color(0xFFE3C2FF)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(26.dp)
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(enabled) {
                            detectTapGestures { offset ->
                                val targetProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                onProgressChange(targetProgress)
                                onSeekFinished(targetProgress)
                            }
                        }
                        .pointerInput(enabled) {
                            var latestProgress = progress
                            detectDragGestures(
                                onDragStart = { offset ->
                                    latestProgress = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    onProgressChange(latestProgress)
                                },
                                onDrag = { change, _ ->
                                    latestProgress = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    onProgressChange(latestProgress)
                                    change.consume()
                                },
                                onDragEnd = { onSeekFinished(latestProgress) },
                                onDragCancel = { onSeekFinished(latestProgress) },
                            )
                        }
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxWidth().height(18.dp)) {
            val centerY = size.height / 2f
            val radius = trackHeight.toPx() / 2f
            val fillWidth = size.width * progress.coerceIn(0f, 1f)

            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(0f, centerY - radius),
                size = Size(size.width, radius * 2f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
            if (fillWidth > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF8C3DFF), activeColor, Color(0xFFD59AFF)),
                        endX = fillWidth.coerceAtLeast(1f),
                    ),
                    topLeft = Offset(0f, centerY - radius),
                    size = Size(fillWidth, radius * 2f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
                )
            }
            drawCircle(
                color = activeColor.copy(alpha = 0.18f),
                radius = 9.dp.toPx(),
                center = Offset(fillWidth.coerceIn(0f, size.width), centerY),
            )
            drawCircle(
                color = thumbColor,
                radius = 4.dp.toPx(),
                center = Offset(fillWidth.coerceIn(0f, size.width), centerY),
            )
        }
    }
}

@Composable
private fun PulseWaveform(
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val amplitudes =
        if (isPlaying) {
            val transition = rememberInfiniteTransition(label = "pulseWaveform")
            listOf(0.35f, 0.62f, 0.48f, 0.78f, 0.42f).mapIndexed { index, target ->
                val animation by transition.animateFloat(
                    initialValue = 0.32f,
                    targetValue = target,
                    animationSpec =
                        infiniteRepeatable(
                            animation = tween(
                                durationMillis = 520 + index * 65,
                                delayMillis = index * 70,
                            ),
                            repeatMode = RepeatMode.Reverse,
                        ),
                    label = "pulseBar$index",
                )
                animation
            }
        } else {
            List(5) { 0.24f }
        }

    Row(
        modifier = modifier.height(18.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        amplitudes.forEachIndexed { index, amplitude ->
            val heightScale = if (isPlaying) amplitude else 0.24f
            Box(
                modifier =
                    Modifier
                        .width(3.dp)
                        .height((6f + 12f * heightScale).dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Color.White.copy(
                                alpha = if (isPlaying) 0.86f else 0.36f,
                            ),
                        ),
            )
        }
    }
}

@Composable
private fun PulseAction(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
    selected: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        modifier =
            Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                    else Color.Black.copy(alpha = 0.34f),
                ),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = Color.White,
        )
    }
}

private fun formatPulseTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds / 1_000L).coerceAtLeast(0L)
    return "%d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
}

@Composable
private fun PulseLoading() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun PulseEmpty(onRetry: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.pulse_filled),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.pulse_empty_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.pulse_empty_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(R.string.retry))
            }
        }
    }
}
