package com.aegiscore.td

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    UI_CLICK,
    BUILD,
    UPGRADE,
    SELL,
    PULSE_SHOT,
    MORTAR_BOOM,
    CRYO_PULSE,
    TESLA_ZAP,
    RAILGUN_SHOT,
    ENEMY_KILL,
    CORE_HIT,
    CARD_PICK,
    METEOR,
    EMP,
    BOSS_HORN,
    VICTORY,
    DEFEAT
}

class SoundEngine {
    @Volatile
    var enabled: Boolean = true

    @Volatile
    private var running: Boolean = false

    private var audioThread: Thread? = null
    private val sampleRate = 22050
    private val queue = ConcurrentLinkedQueue<Voice>()
    private val activeVoices = ArrayList<Voice>(24)

    private class Voice(
        val wave: Int, // 0=sine, 1=square, 2=saw, 3=noise
        var freqStart: Float,
        val freqEnd: Float,
        val durationSec: Float,
        val gain: Float,
        var delaySec: Float = 0f
    ) {
        var elapsed: Float = 0f
        var phase: Float = 0f
    }

    fun start() {
        if (running) return
        running = true
        audioThread = Thread({ runAudioLoop() }, "AegisSoundThread").apply {
            priority = Thread.NORM_PRIORITY + 1
            start()
        }
    }

    fun stop() {
        running = false
        try {
            audioThread?.join(350)
        } catch (_: InterruptedException) {
        }
        audioThread = null
        queue.clear()
    }

    fun play(type: SfxType) {
        if (!enabled || !running) return
        if (queue.size > 20) return
        when (type) {
            SfxType.UI_CLICK -> {
                queue.add(Voice(0, 740f, 960f, 0.045f, 0.16f))
            }
            SfxType.BUILD -> {
                queue.add(Voice(0, 320f, 640f, 0.09f, 0.22f))
                queue.add(Voice(0, 640f, 980f, 0.10f, 0.20f, 0.06f))
            }
            SfxType.UPGRADE -> {
                queue.add(Voice(0, 440f, 554f, 0.08f, 0.20f))
                queue.add(Voice(0, 554f, 659f, 0.08f, 0.20f, 0.06f))
                queue.add(Voice(0, 659f, 880f, 0.14f, 0.24f, 0.12f))
            }
            SfxType.SELL -> {
                queue.add(Voice(0, 880f, 1180f, 0.08f, 0.18f))
                queue.add(Voice(0, 1180f, 1480f, 0.10f, 0.16f, 0.05f))
            }
            SfxType.PULSE_SHOT -> {
                queue.add(Voice(0, 920f, 340f, 0.06f, 0.10f))
            }
            SfxType.MORTAR_BOOM -> {
                queue.add(Voice(3, 180f, 45f, 0.24f, 0.26f))
                queue.add(Voice(0, 140f, 38f, 0.26f, 0.28f))
            }
            SfxType.CRYO_PULSE -> {
                queue.add(Voice(0, 1320f, 880f, 0.12f, 0.11f))
                queue.add(Voice(0, 1760f, 1200f, 0.10f, 0.08f, 0.03f))
            }
            SfxType.TESLA_ZAP -> {
                queue.add(Voice(2, 1600f, 420f, 0.09f, 0.12f))
                queue.add(Voice(3, 900f, 300f, 0.07f, 0.09f))
            }
            SfxType.RAILGUN_SHOT -> {
                queue.add(Voice(2, 1400f, 160f, 0.19f, 0.24f))
                queue.add(Voice(0, 260f, 55f, 0.22f, 0.26f))
            }
            SfxType.ENEMY_KILL -> {
                queue.add(Voice(0, 520f, 780f, 0.055f, 0.09f))
            }
            SfxType.CORE_HIT -> {
                queue.add(Voice(1, 180f, 70f, 0.28f, 0.30f))
                queue.add(Voice(3, 200f, 60f, 0.22f, 0.22f))
            }
            SfxType.CARD_PICK -> {
                queue.add(Voice(0, 523f, 659f, 0.09f, 0.22f))
                queue.add(Voice(0, 659f, 1046f, 0.18f, 0.25f, 0.08f))
            }
            SfxType.METEOR -> {
                queue.add(Voice(0, 220f, 32f, 0.48f, 0.36f))
                queue.add(Voice(3, 300f, 40f, 0.45f, 0.34f))
            }
            SfxType.EMP -> {
                queue.add(Voice(0, 1200f, 110f, 0.42f, 0.30f))
                queue.add(Voice(2, 420f, 90f, 0.35f, 0.20f, 0.04f))
            }
            SfxType.BOSS_HORN -> {
                queue.add(Voice(2, 130f, 118f, 0.55f, 0.30f))
                queue.add(Voice(0, 65f, 58f, 0.60f, 0.34f))
            }
            SfxType.VICTORY -> {
                queue.add(Voice(0, 523f, 523f, 0.14f, 0.22f, 0.00f))
                queue.add(Voice(0, 659f, 659f, 0.14f, 0.22f, 0.12f))
                queue.add(Voice(0, 784f, 784f, 0.14f, 0.22f, 0.24f))
                queue.add(Voice(0, 1046f, 1046f, 0.34f, 0.26f, 0.36f))
            }
            SfxType.DEFEAT -> {
                queue.add(Voice(2, 330f, 293f, 0.20f, 0.22f, 0.00f))
                queue.add(Voice(2, 261f, 220f, 0.24f, 0.22f, 0.18f))
                queue.add(Voice(2, 196f, 130f, 0.40f, 0.24f, 0.38f))
            }
        }
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(1024)

        val track = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Throwable) {
            running = false
            return
        }

