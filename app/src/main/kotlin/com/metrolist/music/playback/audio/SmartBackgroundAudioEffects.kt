/*
 * Experimental background-only loudness processing for 7xTune.
 *
 * The effects attach to the app's existing ExoPlayer audio session. The player,
 * PCM processor chain, equalizer and media/system volume controls are untouched.
 */
package com.metrolist.music.playback.audio

import android.media.audiofx.AudioEffect
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import androidx.annotation.RequiresApi
import timber.log.Timber

/**
 * Owns the platform effects used while 7xTune is playing in the background.
 *
 * LoudnessEnhancer is the gain stage (millibels); DynamicsProcessing supplies
 * a conservative limiter on API 28+. Either effect may be unavailable on a
 * particular device, so failures are contained and playback continues normally.
 */
internal class SmartBackgroundAudioEffects {
    private var attachedSessionId: Int = INVALID_SESSION_ID
    private var loudnessEnhancer: LoudnessEnhancer? = null
    // Keep the field typed as AudioEffect so pre-28 runtimes never need to resolve
    // the API-28 DynamicsProcessing class when loading this helper.
    private var dynamicsLimiter: AudioEffect? = null

    fun update(
        audioSessionId: Int,
        shouldBoost: Boolean,
        gainMb: Int,
    ) {
        if (audioSessionId <= 0) {
            release()
            return
        }

        if (attachedSessionId != audioSessionId) {
            release()
            attachedSessionId = audioSessionId
        }

        if (!shouldBoost) {
            disableEffects()
            return
        }

        val safeGainMb = gainMb.coerceIn(MIN_GAIN_MB, MAX_GAIN_MB)
        var loudnessReady = false
        try {
            val enhancer = loudnessEnhancer ?: LoudnessEnhancer(audioSessionId).also {
                loudnessEnhancer = it
            }
            check(enhancer.setTargetGain(safeGainMb) == AudioEffect.SUCCESS)
            check(enhancer.setEnabled(true) == AudioEffect.SUCCESS)
            loudnessReady = true
        } catch (error: Exception) {
            Timber.tag(TAG).w(error, "LoudnessEnhancer unavailable for audio session %d", audioSessionId)
            releaseLoudnessEnhancer()
        }

        var limiterReady = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            try {
                val limiter = dynamicsLimiter ?: createDynamicsLimiter(audioSessionId).also {
                    dynamicsLimiter = it
                }
                check(limiter.setEnabled(true) == AudioEffect.SUCCESS)
                limiterReady = true
            } catch (error: Exception) {
                Timber.tag(TAG).w(error, "DynamicsProcessing limiter unavailable for audio session %d", audioSessionId)
                releaseDynamicsLimiter()
            }
        }

        if (!loudnessReady && !limiterReady) {
            Timber.tag(TAG).w("Smart Background Audio could not attach effects; leaving playback unchanged")
        } else {
            Timber.tag(TAG).i(
                "Smart Background Audio active: session=%d gain=%dmB loudness=%s limiter=%s",
                audioSessionId,
                safeGainMb,
                loudnessReady,
                limiterReady,
            )
        }
    }

    fun release() {
        disableEffects()
        releaseLoudnessEnhancer()
        releaseDynamicsLimiter()
        attachedSessionId = INVALID_SESSION_ID
    }

    private fun disableEffects() {
        runCatching { loudnessEnhancer?.setEnabled(false) }
        runCatching { dynamicsLimiter?.setEnabled(false) }
    }

    private fun releaseLoudnessEnhancer() {
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
    }

    private fun releaseDynamicsLimiter() {
        runCatching { dynamicsLimiter?.release() }
        dynamicsLimiter = null
    }

    @RequiresApi(Build.VERSION_CODES.P)
    private fun createDynamicsLimiter(audioSessionId: Int): AudioEffect {
        val limiter =
            android.media.audiofx.DynamicsProcessing.Limiter(
                true,
                true,
                0,
                LIMITER_ATTACK_MS,
                LIMITER_RELEASE_MS,
                LIMITER_RATIO,
                LIMITER_THRESHOLD_DB,
                0f,
            )
        val config =
            android.media.audiofx.DynamicsProcessing.Config.Builder(
                android.media.audiofx.DynamicsProcessing.VARIANT_FAVOR_TIME_RESOLUTION,
                2,
                false,
                0,
                false,
                0,
                false,
                0,
                true,
            ).setLimiterAllChannelsTo(limiter)
                .build()

        return android.media.audiofx.DynamicsProcessing(0, audioSessionId, config)
    }

    companion object {
        const val DEFAULT_GAIN_MB = 400
        const val MIN_GAIN_MB = 200
        const val MAX_GAIN_MB = 800

        private const val INVALID_SESSION_ID = -1
        private const val TAG = "SmartBackgroundAudio"
        private const val LIMITER_ATTACK_MS = 5f
        private const val LIMITER_RELEASE_MS = 100f
        private const val LIMITER_RATIO = 20f
        private const val LIMITER_THRESHOLD_DB = -2f
    }
}
