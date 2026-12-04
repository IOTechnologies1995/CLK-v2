package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.CyberSound
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class CyberSoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var playbackJob: Job? = null
    private val sampleRate = 44100

    fun preview(sound: CyberSound, onComplete: () -> Unit = {}) {
        stop()
        playbackJob = scope.launch {
            val pcm = synthesizePattern(sound, durationSeconds = 2.4)
            playBufferOnce(pcm, isAlarm = false)
            if (isActive) {
                onComplete()
            }
        }
    }

    fun startLoop(sound: CyberSound, vibrate: Boolean) {
        stop()
        if (vibrate) {
            startVibrationPattern(sound)
        }
        playbackJob = scope.launch {
            val pcm = synthesizePattern(sound, durationSeconds = 3.2)
            playBufferLooping(pcm)
        }
    }

    fun stop() {
        playbackJob?.cancel()
        playbackJob = null
        stopVibration()
    }

    private suspend fun playBufferOnce(pcm: ShortArray, isAlarm: Boolean) {
        val track = createAudioTrack(pcm.size, isAlarm = isAlarm) ?: return
        try {
            track.play()
            var offset = 0
            val chunkSize = 2048
            while (offset < pcm.size && currentCoroutineContext().isActive) {
                val count = minOf(chunkSize, pcm.size - offset)
                val written = track.write(pcm, offset, count)
                if (written <= 0) return
                offset += written
            }
        } catch (_: Throwable) {
            // Audio device unavailable in headless or test environment
        } finally {
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
    }

    private suspend fun playBufferLooping(pcm: ShortArray) {
        val track = createAudioTrack(pcm.size, isAlarm = true) ?: return
        try {
            track.play()
            val chunkSize = 2048
            while (currentCoroutineContext().isActive) {
                var offset = 0
                while (offset < pcm.size && currentCoroutineContext().isActive) {
                    val count = minOf(chunkSize, pcm.size - offset)
                    val written = track.write(pcm, offset, count)
                    if (written <= 0) return
                    offset += written
                }
            }
        } catch (_: Throwable) {
            // Audio device unavailable in headless or test environment
        } finally {
            runCatching {
                track.pause()
                track.flush()
                track.release()
            }
        }
    }

    private fun createAudioTrack(sampleCount: Int, isAlarm: Boolean): AudioTrack? = runCatching {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(4096)

        val usage = if (isAlarm) {
            AudioAttributes.USAGE_ALARM
        } else {
            AudioAttributes.USAGE_MEDIA
        }

        val attrs = AudioAttributes.Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        AudioTrack.Builder()
            .setAudioAttributes(attrs)
            .setAudioFormat(format)
            .setBufferSizeInBytes(maxOf(minBuf, minOf(sampleCount * 2, 16384)))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }.getOrNull()

    private fun synthesizePattern(sound: CyberSound, durationSeconds: Double): ShortArray {
        val totalSamples = (sampleRate * durationSeconds).toInt()
        val buffer = ShortArray(totalSamples)
        val twoPi = 2.0 * PI

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val sample = when (sound) {
                CyberSound.CYBER_PULSE -> {
                    // Sub-bass warm throb + futuristic 4-step cyan arpeggio
                    val step = ((t / 0.20).toInt()) % 8
                    val localT = t % 0.20
                    val freqs = doubleArrayOf(440.0, 554.37, 659.25, 880.0, 659.25, 554.37, 440.0, 0.0)
                    val noteFreq = freqs[step]
                    val noteEnv = exp(-localT * 11.0) * (1.0 - exp(-localT * 180.0))
                    val lead = if (noteFreq > 0.0) {
                        (sin(twoPi * noteFreq * t) * 0.65 +
                            sin(twoPi * noteFreq * 2.0 * t) * 0.25 +
                            sin(twoPi * noteFreq * 0.5 * t) * 0.15) * noteEnv
                    } else 0.0
                    val subT = t % 0.80
                    val subEnv = exp(-subT * 3.5)
                    val sub = sin(twoPi * 110.0 * t) * 0.45 * subEnv
                    (lead * 0.65 + sub * 0.5)
                }

                CyberSound.QUANTUM_CHIME -> {
                    // Crystalline FM synthesis bell chords
                    val notes = listOf(
                        0.0 to 523.25,
                        0.28 to 659.25,
                        0.56 to 783.99,
                        0.84 to 1046.50,
                        1.40 to 783.99,
                        1.75 to 1174.66,
                    )
                    var sum = 0.0
                    for ((start, freq) in notes) {
                        val dt = t - start
                        if (dt >= 0.0 && dt < 1.3) {
                            val env = exp(-dt * 3.4) * (1.0 - exp(-dt * 220.0))
                            val modIndex = 1.6 * exp(-dt * 5.0)
                            val modulator = sin(twoPi * (freq * 2.756) * dt) * modIndex
                            sum += sin(twoPi * freq * dt + modulator) * env * 0.36
                        }
                    }
                    sum
                }

                CyberSound.NEURAL_SIREN -> {
                    // Sci-fi modulated dual-oscillator frequency sweep
                    val cycle = t % 1.6
                    val env = if (cycle < 1.25) {
                        val attack = (cycle / 0.06).coerceAtMost(1.0)
                        val release = ((1.25 - cycle) / 0.18).coerceAtMost(1.0)
                        attack * release
                    } else 0.0
                    val lfo = 0.5 + 0.5 * sin(twoPi * 1.25 * cycle - PI / 2.0)
                    val freq = 340.0 + 420.0 * lfo
                    val phase = twoPi * (340.0 * cycle + 420.0 * (0.5 * cycle - sin(twoPi * 1.25 * cycle) / (2.0 * twoPi * 1.25)))
                    val tremolo = 0.75 + 0.25 * sin(twoPi * 12.0 * t)
                    (sin(phase) * 0.6 + sin(phase * 1.5) * 0.22 + sin(twoPi * freq * 0.5 * t) * 0.18) * env * tremolo * 0.78
                }

                CyberSound.GRID_OVERDRIVE -> {
                    // Tight 132 BPM cyber-tech digital staccato sequence
                    val sixteenth = 60.0 / 132.0 / 4.0
                    val idx = (t / sixteenth).toInt() % 16
                    val localT = t % sixteenth
                    val pattern = doubleArrayOf(
                        587.33, 0.0, 587.33, 880.0,
                        0.0, 739.99, 880.0, 0.0,
                        1174.66, 0.0, 880.0, 739.99,
                        587.33, 0.0, 440.0, 0.0,
                    )
                    val freq = pattern[idx]
                    val gate = if (freq > 0.0) {
                        exp(-localT * 24.0) * (1.0 - exp(-localT * 400.0))
                    } else 0.0
                    val synth = if (freq > 0.0) {
                        // Harmonic-rich cyber lead
                        (sin(twoPi * freq * t) * 0.55 +
                            sin(twoPi * freq * 2.0 * t) * 0.28 +
                            sin(twoPi * freq * 3.0 * t) * 0.12) * gate
                    } else 0.0
                    val kickT = t % (sixteenth * 4.0)
                    val kickPitch = 140.0 * exp(-kickT * 26.0) + 48.0
                    val kick = sin(twoPi * kickPitch * kickT) * exp(-kickT * 14.0) * 0.45
                    synth * 0.68 + kick
                }

                CyberSound.ORBITAL_RADAR -> {
                    // Deep space sonar ping with resonant echo taps
                    val cycle = t % 1.6
                    val echoes = listOf(
                        Triple(0.0, 1.0, 880.0),
                        Triple(0.32, 0.52, 880.0),
                        Triple(0.64, 0.26, 880.0),
                        Triple(0.96, 0.12, 880.0),
                    )
                    var sum = 0.0
                    for ((delay, gain, freq) in echoes) {
                        val dt = cycle - delay
                        if (dt >= 0.0 && dt < 0.7) {
                            val env = exp(-dt * 8.5) * (1.0 - exp(-dt * 250.0))
                            val ping = sin(twoPi * freq * dt) * 0.7 +
                                sin(twoPi * (freq * 1.5) * dt) * 0.22 +
                                sin(twoPi * (freq * 2.0) * dt) * 0.08
                            sum += ping * env * gain * 0.68
                        }
                    }
                    sum
                }

                CyberSound.RETRO_CRT_8BIT -> {
                    // Crisp chiptune square-wave arpeggio + pulse bass
                    val stepLen = 0.11
                    val step = (t / stepLen).toInt() % 12
                    val localT = t % stepLen
                    val notes = doubleArrayOf(
                        523.25, 659.25, 783.99, 1046.50,
                        783.99, 659.25, 587.33, 739.99,
                        880.0, 1174.66, 880.0, 0.0,
                    )
                    val freq = notes[step]
                    val env = if (freq > 0.0) exp(-localT * 12.0) * (1.0 - exp(-localT * 400.0)) else 0.0
                    val square = if (freq > 0.0) {
                        val s = sin(twoPi * freq * t)
                        val sq = if (s >= 0.0) 0.5 else -0.5
                        (sq * 0.65 + sin(twoPi * freq * t) * 0.35) * env
                    } else 0.0
                    val bassFreq = if (step < 6) 130.81 else 146.83
                    val bassSq = if (sin(twoPi * bassFreq * t) >= 0.0) 0.22 else -0.22
                    val bassEnv = exp(-(t % 0.44) * 5.0)
                    (square * 0.6 + bassSq * bassEnv)
                }

                CyberSound.CLASSIC_BELL_CHIME -> {
                    // Warm vintage mechanical twin-bell desk clock ring
                    val burstCycle = t % 1.6
                    val ringing = burstCycle < 0.95
                    if (!ringing) {
                        0.0
                    } else {
                        val striker = 0.55 + 0.45 * sin(twoPi * 16.0 * burstCycle)
                        val env = exp(-burstCycle * 1.4) * (1.0 - exp(-burstCycle * 120.0))
                        // Inharmonic metallic bell partials
                        val bell = sin(twoPi * 1046.5 * t) * 0.48 +
                            sin(twoPi * 2093.0 * t) * 0.26 +
                            sin(twoPi * 2890.0 * t) * 0.16 +
                            sin(twoPi * 4186.0 * t) * 0.10
                        bell * striker * env * 0.82
                    }
                }

                CyberSound.AERO_CRYSTAL -> {
                    // Luminous Frutiger Aero glass marimba + liquid harmonic bloom
                    val notes = listOf(
                        0.0 to 587.33,
                        0.22 to 739.99,
                        0.44 to 880.0,
                        0.66 to 1174.66,
                        1.05 to 987.77,
                        1.35 to 1318.51,
                        1.70 to 1479.98,
                    )
                    var sum = 0.0
                    for ((start, freq) in notes) {
                        val dt = t - start
                        if (dt >= 0.0 && dt < 1.4) {
                            val env = exp(-dt * 2.8) * (1.0 - exp(-dt * 140.0))
                            val shimmer = 0.85 + 0.15 * sin(twoPi * 6.0 * dt)
                            val tone = sin(twoPi * freq * dt) * 0.62 +
                                sin(twoPi * freq * 2.0 * dt) * 0.24 * exp(-dt * 5.0) +
                                sin(twoPi * freq * 3.0 * dt) * 0.10 * exp(-dt * 9.0)
                            sum += tone * env * shimmer * 0.34
                        }
                    }
                    // Warm airy pad underneath
                    val padEnv = 0.5 + 0.5 * sin(twoPi * 0.625 * t)
                    val pad = (sin(twoPi * 293.66 * t) + sin(twoPi * 440.0 * t) * 0.7) * 0.12 * padEnv
                    sum + pad
                }

                CyberSound.Y2K_CHROME_SYNTH -> {
                    // Late-90s/2000s glossy supersaw pluck + rhythmic Euro-tech sparkle
                    val stepLen = 0.15
                    val step = (t / stepLen).toInt() % 8
                    val localT = t % stepLen
                    val freqs = doubleArrayOf(523.25, 659.25, 783.99, 987.77, 1046.50, 987.77, 783.99, 659.25)
                    val f = freqs[step]
                    val pluckEnv = exp(-localT * 14.0) * (1.0 - exp(-localT * 300.0))
                    // Detuned triple oscillator supersaw-like texture
                    val osc1 = sin(twoPi * f * t) + 0.45 * sin(twoPi * 2.0 * f * t)
                    val osc2 = sin(twoPi * (f * 1.006) * t) + 0.35 * sin(twoPi * 2.0 * (f * 1.006) * t)
                    val osc3 = sin(twoPi * (f * 0.994) * t)
                    val lead = ((osc1 + osc2 + osc3) / 3.2) * pluckEnv * 0.72
                    val sub = sin(twoPi * 130.81 * t) * exp(-(t % 0.6) * 4.5) * 0.35
                    lead + sub
                }

                CyberSound.SL8_HYPERDRIVE -> {
                    // Signature SL8 OS dual-phase telemetry cascade
                    val cycle = t % 1.6
                    val pings = listOf(
                        0.00 to 659.25,
                        0.12 to 880.00,
                        0.24 to 1318.51,
                        0.48 to 987.77,
                        0.60 to 1479.98,
                        0.96 to 1760.00,
                    )
                    var sum = 0.0
                    for ((start, freq) in pings) {
                        val dt = cycle - start
                        if (dt >= 0.0 && dt < 0.55) {
                            val env = exp(-dt * 9.5) * (1.0 - exp(-dt * 320.0))
                            val mod = sin(twoPi * (freq * 1.5) * dt) * 0.65 * exp(-dt * 8.0)
                            sum += sin(twoPi * freq * dt + mod) * env * 0.42
                        }
                    }
                    val pulse = sin(twoPi * 82.41 * t) * exp(-(cycle % 0.8) * 5.0) * 0.38
                    sum + pulse
                }
            }

            // Soft clip + smooth fade at loop boundaries to prevent clicks
            val fadeSamples = 600
            val boundaryGain = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > totalSamples - fadeSamples -> (totalSamples - i).toDouble() / fadeSamples
                else -> 1.0
            }
            val clipped = (sample * boundaryGain).coerceIn(-0.95, 0.95)
            buffer[i] = (clipped * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun startVibrationPattern(sound: CyberSound) {
        val vibrator = getVibrator() ?: return
        val pattern = when (sound) {
            CyberSound.CYBER_PULSE -> longArrayOf(0, 220, 120, 220, 400)
            CyberSound.QUANTUM_CHIME -> longArrayOf(0, 140, 160, 140, 160, 240, 500)
            CyberSound.NEURAL_SIREN -> longArrayOf(0, 500, 200, 500, 300)
            CyberSound.GRID_OVERDRIVE -> longArrayOf(0, 100, 80, 100, 80, 100, 80, 250, 250)
            CyberSound.ORBITAL_RADAR -> longArrayOf(0, 180, 220, 100, 700)
            CyberSound.RETRO_CRT_8BIT -> longArrayOf(0, 90, 60, 90, 60, 180, 240)
            CyberSound.CLASSIC_BELL_CHIME -> longArrayOf(0, 420, 120, 420, 550)
            CyberSound.AERO_CRYSTAL -> longArrayOf(0, 160, 180, 200, 460)
            CyberSound.Y2K_CHROME_SYNTH -> longArrayOf(0, 120, 90, 120, 90, 240, 280)
            CyberSound.SL8_HYPERDRIVE -> longArrayOf(0, 110, 70, 110, 70, 300, 340)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createWaveform(pattern, 0))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(pattern, 0)
            }
        }
    }

    private fun stopVibration() {
        runCatching {
            getVibrator()?.cancel()
        }
    }

    private fun getVibrator(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()
}
