package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.EngineSoundType
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight, crash-safe real-time procedural audio synthesizer.
 * Generates continuous engine RPM tone, drift tire screech, rain ambience,
 * dual-tone Indian horn, nitro whoosh, gear shifts, crashes, and UI chimes.
 */
class SoundEngine {
    private val sampleRate = 22050
    private var track: AudioTrack? = null
    private var audioThread: Thread? = null

    @Volatile private var running = false
    @Volatile var enabled = true
    @Volatile var masterVolume = 0.8f
    @Volatile var isDriving = false
    @Volatile var rpmNormalized = 0.12f   // 0..1
    @Volatile var throttle = 0f           // 0..1
    @Volatile var driftIntensity = 0f     // 0..1
    @Volatile var nitroActive = false
    @Volatile var rainIntensity = 0f      // 0..1
    @Volatile var hornActive = false
    @Volatile var engineType: EngineSoundType = EngineSoundType.HATCH_I4

    // One-shot sound envelopes
    @Volatile private var crashEnv = 0f
    @Volatile private var shiftEnv = 0f
    @Volatile private var chimeEnv = 0f
    @Volatile private var chimeFreq = 880f

    fun start() {
        if (running) return
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(2048)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .also { it.play() }

            running = true
            audioThread = Thread({ renderLoop() }, "BharatDriveAudio").apply {
                isDaemon = true
                priority = Thread.NORM_PRIORITY
                start()
            }
        } catch (_: Throwable) {
            running = false
            track = null
        }
    }

    fun triggerCrash(severity: Float = 0.7f) {
        crashEnv = severity.coerceIn(0.25f, 1.0f)
    }

    fun triggerGearShift() {
        shiftEnv = 0.55f
    }

    fun triggerChime(pitchHz: Float = 880f) {
        chimeFreq = pitchHz
        chimeEnv = 0.8f
    }

    fun stop() {
        running = false
        try {
            audioThread?.interrupt()
            audioThread?.join(150)
            track?.stop()
            track?.release()
        } catch (_: Throwable) {
        }
        track = null
        audioThread = null
    }

    private fun renderLoop() {
        val chunkSize = 512
        val buf = ShortArray(chunkSize)
        var phase = 0.0
        var phase2 = 0.0
        var hornPhaseA = 0.0
        var hornPhaseB = 0.0
        var chimePhase = 0.0
        var filteredNoise = 0f
        var smoothRpm = 0.12f

        while (running) {
            val t = track ?: break
            if (!enabled || masterVolume <= 0.01f) {
                buf.fill(0)
                try {
                    t.write(buf, 0, chunkSize)
                    Thread.sleep(16)
                } catch (_: Throwable) {
                    break
                }
                continue
            }

            val baseFreq = when (engineType) {
                EngineSoundType.AUTO_RICKSHAW -> 46f + smoothRpm * 115f
                EngineSoundType.HATCH_I4 -> 58f + smoothRpm * 145f
                EngineSoundType.SEDAN_V6 -> 52f + smoothRpm * 135f
                EngineSoundType.DIESEL_SUV -> 42f + smoothRpm * 98f
                EngineSoundType.MUSCLE_V8 -> 48f + smoothRpm * 132f
                EngineSoundType.SUPER_V10 -> 72f + smoothRpm * 210f
                EngineSoundType.HYPER_V12 -> 84f + smoothRpm * 255f
            }

            val targetRpm = rpmNormalized.coerceIn(0.08f, 1.0f)
            val vol = masterVolume.coerceIn(0f, 1f)

            for (i in 0 until chunkSize) {
                smoothRpm += (targetRpm - smoothRpm) * 0.004f
                var sample = 0f

                if (isDriving) {
                    phase += (2.0 * PI * baseFreq) / sampleRate
                    phase2 += (2.0 * PI * baseFreq * 2.01) / sampleRate
                    val engineRaw = (
                        sin(phase).toFloat() * 0.55f +
                            sin(phase2).toFloat() * 0.28f +
                            sin(phase * 3.0).toFloat() * (0.12f + throttle * 0.12f)
                        )
                    val engineGain = (0.10f + throttle * 0.13f + smoothRpm * 0.07f)
                    sample += engineRaw * engineGain

                    // Drift tire screech (band-limited noise + high whine)
                    val drift = driftIntensity
                    if (drift > 0.05f) {
                        val n = Random.nextFloat() * 2f - 1f
                        filteredNoise = filteredNoise * 0.65f + n * 0.35f
                        sample += (filteredNoise * 0.18f + sin(phase * 14.0).toFloat() * 0.06f) * drift
                    }

                    // Nitro boost jet whoosh
                    if (nitroActive) {
                        val n = Random.nextFloat() * 2f - 1f
                        filteredNoise = filteredNoise * 0.85f + n * 0.15f
                        sample += filteredNoise * 0.25f + sin(phase * 0.5).toFloat() * 0.10f
                    }
                }

                // Classic dual-tone Indian horn (400Hz + 505Hz)
                if (hornActive) {
                    hornPhaseA += (2.0 * PI * 410.0) / sampleRate
                    hornPhaseB += (2.0 * PI * 515.0) / sampleRate
                    sample += (sin(hornPhaseA).toFloat() + sin(hornPhaseB).toFloat()) * 0.14f
                }

                // Rain ambience
                if (rainIntensity > 0.02f && isDriving) {
                    val r = Random.nextFloat() * 2f - 1f
                    sample += r * 0.035f * rainIntensity
                }

                // One-shot crash thud
                if (crashEnv > 0.01f) {
                    val c = Random.nextFloat() * 2f - 1f
                    sample += c * crashEnv * 0.35f
                    crashEnv *= 0.9985f
                }

                // Gear shift blip
                if (shiftEnv > 0.01f) {
                    sample += sin(phase * 0.5).toFloat() * shiftEnv * 0.22f
                    shiftEnv *= 0.996f
                }

                // UI / checkpoint chime
                if (chimeEnv > 0.01f) {
                    chimePhase += (2.0 * PI * chimeFreq) / sampleRate
                    sample += sin(chimePhase).toFloat() * chimeEnv * 0.18f
                    chimeEnv *= 0.9992f
                }

                val clamped = (sample * vol).coerceIn(-0.95f, 0.95f)
                buf[i] = (clamped * 32767f).toInt().toShort()
            }

            try {
                t.write(buf, 0, chunkSize)
            } catch (_: Throwable) {
                break
            }
        }
    }
}
