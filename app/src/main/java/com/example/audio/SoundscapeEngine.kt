package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.SoundscapeId
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

class SoundscapeEngine {
    private var audioThread: Thread? = null
    @Volatile private var isPlayingFlag = false
    @Volatile private var currentSound: SoundscapeId = SoundscapeId.NONE
    @Volatile private var volume: Float = 0.55f

    fun start(soundId: SoundscapeId, initialVolume: Float) {
        volume = initialVolume.coerceIn(0f, 1f)
        if (soundId == SoundscapeId.NONE) {
            stop()
            return
        }
        if (isPlayingFlag && currentSound == soundId) {
            return
        }
        stop()
        currentSound = soundId
        isPlayingFlag = true

        audioThread = Thread({
            val sampleRate = 22050
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(8192)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val framesPerChunk = 1024
            val pcm = ShortArray(framesPerChunk * 2)
            val rng = Random(System.currentTimeMillis())

            // Filter & synth state
            var pinkB0 = 0.0
            var pinkB1 = 0.0
            var pinkB2 = 0.0
            var lpState = 0.0
            var deepState = 0.0
            var sampleIndex = 0L
            var dropletEnv = 0.0
            var dropletFreq = 900.0
            var thunderEnv = 0.0
            var bowlEnv = 0.45

            val lofiChords = arrayOf(
                doubleArrayOf(261.63, 329.63, 392.00, 493.88), // Cmaj7
                doubleArrayOf(220.00, 261.63, 329.63, 392.00), // Am7
                doubleArrayOf(174.61, 220.00, 261.63, 329.63), // Fmaj7
                doubleArrayOf(196.00, 246.94, 293.66, 349.23)  // G7
            )

            try {
                track.play()
                while (isPlayingFlag) {
                    val activeVol = volume
                    for (i in 0 until framesPerChunk) {
                        val t = sampleIndex.toDouble() / sampleRate
                        val white = rng.nextDouble(-1.0, 1.0)
                        // Pink noise approximation
                        pinkB0 = 0.99765 * pinkB0 + white * 0.0990460
                        pinkB1 = 0.96300 * pinkB1 + white * 0.2965164
                        pinkB2 = 0.57000 * pinkB2 + white * 1.0526913
                        val pink = (pinkB0 + pinkB1 + pinkB2 + white * 0.1848) * 0.14

                        var leftSample: Double
                        var rightSample: Double

                        when (currentSound) {
                            SoundscapeId.WHITE_NOISE -> {
                                lpState = lpState * 0.78 + pink * 0.22
                                val s = lpState * 0.85
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.RAIN -> {
                                lpState = lpState * 0.84 + pink * 0.16
                                if (rng.nextInt(1400) == 0) {
                                    dropletEnv = 0.22
                                    dropletFreq = 650.0 + rng.nextDouble() * 1100.0
                                }
                                val drop = dropletEnv * sin(2.0 * PI * dropletFreq * t)
                                dropletEnv *= 0.994
                                val s = lpState * 0.95 + drop
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.OCEAN_WAVES -> {
                                val waveSwell = 0.28 + 0.72 * (0.5 + 0.5 * sin(2.0 * PI * 0.11 * t))
                                lpState = lpState * 0.88 + pink * 0.12
                                val surfFoam = white * 0.025 * waveSwell * waveSwell
                                val s = lpState * waveSwell * 1.2 + surfFoam
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.LOFI_BEATS -> {
                                val beatPeriod = 60.0 / 72.0
                                val barPos = t % (beatPeriod * 8.0)
                                val chordIdx = (barPos / (beatPeriod * 2.0)).toInt().coerceIn(0, 3)
                                val chord = lofiChords[chordIdx]
                                val beatPhase = (t % beatPeriod) / beatPeriod
                                val kick = if (beatPhase < 0.18) {
                                    val kEnv = 1.0 - (beatPhase / 0.18)
                                    0.35 * kEnv * kEnv * sin(2.0 * PI * (55.0 + 45.0 * kEnv) * t)
                                } else 0.0
                                var pad = 0.0
                                for (f in chord) {
                                    pad += sin(2.0 * PI * f * t) * 0.08
                                }
                                val vinylCrackle = pink * 0.12
                                lpState = lpState * 0.72 + (pad + kick + vinylCrackle) * 0.28
                                val s = lpState * 1.15
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.FOREST_WIND -> {
                                val gust = 0.4 + 0.6 * (0.5 + 0.5 * sin(2.0 * PI * 0.08 * t + sin(2.0 * PI * 0.02 * t)))
                                lpState = lpState * 0.85 + pink * 0.15
                                if (rng.nextInt(18000) == 0) {
                                    dropletEnv = 0.10
                                    dropletFreq = 2200.0 + rng.nextDouble() * 900.0
                                }
                                val chirp = dropletEnv * sin(2.0 * PI * (dropletFreq + 120.0 * sin(2.0 * PI * 14.0 * t)) * t)
                                dropletEnv *= 0.9965
                                val s = lpState * gust * 1.15 + chirp
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.CAFE -> {
                                lpState = lpState * 0.91 + pink * 0.09
                                val swell = 0.65 + 0.35 * sin(2.0 * PI * 0.13 * t)
                                if (rng.nextInt(4500) == 0) {
                                    dropletEnv = 0.12
                                    dropletFreq = 1800.0 + rng.nextDouble() * 900.0
                                }
                                val clink = dropletEnv * sin(2.0 * PI * dropletFreq * t)
                                dropletEnv *= 0.996
                                val s = lpState * swell * 1.1 + clink
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.THUNDERSTORM -> {
                                lpState = lpState * 0.82 + pink * 0.18
                                if (rng.nextInt(95000) == 0) {
                                    thunderEnv = 0.65
                                }
                                deepState = deepState * 0.97 + white * 0.03
                                val rumble = thunderEnv * deepState * 2.4
                                thunderEnv *= 0.99992
                                val s = lpState * 0.95 + rumble
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.SOLFEGGIO_DRONE -> {
                                val base = sin(2.0 * PI * 216.0 * t) * 0.20 +
                                    sin(2.0 * PI * 432.0 * t) * 0.14 +
                                    sin(2.0 * PI * 324.0 * t) * 0.10
                                val shimmer = sin(2.0 * PI * 40.0 * t) * 0.04
                                val breath = 0.78 + 0.22 * sin(2.0 * PI * 0.1 * t)
                                val s = (base * (1.0 + shimmer)) * breath + pink * 0.04
                                leftSample = s
                                rightSample = s
                            }
                            SoundscapeId.NIGHT_CRICKETS -> {
                                lpState = lpState * 0.89 + pink * 0.11
                                val pulse = (sin(2.0 * PI * 2.2 * t)).coerceAtLeast(0.0)
                                val trill = sin(2.0 * PI * 22.0 * t) * 0.5 + 0.5
                                val cricket = 0.045 * pulse * trill * sin(2.0 * PI * 4150.0 * t)
                                val cricket2 = 0.028 * (sin(2.0 * PI * 1.6 * t + 1.2)).coerceAtLeast(0.0) *
                                    sin(2.0 * PI * 3880.0 * t)
                                leftSample = lpState * 0.7 + cricket
                                rightSample = lpState * 0.7 + cricket2
                            }
                            SoundscapeId.ALPHA_BINAURAL -> {
                                // True stereo binaural beat: 200 Hz L vs 210 Hz R -> 10 Hz Alpha
                                lpState = lpState * 0.86 + pink * 0.14
                                val bed = lpState * 0.28
                                leftSample = sin(2.0 * PI * 200.0 * t) * 0.22 + bed
                                rightSample = sin(2.0 * PI * 210.0 * t) * 0.22 + bed
                            }
                            SoundscapeId.THETA_BINAURAL -> {
                                // True stereo binaural beat: 180 Hz L vs 186 Hz R -> 6 Hz Theta
                                lpState = lpState * 0.88 + pink * 0.12
                                val bed = lpState * 0.25
                                leftSample = sin(2.0 * PI * 180.0 * t) * 0.22 + bed
                                rightSample = sin(2.0 * PI * 186.0 * t) * 0.22 + bed
                            }
                            SoundscapeId.ZEN_SINGING_BOWL -> {
                                if (sampleIndex % (sampleRate * 7L) == 0L) {
                                    bowlEnv = 0.42
                                }
                                val fundamental = sin(2.0 * PI * 256.0 * t) * 0.55 +
                                    sin(2.0 * PI * 512.0 * t) * 0.26 +
                                    sin(2.0 * PI * 772.0 * t) * 0.14
                                val bowl = bowlEnv * fundamental
                                bowlEnv = (bowlEnv * 0.99995).coerceAtLeast(0.05)
                                lpState = lpState * 0.90 + pink * 0.10
                                val pan = 0.5 + 0.15 * sin(2.0 * PI * 0.18 * t)
                                leftSample = bowl * (0.85 + pan * 0.15) + lpState * 0.2
                                rightSample = bowl * (1.0 - pan * 0.15) + lpState * 0.2
                            }
                            SoundscapeId.GAMMA_BINAURAL -> {
                                // True stereo binaural beat: 220 Hz L vs 260 Hz R -> 40 Hz Gamma
                                lpState = lpState * 0.84 + pink * 0.16
                                val bed = lpState * 0.22
                                leftSample = sin(2.0 * PI * 220.0 * t) * 0.20 + bed
                                rightSample = sin(2.0 * PI * 260.0 * t) * 0.20 + bed
                            }
                            SoundscapeId.SPACE_AMBIENT -> {
                                val breath = 0.72 + 0.28 * sin(2.0 * PI * 0.06 * t)
                                val pad = (sin(2.0 * PI * 110.0 * t) * 0.24 +
                                    sin(2.0 * PI * 164.81 * t) * 0.16 +
                                    sin(2.0 * PI * 220.0 * t) * 0.12 +
                                    sin(2.0 * PI * 329.63 * t) * 0.07) * breath
                                val drift = sin(2.0 * PI * 0.12 * t)
                                lpState = lpState * 0.90 + pink * 0.10
                                leftSample = pad * (0.9 + 0.1 * drift) + lpState * 0.22
                                rightSample = pad * (0.9 - 0.1 * drift) + lpState * 0.22
                            }
                            SoundscapeId.NONE -> {
                                leftSample = 0.0
                                rightSample = 0.0
                            }
                        }

                        val scaledL = (leftSample * activeVol * 26000.0)
                            .coerceIn(-32767.0, 32767.0)
                            .toInt()
                            .toShort()
                        val scaledR = (rightSample * activeVol * 26000.0)
                            .coerceIn(-32767.0, 32767.0)
                            .toInt()
                            .toShort()
                        pcm[i * 2] = scaledL
                        pcm[i * 2 + 1] = scaledR
                        sampleIndex++
                    }
                    if (!isPlayingFlag) break
                    track.write(pcm, 0, framesPerChunk * 2)
                }
            } catch (_: Throwable) {
                // Gracefully exit audio loop on teardown
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
        }, "LyserSoundscapeThread").apply {
            isDaemon = true
            start()
        }
    }

    fun setVolume(newVolume: Float) {
        volume = newVolume.coerceIn(0f, 1f)
    }

    fun stop() {
        isPlayingFlag = false
        currentSound = SoundscapeId.NONE
        audioThread?.interrupt()
        audioThread = null
    }
}
