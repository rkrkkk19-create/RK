package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline real-time procedural PCM audio engine for NEW HOLLAND 007.
 * Synthesizes:
 *  - Authentic 3-cylinder rhythmic diesel tractor engine chug/thump (750 -> 2650 RPM)
 *  - Turbo whistle & heavy soil load growl
 *  - Classic Punjabi dual-tone air horn
 *  - Hydraulic lift / hitch hiss
 *  - Gear shifter mechanical click & indicator relay tick-tock
 *  - Reverse gear warning beep
 *  - Optional Punjabi Dhol-inspired bass beat for the tractor sound system!
 */
class TractorAudioEngine {

    private val sampleRate = 22050
    @Volatile var enabled = true
    @Volatile var rpm = 760f
    @Volatile var load = 0f
    @Volatile var hornOn = false
    @Volatile var musicOn = false
    @Volatile var reversing = false
    @Volatile var indicatorBlink = false

    @Volatile private var hydraulicTimer = 0f
    @Volatile private var clickTimer = 0f
    @Volatile private var prevBlink = false

    private var thread: Thread? = null
    @Volatile private var running = false
    private var audioTrack: AudioTrack? = null

    fun triggerHydraulic() {
        hydraulicTimer = 0.28f
    }

    fun triggerShiftClick() {
        clickTimer = 0.065f
    }

    fun start() {
        if (running) return
        running = true
        thread = Thread({ runAudioLoop() }, "NH007-Audio").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        try {
            thread?.join(350)
        } catch (_: InterruptedException) {
        }
        thread = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (_: Exception) {
        }
        audioTrack = null
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(2048)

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
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        } catch (_: Exception) {
            return
        }
        audioTrack = track
        track.play()

        val chunk = ShortArray(512)
        var enginePhase = 0.0
        var subPhase = 0.0
        var hornPhase1 = 0.0
        var hornPhase2 = 0.0
        var beepTimer = 0.0
        var dholTime = 0.0

        while (running) {
            if (!enabled) {
                chunk.fill(0)
                track.write(chunk, 0, chunk.size)
                try {
                    Thread.sleep(16)
                } catch (_: InterruptedException) {
                    break
                }
                continue
            }

            val curRpm = rpm.coerceIn(650f, 2750f)
            val curLoad = load.coerceIn(0f, 1f)
            val fireHz = (curRpm / 60.0) * 1.5
            val dt = 1.0 / sampleRate

            val blinkNow = indicatorBlink
            val blinkEdge = blinkNow != prevBlink
            prevBlink = blinkNow

            for (i in chunk.indices) {
                var sample = 0.0

                // 1. Diesel Engine Synthesis (low thump + rhythmic firing envelope + exhaust rasp)
                enginePhase += fireHz * dt
                if (enginePhase >= 1.0) enginePhase -= 1.0
                subPhase += (fireHz * 0.5) * dt
                if (subPhase >= 1.0) subPhase -= 1.0

                val p = enginePhase
                val pulse = kotlin.math.exp(-p * 6.5) * sin(p * 2.0 * PI * 2.15)
                val body = sin(p * 2.0 * PI) * 0.45 + sin(subPhase * 2.0 * PI) * 0.35
                val knock = (Random.nextFloat() * 2f - 1f) * kotlin.math.exp(-p * 14.0) * (0.14 + curLoad * 0.24)
                val turbo = sin(subPhase * 2.0 * PI * (18.0 + curRpm / 180.0)) * ((curRpm - 1300.0).coerceAtLeast(0.0) / 1400.0) * 0.04
                val engineGain = 0.26 + curLoad * 0.16 + ((curRpm - 750f) / 2000f) * 0.12
                sample += (pulse * 0.72 + body * 0.46 + knock + turbo) * engineGain

                // 2. Classic Dual-Tone Punjabi Tractor Air Horn
                if (hornOn) {
                    hornPhase1 += 352.0 * dt
                    hornPhase2 += 440.0 * dt
                    val h1 = sin(hornPhase1 * 2.0 * PI) + 0.35 * sin(hornPhase1 * 4.0 * PI)
                    val h2 = sin(hornPhase2 * 2.0 * PI) + 0.35 * sin(hornPhase2 * 4.0 * PI)
                    sample += (h1 + h2) * 0.20
                }

                // 3. Hydraulic Hitch/Lift Hiss
                if (hydraulicTimer > 0f) {
                    hydraulicTimer -= dt.toFloat()
                    sample += (Random.nextFloat() * 2f - 1f) * 0.12 + sin(subPhase * 2.0 * PI * 7.0) * 0.04
                }

                // 4. Mechanical Gear Click
                if (clickTimer > 0f) {
                    clickTimer -= dt.toFloat()
                    sample += (Random.nextFloat() * 2f - 1f) * (clickTimer / 0.065f) * 0.24
                }

                // 5. Reverse Warning Beep
                if (reversing) {
                    beepTimer += dt
                    val cycle = beepTimer % 0.85
                    if (cycle < 0.32) {
                        sample += sin(beepTimer * 2.0 * PI * 980.0) * 0.10
                    }
                }

                // 6. Indicator Relay Tick-Tock
                if (blinkEdge && i < 160) {
                    sample += sin(i * 0.45) * kotlin.math.exp(-i / 32.0) * 0.16
                }

                // 7. Punjabi Tractor Sound System Bass Loop (98 BPM Bhangra Dhol-inspired beat)
                if (musicOn) {
                    dholTime += dt
                    val beatPeriod = 60.0 / 98.0
                    val barPos = (dholTime % (beatPeriod * 4.0)) / beatPeriod
                    val frac = barPos % 1.0
                    val step = barPos.toInt()
                    val kickEnv = when {
                        step == 0 || step == 2 || step == 3 -> kotlin.math.exp(-frac * 10.5)
                        step == 1 && frac > 0.5 -> kotlin.math.exp(-(frac - 0.5) * 12.0)
                        else -> 0.0
                    }
                    val bassFreq = if (step % 2 == 0) 64.0 else 72.0
                    val dholKick = sin(frac * 2.0 * PI * bassFreq * (1.0 + kickEnv * 0.8)) * kickEnv * 0.34
                    val slap = if (frac in 0.48..0.56) {
                        (Random.nextFloat() * 2f - 1f) * kotlin.math.exp(-(frac - 0.48) * 55.0) * 0.16
                    } else 0.0
                    sample += dholKick + slap
                }

                val clamped = sample.coerceIn(-0.96, 0.96)
                chunk[i] = (clamped * 32767.0).toInt().toShort()
            }
            track.write(chunk, 0, chunk.size)
        }
    }
}
