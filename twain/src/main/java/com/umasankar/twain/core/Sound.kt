package com.umasankar.twain.core

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/** Every sound in Twain. They are made by code when the app starts, so it carries no sound files. */
enum class Sfx { TOK, CLACK, WALL, GOAL, WIN, TICK, GO, FOUL, PULL, SHOT, BOOM, SKID, RIGHT, WRONG, SELECT, SEAL, CRASH }

/** Builds each sound as a short buffer: stone clicks, a temple bell for points, a drum for the quick-draw signal. */
object Synth {
    const val RATE = 22050

    fun make(s: Sfx): FloatArray = when (s) {
        Sfx.TOK -> render(0.07f) { t, n -> 0.55 * sin(w(1650) * t) * exp(-t / 0.012) + 0.32 * sin(w(3900) * t) * exp(-t / 0.006) + 0.22 * n * exp(-t / 0.004) }
        Sfx.CLACK -> render(0.10f) { t, n -> 0.55 * sin(w(1080) * t) * exp(-t / 0.022) + 0.30 * sin(w(2450) * t) * exp(-t / 0.010) + 0.30 * n * exp(-t / 0.005) }
        Sfx.WALL -> render(0.16f) { t, n -> 0.62 * sin(w(210) * t) * exp(-t / 0.05) + 0.28 * sin(w(640) * t) * exp(-t / 0.02) + 0.14 * n * exp(-t / 0.006) }
        Sfx.GOAL -> bell(740.0, 1.5f, 1.0, 0.0) .also { addLow(it, 98.0, 0.30, 0.28) }
        Sfx.WIN -> {
            val out = FloatArray((RATE * 2.6f).toInt())
            val notes = doubleArrayOf(523.25, 659.26, 783.99, 1046.5)
            for ((k, f) in notes.withIndex()) mixIn(out, bell(f, 2.0f, if (k == 3) 1.0 else 0.75, 0.0), (k * 0.14f * RATE).toInt())
            out
        }
        Sfx.TICK -> render(0.10f) { t, _ -> 0.5 * sin(w(1320) * t) * exp(-t / 0.03) }
        Sfx.GO -> bell(1046.5, 0.7f, 0.9, 0.0)
        Sfx.FOUL -> {
            val out = FloatArray((RATE * 0.42f).toInt())
            mixIn(out, render(0.2f) { t, _ -> 0.6 * tanh(3 * sin(w(150) * t)) * exp(-t / 0.07) }, 0)
            mixIn(out, render(0.24f) { t, _ -> 0.6 * tanh(3 * sin(w(118) * t)) * exp(-t / 0.08) }, (0.15f * RATE).toInt())
            out
        }
        Sfx.PULL -> sweep(0.13f, 210.0, 120.0, 0.04, 0.6, 0.12)
        Sfx.SHOT -> lowNoise(0.2f, 0.22, 0.045, 0.85).also { mixIn(it, sweep(0.12f, 640.0, 150.0, 0.03, 0.3, 0.0), 0) }
        Sfx.BOOM -> lowNoise(0.9f, 0.07, 0.25, 1.0).also { mixIn(it, sweep(0.8f, 95.0, 38.0, 0.3, 0.8, 0.0), 0) }
        Sfx.SKID -> skid()
        Sfx.RIGHT -> FloatArray((RATE * 0.42f).toInt()).also {
            mixIn(it, bell(659.26, 0.3f, 0.6, 0.0), 0); mixIn(it, bell(987.77, 0.34f, 0.7, 0.0), (0.08f * RATE).toInt())
        }
        Sfx.WRONG -> FloatArray((RATE * 0.36f).toInt()).also {
            mixIn(it, render(0.16f) { t, _ -> 0.45 * tanh(2 * sin(w(330) * t)) * exp(-t / 0.06) }, 0)
            mixIn(it, render(0.2f) { t, _ -> 0.45 * tanh(2 * sin(w(247) * t)) * exp(-t / 0.07) }, (0.11f * RATE).toInt())
        }
        Sfx.SELECT -> render(0.06f) { t, _ -> 0.36 * sin(w(2200) * t) * exp(-t / 0.008) + 0.28 * sin(w(1100) * t) * exp(-t / 0.015) }
        Sfx.SEAL -> sweep(0.65f, 160.0, 68.0, 0.18, 0.95, 0.0).also { mixIn(it, lowNoise(0.12f, 0.3, 0.03, 0.5), 0) }
        Sfx.CRASH -> lowNoise(0.45f, 0.15, 0.12, 0.9).also { mixIn(it, make(Sfx.CLACK), 0) }
    }.also { normalise(it) }

    private fun w(f: Int) = 2 * PI * f

    private val rnd = Random(7)

