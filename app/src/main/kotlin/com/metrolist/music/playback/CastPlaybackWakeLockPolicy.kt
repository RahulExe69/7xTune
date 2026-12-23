package com.metrolist.music.playback

/**
 * Cast needs the local CPU/network stack while remote playback is active.
 * A paused or disconnected Cast session must not keep device wake locks held.
 */
internal fun shouldHoldCastPlaybackWakeLocks(
    isCasting: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
): Boolean = isCasting && (isPlaying || isBuffering)
