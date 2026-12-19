package com.opendash.browser.audio

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import kotlin.math.abs

/**
 * Attaches Android's native per-session Equalizer, BassBoost, and LoudnessEnhancer
 * directly to ExoPlayer's audioSessionId for reliable offline video EQ.
 */
class ExoEqualizerController {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var loudness: LoudnessEnhancer? = null
    private var attachedSessionId: Int = 0

    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        release()
        attachedSessionId = audioSessionId
        runCatching { equalizer = Equalizer(0, audioSessionId) }
        runCatching { bassBoost = BassBoost(0, audioSessionId) }
        runCatching { loudness = LoudnessEnhancer(audioSessionId) }
    }

    fun apply(settings: EqSettings) {
        val safe = settings.normalized()

        equalizer?.let { eq ->
            runCatching {
                eq.enabled = safe.enabled
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val numBands = eq.numberOfBands.toInt()
                for (b in 0 until numBands) {
                    val centerHz = eq.getCenterFreq(b.toShort()) / 1000
                    val nearestIdx = EqConstants.BAND_FREQUENCIES_HZ.indices.minByOrNull { idx ->
                        abs(EqConstants.BAND_FREQUENCIES_HZ[idx] - centerHz)
                    } ?: 0
                    val db = safe.bandsDb[nearestIdx]
                    val millibels = (db * 100).coerceIn(minLevel, maxLevel).toShort()
                    eq.setBandLevel(b.toShort(), millibels)
                }
            }
        }

        bassBoost?.let { bb ->
            runCatching {
                bb.enabled = safe.enabled && safe.bassBoostPercent > 0
                if (bb.strengthSupported) {
                    bb.setStrength((safe.bassBoostPercent * 10).coerceIn(0, 1000).toShort())
                }
            }
        }

        loudness?.let { ln ->
            runCatching {
                ln.enabled = safe.enabled && safe.preampDb > 0
                ln.setTargetGain((safe.preampDb * 100).coerceIn(0, 600))
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { loudness?.release() }
        equalizer = null
        bassBoost = null
        loudness = null
        attachedSessionId = 0
    }
}