    private inline fun render(sec: Float, fn: (Double, Double) -> Double): FloatArray {
        val n = (RATE * sec).toInt()
        val out = FloatArray(n)
        for (i in 0 until n) {
            val t = i.toDouble() / RATE
            val a = minOf(1.0, t / 0.0015)          // short attack so nothing clicks
            val r = minOf(1.0, (n - i).toDouble() / (RATE * 0.004))
            out[i] = (fn(t, rnd.nextDouble() * 2 - 1) * a * r).toFloat()
        }
        return out
    }

    /** A struck bell: a few out-of-tune partials that die away at different rates. */
    private fun bell(f: Double, sec: Float, amp: Double, detune: Double): FloatArray {
        val ratios = doubleArrayOf(1.0, 2.0, 2.76, 4.07, 5.43)
        val amps = doubleArrayOf(1.0, 0.42, 0.32, 0.14, 0.07)
        val decays = doubleArrayOf(sec * 0.55, sec * 0.32, sec * 0.2, sec * 0.11, sec * 0.06)
        return render(sec) { t, _ ->
            var s = 0.0
            for (k in ratios.indices) s += amps[k] * sin(2 * PI * f * ratios[k] * (1 + detune) * t) * exp(-t / decays[k])
            amp * 0.42 * s
        }
    }

    private fun addLow(out: FloatArray, f: Double, amp: Double, decay: Double) {
        for (i in out.indices) { val t = i.toDouble() / RATE; out[i] += (amp * sin(2 * PI * f * t) * exp(-t / decay) * minOf(1.0, t / 0.003)).toFloat() }
    }

    private fun sweep(sec: Float, f0: Double, f1: Double, decay: Double, amp: Double, noise: Double): FloatArray {
        var ph = 0.0
        return render(sec) { t, n ->
            val f = f1 + (f0 - f1) * exp(-t / (sec * 0.25))
            ph += 2 * PI * f / RATE
            amp * sin(ph) * exp(-t / decay) + noise * n * exp(-t / 0.01)
        }
    }

    private fun lowNoise(sec: Float, a: Double, decay: Double, amp: Double): FloatArray {
        var y = 0.0
        return render(sec) { t, n -> y += a * (n - y); amp * 2.2 * y * exp(-t / decay) }
    }

    private fun skid(): FloatArray {
        var lo = 0.0; var lo2 = 0.0
        return render(0.45f) { t, n ->
            lo += 0.35 * (n - lo); lo2 += 0.08 * (n - lo2)
            val band = lo - lo2
            val env = minOf(1.0, t / 0.05) * exp(-t / 0.22)
            1.6 * band * env * (0.75 + 0.25 * sin(2 * PI * 31 * t))
        }
    }

    private fun mixIn(out: FloatArray, src: FloatArray, at: Int) {
        for (i in src.indices) { val j = at + i; if (j in out.indices) out[j] += src[i] }
    }

    private fun normalise(a: FloatArray) {
        var peak = 0f
        for (v in a) peak = maxOf(peak, kotlin.math.abs(v))
        if (peak > 0f) { val k = 0.82f / peak; for (i in a.indices) a[i] *= k }
    }
}

/** Mixes up to ten sounds at once into a 16-bit stream. Safe to call [play] from any thread. */
class Mixer(val rate: Int = Synth.RATE) {
    private val bank: Array<FloatArray> = Sfx.entries.map { Synth.make(it) }.toTypedArray()
    private val level = floatArrayOf(0.55f, 0.75f, 0.5f, 0.8f, 0.85f, 0.45f, 0.7f, 0.65f, 0.45f, 0.6f, 0.85f, 0.5f, 0.6f, 0.55f, 0.35f, 0.95f, 0.75f)
    private class Voice { var buf: FloatArray? = null; var pos = 0; var gain = 1f }
    private val voices = Array(10) { Voice() }
    private var next = 0
    private val lock = Any()
    @Volatile var volume = 0.9f

    fun sample(s: Sfx): FloatArray = bank[s.ordinal]

    fun play(s: Sfx, gain: Float = 1f) = synchronized(lock) {
        val v = voices.firstOrNull { it.buf == null } ?: voices[next].also { next = (next + 1) % voices.size }
        v.buf = bank[s.ordinal]; v.pos = 0; v.gain = gain * level[s.ordinal]
    }

    fun render(out: ShortArray, n: Int = out.size) = synchronized(lock) {
        val vol = volume
        for (i in 0 until n) {
            var x = 0f
            for (v in voices) {
                val b = v.buf ?: continue
                x += b[v.pos] * v.gain
                if (++v.pos >= b.size) v.buf = null
            }
            x *= vol
            x = if (x > 1f) 1f else if (x < -1f) -1f else x * (1.5f - 0.5f * x * x)
            out[i] = (x * 30000).toInt().toShort()
        }
    }
}
