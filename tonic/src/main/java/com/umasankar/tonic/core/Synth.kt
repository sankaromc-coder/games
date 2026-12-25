package com.umasankar.tonic.core

import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin

/**
 * A tiny four-voice chip synth, written for Tonic: two pulse waves, a stepped triangle for bass and a noise drum,
 * plus three voices for sound effects. All music is played from note data at run time, so the app carries no audio
 * files and the tempo can rise when the bottle fills up.
 */
class Mixer(val rate: Int = 22050) {
    private val lock = Any()

    // ---- public controls (any thread) ----
    @Volatile var musicVol = 7      // 0..10
    @Volatile var soundVol = 8      // 0..10
    @Volatile var tempo = 1.0       // multiplier, set by the game when the bottle is nearly full

    private var song: Song? = null
    private var songLoop = true
    private var step = 0
    private var stepSamples = 0.0
    private var sampleInStep = 0.0
    /** Called on the audio thread when a song that does not loop has finished. */
    @Volatile var songDone = false
    var currentSong = -1; private set

    private val lead = Pulse(0.25)
    private val harm = Pulse(0.5)
    private val bass = Tri()
    private val drum = Noise()
    private val kick = Kick()
    private val chVoices = arrayOf<Voice>(lead, harm, bass)

    private val fx = arrayOf(FxVoice(), FxVoice(), FxVoice())
    private var fxNext = 0

    fun play(s: Song?, loop: Boolean = true) = synchronized(lock) {
        song = s; songLoop = loop; step = -1; sampleInStep = 0.0; stepSamples = 0.0; songDone = false
        currentSong = s?.id ?: -1
        for (v in chVoices) v.off(true)
        drum.amp = 0.0
    }

    fun sfx(e: Sfx) = synchronized(lock) {
        // The same effect restarts on its own voice so rapid taps don't stack up.
        val existing = fx.indexOfFirst { it.effect == e && it.active }
        val v = if (existing >= 0) fx[existing] else fx[fxNext].also { fxNext = (fxNext + 1) % fx.size }
        v.start(e)
    }

    /** Fills [out] with 16-bit mono samples. */
    fun render(out: ShortArray, n: Int = out.size) = synchronized(lock) {
        val mg = (musicVol / 10.0).pow(1.6) * 0.55
        val sg = (soundVol / 10.0).pow(1.6) * 0.95
        for (i in 0 until n) {
            var m = 0.0
            val s = song
            if (s != null) {
                sampleInStep += 1.0
                if (sampleInStep >= stepSamples) { sampleInStep -= stepSamples; advance(s) }
                m += lead.sample(rate) * s.leadVol
                m += harm.sample(rate) * s.harmVol
                m += bass.sample(rate) * s.bassVol
                m += drum.sample(rate) * s.drumVol
                m += kick.sample(rate) * s.drumVol
            }
            var e = 0.0
            for (v in fx) if (v.active) e += v.sample(rate)
            var x = m * mg + e * sg
            // gentle soft clip
            x = if (x > 1) 1.0 else if (x < -1) -1.0 else x * (1.5 - 0.5 * x * x)
            out[i] = (x * 30000).toInt().toShort()
        }
    }

    private fun advance(s: Song) {
        step++
        if (step >= s.length) {
            if (songLoop) step = s.loopStart else { song = null; songDone = true; for (v in chVoices) v.off(false); return }
        }
        val swing = if (s.swing > 0 && step % 2 == 0) 1 + s.swing else if (s.swing > 0) 1 - s.swing else 1.0
        stepSamples = rate * 60.0 / (s.bpm * 4 * tempo) * swing
        trigger(lead, s.lead, s, true)
        trigger(harm, s.harm, s, false)
        trigger(bass, s.bass, s, false)
        when (s.drums[step]) {
            1 -> kick.hit()
            2 -> drum.hit(0.9, 0.11, false)
            3 -> drum.hit(0.35, 0.03, true)
            4 -> drum.hit(0.4, 0.12, true)
        }
    }

    private fun trigger(v: Voice, track: IntArray, s: Song, vib: Boolean) {
        val c = track[step]
        when {
            c >= 0 -> v.on(midiHz(c), vib)
            c == REST -> v.off(false)
        }
        // A note's last step lets go a little early, so repeated notes stay distinct.
        val nextC = if (step + 1 < track.size) track[step + 1] else REST
        if (c != REST && nextC != HOLD) v.releaseIn(stepSamples * 0.72)
    }

