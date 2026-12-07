package com.vishnu.ludo.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Small procedural sound engine: every effect is synthesised once into a PCM buffer at start-up,
 * so the APK needs no audio assets. Swap in recorded .ogg files via SoundPool later if wanted.
 */
class SoundFx(context: Context) {

    private val rate = 22050
    /** Filled on a background thread at start-up so the first frame isn't held up; sounds play once ready. */
    @Volatile private var tracks: Map<Fx, AudioTrack> = emptyMap()
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    var enabled = true
    var haptics = true

    init {
        Thread({ tracks = synthesise() }, "sound-synth").apply { priority = Thread.MIN_PRIORITY }.start()
    }

    private fun synthesise(): Map<Fx, AudioTrack> = runCatching {
        mapOf(
            Fx.DICE to build(diceRattle()),
            Fx.STEP to build(tone(880.0, 0.045, 0.35, decay = 60.0)),
            Fx.OPEN to build(sweep(400.0, 900.0, 0.18, 0.45)),
            Fx.CAPTURE to build(sweep(700.0, 140.0, 0.35, 0.6)),
            Fx.HOME to build(arpeggio(listOf(523.25, 659.25, 783.99, 1046.5), 0.09)),
            Fx.SIX to build(arpeggio(listOf(659.25, 987.77), 0.08)),
            Fx.WIN to build(arpeggio(listOf(523.25, 659.25, 783.99, 1046.5, 783.99, 1046.5), 0.13)),
            Fx.TURN to build(tone(587.33, 0.08, 0.25, decay = 25.0)),
        )
    }.getOrDefault(emptyMap())

    fun play(fx: Fx) {
        if (enabled) {
            tracks[fx]?.let { t ->
                runCatching {
                    t.stop()
                    t.reloadStaticData()
                    t.play()
                }
            }
        }
        when (fx) {
            Fx.CAPTURE -> vibrate(60)
            Fx.HOME, Fx.WIN -> vibrate(40)
            Fx.DICE -> vibrate(15)
            Fx.SIX -> vibrate(25)
            else -> Unit
        }
    }

    fun release() = tracks.values.forEach { runCatching { it.release() } }

    private fun vibrate(ms: Long) {
        if (!haptics) return
        runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    private fun build(samples: ShortArray): AudioTrack {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        track.write(samples, 0, samples.size)
        return track
    }

    private fun tone(freq: Double, seconds: Double, vol: Double, decay: Double): ShortArray {
        val n = (rate * seconds).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / rate
            (sin(2 * PI * freq * t) * exp(-decay * t) * vol * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun sweep(from: Double, to: Double, seconds: Double, vol: Double): ShortArray {
        val n = (rate * seconds).toInt()
        var phase = 0.0
        return ShortArray(n) { i ->
            val k = i.toDouble() / n
            phase += 2 * PI * (from + (to - from) * k) / rate
            val env = (1 - k) * minOf(1.0, i / 200.0)
            (sin(phase) * env * vol * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun arpeggio(notes: List<Double>, each: Double): ShortArray =
        notes.map { tone(it, each * 1.6, 0.4, decay = 14.0).copyOf((rate * each).toInt()) }
            .fold(ShortArray(0)) { acc, s -> acc + s }

    /** A few clicks of filtered noise, like a dice tumbling on a board. */
    private fun diceRattle(): ShortArray {
        val n = (rate * 0.55).toInt()
        val out = ShortArray(n)
        val rnd = Random(7)
        val hits = listOf(0.0, 0.07, 0.15, 0.22, 0.31, 0.38, 0.47)
        for (h in hits) {
            val start = (h * rate).toInt()
            val len = (0.035 * rate).toInt()
            var last = 0.0
            for (i in 0 until len) {
                if (start + i >= n) break
                val noise = rnd.nextDouble(-1.0, 1.0)
                last = last * 0.55 + noise * 0.45
                val env = exp(-i / (len / 5.0))
                val v = out[start + i] + last * env * 0.55 * Short.MAX_VALUE
                out[start + i] = v.coerceIn(Short.MIN_VALUE.toDouble(), Short.MAX_VALUE.toDouble()).toInt().toShort()
            }
        }
        return out
    }
}
