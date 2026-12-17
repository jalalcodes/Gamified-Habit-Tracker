package com.jllapps.sololeveling

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SystemSoundPlayer {
    var soundEnabled: Boolean = true

    private var soundPool: SoundPool? = null
    private var tapSoundId: Int = 0
    private var notifySoundId: Int = 0
    private var levelUpSoundId: Int = 0
    private var warningSoundId: Int = 0

    fun init(context: Context) {
        if (soundPool != null) return
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        tapSoundId = loadRawIfExists(context, pool, "system_tap")
        notifySoundId = loadRawIfExists(context, pool, "system_notify")
        levelUpSoundId = loadRawIfExists(context, pool, "system_levelup")
        warningSoundId = loadRawIfExists(context, pool, "system_warning")

        soundPool = pool
    }

    private fun loadRawIfExists(context: Context, pool: SoundPool, rawName: String): Int {
        val resId = context.resources.getIdentifier(rawName, "raw", context.packageName)
        return if (resId != 0) pool.load(context, resId, 1) else 0
    }

    fun playTap() {
        if (!soundEnabled) return
        val pool = soundPool
        if (pool != null && tapSoundId != 0) {
            pool.play(tapSoundId, 0.85f, 0.85f, 1, 0, 1.0f)
        } else if (pool != null && notifySoundId != 0) {
            // If only system_notify.mp3 was added, play a slightly faster/softer version on tap
            pool.play(notifySoundId, 0.45f, 0.45f, 1, 0, 1.25f)
        } else {
            playSynthTones(listOf(1320.0 to 28, 1760.0 to 36), volume = 0.22)
        }
    }

    fun playSystemChime() {
        if (!soundEnabled) return
        val pool = soundPool
        if (pool != null && notifySoundId != 0) {
            pool.play(notifySoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else {
            playSynthTones(listOf(880.0 to 55, 1318.5 to 65, 1760.0 to 95), volume = 0.30)
        }
    }

    fun playLevelUp() {
        if (!soundEnabled) return
        val pool = soundPool
        if (pool != null && levelUpSoundId != 0) {
            pool.play(levelUpSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else if (pool != null && notifySoundId != 0) {
            pool.play(notifySoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else {
            playSynthTones(listOf(587.33 to 70, 880.0 to 70, 1174.66 to 80, 1760.0 to 160), volume = 0.38)
        }
    }

    fun playWarning() {
        if (!soundEnabled) return
        val pool = soundPool
        if (pool != null && warningSoundId != 0) {
            pool.play(warningSoundId, 1.0f, 1.0f, 1, 0, 1.0f)
        } else {
            playSynthTones(listOf(440.0 to 90, 349.23 to 130), volume = 0.30)
        }
    }

    private fun playSynthTones(notes: List<Pair<Double, Int>>, volume: Double) {
        Thread {
            try {
                val sampleRate = 44100
                val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
                val buffer = ShortArray(totalSamples)
                var offset = 0

                for ((freq, durationMs) in notes) {
                    val count = (sampleRate * durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val attack = (i.toDouble() / (sampleRate * 0.004)).coerceAtMost(1.0)
                        val decay = exp(-6.5 * (i.toDouble() / count))
                        val env = attack * decay
                        val wave = sin(2.0 * PI * freq * t) + 0.35 * sin(4.0 * PI * freq * t)
                        val sample = (wave * env * volume * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        if (offset < buffer.size) {
                            buffer[offset++] = sample.toShort()
                        }
                    }
                }

                val audioTrack = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(buffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                audioTrack.write(buffer, 0, buffer.size)
                audioTrack.play()
                val totalMs = notes.sumOf { it.second } + 60L
                Thread.sleep(totalMs)
                audioTrack.release()
            } catch (_: Exception) {
            }
        }.start()
    }
}