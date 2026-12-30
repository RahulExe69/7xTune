package com.metrolist.music.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CastPlaybackWakeLockPolicyTest {
    @Test
    fun holdsLocksWhileCastIsPlaying() {
        assertTrue(
            shouldHoldCastPlaybackWakeLocks(
                isCasting = true,
                isPlaying = true,
                isBuffering = false,
            ),
        )
    }

    @Test
    fun holdsLocksWhileCastIsBuffering() {
        assertTrue(
            shouldHoldCastPlaybackWakeLocks(
                isCasting = true,
                isPlaying = false,
                isBuffering = true,
            ),
        )
    }

    @Test
    fun releasesLocksWhenCastIsPaused() {
        assertFalse(
            shouldHoldCastPlaybackWakeLocks(
                isCasting = true,
                isPlaying = false,
                isBuffering = false,
            ),
        )
    }

    @Test
    fun releasesLocksWhenCastIsDisconnected() {
        assertFalse(
            shouldHoldCastPlaybackWakeLocks(
                isCasting = false,
                isPlaying = true,
                isBuffering = true,
            ),
        )
    }
}