    companion object {
        const val HOLD = -2
        const val REST = -1
        fun midiHz(m: Int) = 440.0 * 2.0.pow((m - 69) / 12.0)
    }
}

abstract class Voice {
    var freq = 0.0
    var amp = 0.0
    var target = 0.0
    var gate = false
    var releaseAt = -1.0
    var t = 0.0
    var vib = false
    open val attack = 0.004
    open val release = 0.06
    open val sustain = 0.75
    open val decay = 0.12

    fun on(f: Double, vibrato: Boolean) { freq = f; gate = true; t = 0.0; vib = vibrato; releaseAt = -1.0; restart() }
    fun off(now: Boolean) { gate = false; if (now) amp = 0.0 }
    fun releaseIn(samples: Double) { releaseAt = samples }
    open fun restart() {}

    protected fun env(rate: Int): Double {
        val dt = 1.0 / rate
        t += dt
        if (releaseAt >= 0) { releaseAt -= 1.0; if (releaseAt <= 0) { gate = false; releaseAt = -1.0 } }
        if (gate) {
            val goal = if (t < attack) 1.0 else maxOf(sustain, 1.0 - (t - attack) / decay * (1 - sustain))
            amp += (goal - amp) * if (t < attack) 0.25 else 0.02
        } else amp -= amp * (dt / release) * 4
        return amp
    }

    protected fun curFreq(): Double = if (vib && t > 0.14) freq * (1 + 0.006 * sin(2 * PI * 5.5 * t)) else freq
    abstract fun sample(rate: Int): Double
}

class Pulse(private val duty: Double) : Voice() {
    private var ph = 0.0
    override fun sample(rate: Int): Double {
        val a = env(rate); if (a < 1e-4) return 0.0
        ph += curFreq() / rate; if (ph >= 1) ph -= 1
        return (if (ph < duty) 1.0 else -1.0) * a * 0.5
    }
}

/** The bass: a triangle in 16 steps, like the old sound chips. */
class Tri : Voice() {
    private var ph = 0.0
    override val sustain = 1.0
    override val release = 0.03
    override fun sample(rate: Int): Double {
        val a = env(rate); if (a < 1e-4) return 0.0
        ph += freq / rate; if (ph >= 1) ph -= 1
        val tri = if (ph < 0.5) ph * 4 - 1 else 3 - ph * 4
        return (Math.round(tri * 7.5) / 7.5) * a * 0.9
    }
}

class Noise : Voice() {
    private var lfsr = 1
    private var ph = 0.0
    private var decayS = 0.1
    private var hi = false
    private var v = 0.0
    fun hit(level: Double, decaySec: Double, high: Boolean) { amp = level; decayS = decaySec; hi = high }
    override fun sample(rate: Int): Double {
        if (amp < 1e-4) return 0.0
        ph += (if (hi) 11000.0 else 3200.0) / rate
        while (ph >= 1) { ph -= 1; val b = (lfsr xor (lfsr shr 1)) and 1; lfsr = (lfsr shr 1) or (b shl 14); v = if (lfsr and 1 == 1) 1.0 else -1.0 }
        amp *= 1 - 1.0 / (decaySec() * rate)
        return v * amp * 0.5
    }
    private fun decaySec() = decayS
}

/** A drum thump: a falling sine. */
class Kick : Voice() {
    private var ph = 0.0
    private var k = 1.0
    fun hit() { amp = 1.0; k = 1.0; t = 0.0 }
    override fun sample(rate: Int): Double {
        if (amp < 1e-4) return 0.0
        t += 1.0 / rate
        val f = 55 + 120 * Math.exp(-t * 30)
        ph += f / rate; if (ph >= 1) ph -= 1
        amp *= 1 - 1.0 / (0.09 * rate)
        return sin(2 * PI * ph) * amp * 0.9
    }
}

/** A sound effect: a few short pieces, each a wave sliding from one pitch to another. */
class FxVoice {
    var effect: Sfx? = null
    var active = false
    private var seg = 0
    private var segT = 0.0
    private var ph = 0.0
    private var lfsr = 1
    private var nv = 0.0