        val chunkSize = 512
        val buffer = ShortArray(chunkSize)
        val dt = 1f / sampleRate
        val twoPi = (2.0 * PI).toFloat()

        try {
            track.play()
            while (running) {
                while (true) {
                    val v = queue.poll() ?: break
                    if (activeVoices.size < 20) activeVoices.add(v)
                }

                if (activeVoices.isEmpty() || !enabled) {
                    if (!enabled) activeVoices.clear()
                    for (i in 0 until chunkSize) buffer[i] = 0
                    track.write(buffer, 0, chunkSize)
                    continue
                }

                for (i in 0 until chunkSize) {
                    var mix = 0f
                    var idx = activeVoices.size - 1
                    while (idx >= 0) {
                        val v = activeVoices[idx]
                        if (v.delaySec > 0f) {
                            v.delaySec -= dt
                            idx--
                            continue
                        }
                        val t = v.elapsed / v.durationSec
                        if (t >= 1f) {
                            activeVoices.removeAt(idx)
                            idx--
                            continue
                        }
                        val freq = v.freqStart + (v.freqEnd - v.freqStart) * t
                        v.phase += twoPi * freq * dt
                        if (v.phase > twoPi) v.phase -= twoPi

                        val raw = when (v.wave) {
                            0 -> sin(v.phase.toDouble()).toFloat()
                            1 -> if (v.phase < PI.toFloat()) 0.7f else -0.7f
                            2 -> (v.phase / PI.toFloat()) - 1f
                            else -> Random.nextFloat() * 2f - 1f
                        }

                        val attack = (v.elapsed / 0.008f).coerceAtMost(1f)
                        val env = (1f - t) * (1f - t) * attack
                        mix += raw * env * v.gain
                        v.elapsed += dt
                        idx--
                    }
                    val clamped = mix.coerceIn(-0.92f, 0.92f)
                    buffer[i] = (clamped * 32767f).toInt().toShort()
                }
                track.write(buffer, 0, chunkSize)
            }
        } catch (_: Throwable) {
            // Clean exit on audio hardware interruption
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Throwable) {
            }
        }
    }
}