    fun start(e: Sfx) { effect = e; active = true; seg = 0; segT = 0.0 }

    fun sample(rate: Int): Double {
        val e = effect ?: return 0.0
        if (seg >= e.segs.size) { active = false; return 0.0 }
        val s = e.segs[seg]
        val p = segT / s.sec
        val f = s.f0 + (s.f1 - s.f0) * p
        segT += 1.0 / rate
        if (segT >= s.sec) { seg++; segT = 0.0 }
        ph += f / rate; if (ph >= 1) ph -= 1
        val fade = if (p > 0.7) (1 - p) / 0.3 else 1.0
        val w = when (s.wave) {
            W.PULSE12 -> if (ph < 0.125) 1.0 else -1.0
            W.PULSE25 -> if (ph < 0.25) 1.0 else -1.0
            W.PULSE50 -> if (ph < 0.5) 1.0 else -1.0
            W.TRI -> if (ph < 0.5) ph * 4 - 1 else 3 - ph * 4
            W.NOISE -> { if (ph < f / rate) { val b = (lfsr xor (lfsr shr 1)) and 1; lfsr = (lfsr shr 1) or (b shl 14); nv = if (lfsr and 1 == 1) 1.0 else -1.0 }; nv }
            W.SILENT -> 0.0
        }
        return w * s.vol * fade * 0.5
    }
}

enum class W { PULSE12, PULSE25, PULSE50, TRI, NOISE, SILENT }
class Seg(val wave: W, val f0: Double, val f1: Double, val sec: Double, val vol: Double)

private fun n(m: Int) = Mixer.midiHz(m)
private fun seg(w: W, m0: Int, m1: Int, ms: Int, v: Double) = Seg(w, n(m0), n(m1), ms / 1000.0, v)
private fun hz(w: W, f0: Double, f1: Double, ms: Int, v: Double) = Seg(w, f0, f1, ms / 1000.0, v)

enum class Sfx(vararg s: Seg) {
    MOVE(seg(W.PULSE12, 81, 81, 22, 0.35)),
    ROTATE(seg(W.PULSE25, 76, 76, 22, 0.4), seg(W.PULSE25, 83, 83, 30, 0.4)),
    BUMP(hz(W.NOISE, 900.0, 600.0, 30, 0.35)),
    LAND(hz(W.TRI, 260.0, 90.0, 70, 0.9), hz(W.NOISE, 1400.0, 900.0, 20, 0.15)),
    CLEAR(seg(W.PULSE25, 84, 84, 45, 0.45), seg(W.PULSE25, 88, 88, 45, 0.45), seg(W.PULSE25, 91, 91, 45, 0.45), seg(W.PULSE25, 96, 96, 110, 0.45)),
    CHAIN(seg(W.PULSE25, 88, 88, 40, 0.45), seg(W.PULSE25, 92, 92, 40, 0.45), seg(W.PULSE25, 95, 95, 40, 0.45), seg(W.PULSE25, 100, 100, 120, 0.45)),
    GERM(hz(W.PULSE50, 380.0, 1300.0, 70, 0.3), hz(W.NOISE, 3000.0, 1500.0, 50, 0.25)),
    SPEEDUP(seg(W.PULSE12, 88, 88, 50, 0.35), seg(W.SILENT, 0, 0, 40, 0.0), seg(W.PULSE12, 88, 88, 50, 0.35)),
    GARBAGE(hz(W.PULSE50, 900.0, 260.0, 240, 0.35)),
    SELECT(seg(W.PULSE25, 84, 84, 35, 0.4), seg(W.PULSE25, 91, 91, 45, 0.35)),
    TICK(seg(W.PULSE12, 79, 79, 25, 0.35)),
    BACK(seg(W.PULSE25, 79, 79, 35, 0.4), seg(W.PULSE25, 72, 72, 45, 0.35)),
    PAUSE(seg(W.PULSE25, 84, 84, 50, 0.4), seg(W.PULSE25, 79, 79, 50, 0.4), seg(W.PULSE25, 72, 72, 80, 0.4)),
    START(seg(W.PULSE25, 72, 72, 60, 0.45), seg(W.PULSE25, 79, 79, 60, 0.45), seg(W.PULSE25, 84, 84, 140, 0.45));

    val segs: List<Seg> = s.toList()
}
