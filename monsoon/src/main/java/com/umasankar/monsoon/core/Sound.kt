package com.umasankar.monsoon.core

import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/** Every sound effect. They are made by code when the game starts, in the style of a 16-bit sound chip. */
enum class Sfx { JUMP, THROW, POP, FRUIT, TRIP, KITE, KITE_LOST, DEATH, ONE_UP, CHECK, BELL, CLEAR, SPLASH, GRAB, BUMP, SELECT, LOW, REVEAL, OVER, LAND }

object Chip {
    const val RATE = 22050

    fun hz(note: String): Double {
        // "C5", "F#4", "Bb3"
        val names = mapOf('C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11)
        var i = 0
        var n = names[note[i++]] ?: 0
        if (note[i] == '#') { n++; i++ } else if (note[i] == 'b') { n--; i++ }
        val oct = note.substring(i).toInt()
        val midi = (oct + 1) * 12 + n
        return 440.0 * 2.0.pow((midi - 69) / 12.0)
    }

    private fun len(sec: Double) = (RATE * sec).toInt()

    /** Pulse wave with a pitch that slides from f0 to f1, and a simple decay. */
    private fun pulse(out: FloatArray, at: Int, sec: Double, f0: Double, f1: Double, duty: Double, vol: Double, decay: Double = 1e9) {
        var ph = 0.0
        val n = len(sec)
        for (i in 0 until n) {
            val k = i.toDouble() / n
            val f = f0 + (f1 - f0) * k
            ph += f / RATE
            val v = if (ph % 1.0 < duty) 1.0 else -1.0
            val env = exp(-i.toDouble() / RATE / decay) * minOf(1.0, (n - i) / (RATE * 0.004))
            if (at + i < out.size) out[at + i] += (v * vol * env).toFloat()
        }
    }

    private fun tri(out: FloatArray, at: Int, sec: Double, f0: Double, f1: Double, vol: Double, decay: Double = 1e9) {
        var ph = 0.0
        val n = len(sec)
        for (i in 0 until n) {
            val f = f0 + (f1 - f0) * i / n
            ph += f / RATE
            val p = ph % 1.0
            val v = if (p < 0.5) p * 4 - 1 else 3 - p * 4
            val env = exp(-i.toDouble() / RATE / decay) * minOf(1.0, (n - i) / (RATE * 0.004))
            if (at + i < out.size) out[at + i] += (v * vol * env).toFloat()
        }
    }

    private var lfsr = 0x7FFF
    private fun noise(out: FloatArray, at: Int, sec: Double, rate0: Double, rate1: Double, vol: Double, decay: Double) {
        val n = len(sec)
        var acc = 0.0
        var v = 1.0
        for (i in 0 until n) {
            acc += (rate0 + (rate1 - rate0) * i / n) / RATE
            while (acc >= 1) {
                acc -= 1
                val bit = (lfsr xor (lfsr shr 1)) and 1
                lfsr = (lfsr shr 1) or (bit shl 14)
                v = if (lfsr and 1 == 1) 1.0 else -1.0
            }
            val env = exp(-i.toDouble() / RATE / decay)
            if (at + i < out.size) out[at + i] += (v * vol * env).toFloat()
        }
    }

    private fun notes(out: FloatArray, at: Int, step: Double, list: List<String>, duty: Double, vol: Double, hold: Double = 0.9) {
        for ((k, nt) in list.withIndex()) {
            if (nt == ".") continue
            val f = hz(nt)
            pulse(out, at + len(step * k), step * hold, f, f, duty, vol, step * 2.5)
        }
    }

    fun make(s: Sfx): FloatArray {
        val out: FloatArray
        when (s) {
            Sfx.JUMP -> { out = FloatArray(len(0.16)); pulse(out, 0, 0.15, 260.0, 740.0, 0.25, 0.42, 0.09) }
            Sfx.THROW -> {
                out = FloatArray(len(0.12))
                noise(out, 0, 0.05, 12000.0, 4000.0, 0.22, 0.02)
                pulse(out, 0, 0.08, 1150.0, 520.0, 0.125, 0.3, 0.04)
            }
            Sfx.POP -> {
                out = FloatArray(len(0.24))
                notes(out, 0, 0.04, listOf("E6", "B6", "E7"), 0.5, 0.3)
                noise(out, 0, 0.18, 6000.0, 1500.0, 0.25, 0.06)
            }
            Sfx.FRUIT -> { out = FloatArray(len(0.16)); notes(out, 0, 0.055, listOf("A5", "E6"), 0.25, 0.34) }
            Sfx.TRIP -> {
                out = FloatArray(len(0.22))
                tri(out, 0, 0.2, 190.0, 70.0, 0.7, 0.08)
                noise(out, 0, 0.08, 3000.0, 800.0, 0.25, 0.03)
            }
            Sfx.KITE -> { out = FloatArray(len(0.5)); notes(out, 0, 0.06, listOf("C5", "E5", "G5", "C6", "E6", "G6"), 0.25, 0.32) }
            Sfx.KITE_LOST -> { out = FloatArray(len(0.45)); notes(out, 0, 0.08, listOf("G5", "E5", "C5", "G4"), 0.5, 0.32) }
            Sfx.DEATH -> {
                out = FloatArray(len(1.5))
                notes(out, 0, 0.11, listOf("C6", "B5", "Bb5", "A5"), 0.5, 0.3, 0.85)
                pulse(out, len(0.5), 0.9, hz("G5"), hz("C4"), 0.25, 0.3, 0.5)
            }
            Sfx.ONE_UP -> { out = FloatArray(len(0.6)); notes(out, 0, 0.07, listOf("G5", "C6", "E6", "G6", "C7", "G6", "C7"), 0.25, 0.3) }
            Sfx.CHECK -> {
                out = FloatArray(len(0.7))
                tri(out, 0, 0.3, hz("C6"), hz("C6"), 0.5, 0.15)
                tri(out, len(0.12), 0.55, hz("G6"), hz("G6"), 0.5, 0.25)
                pulse(out, len(0.12), 0.4, hz("G5"), hz("G5"), 0.125, 0.12, 0.2)
            }
            Sfx.BELL -> {
                out = FloatArray(len(2.2))
                val ratios = doubleArrayOf(1.0, 2.0, 2.76, 4.07, 5.43)
                val amps = doubleArrayOf(1.0, 0.45, 0.33, 0.16, 0.08)
                val dec = doubleArrayOf(1.1, 0.7, 0.45, 0.25, 0.14)
                for (i in out.indices) {
                    val t = i.toDouble() / RATE
                    var v = 0.0
                    for (k in ratios.indices) v += amps[k] * sin(2 * PI * 660.0 * ratios[k] * t) * exp(-t / dec[k])
                    out[i] = (v * 0.3 * minOf(1.0, t / 0.002)).toFloat()
                }
            }
            Sfx.CLEAR -> {
                out = FloatArray(len(2.4))
                val st = 0.12
                notes(out, 0, st, listOf("C5", "E5", "G5", "C6", ".", "A5", "C6", "D6", "E6", ".", ".", "."), 0.25, 0.28, 0.8)
                notes(out, len(st * 9), st, listOf("G6"), 0.25, 0.3, 6.0)
                notes(out, 0, st, listOf("E4", "G4", "C5", "E5", ".", "F4", "A4", "B4", "C5"), 0.125, 0.16, 0.8)
                tri(out, 0, st * 4, hz("C3"), hz("C3"), 0.5)
                tri(out, len(st * 5), st * 4, hz("F3"), hz("F3"), 0.5)
                tri(out, len(st * 9), st * 8, hz("C3"), hz("C3"), 0.5, 0.6)
            }
            Sfx.SPLASH -> { out = FloatArray(len(0.45)); noise(out, 0, 0.42, 9000.0, 900.0, 0.35, 0.16) }
            Sfx.GRAB -> {
                out = FloatArray(len(0.14))
                noise(out, 0, 0.1, 2500.0, 5000.0, 0.15, 0.04)
                tri(out, 0, 0.1, 400.0, 650.0, 0.4, 0.05)
            }
            Sfx.BUMP -> { out = FloatArray(len(0.12)); tri(out, 0, 0.11, 240.0, 110.0, 0.6, 0.05) }
            Sfx.SELECT -> { out = FloatArray(len(0.08)); pulse(out, 0, 0.07, 1320.0, 1320.0, 0.5, 0.25, 0.03) }
            Sfx.LOW -> { out = FloatArray(len(0.2)); notes(out, 0, 0.07, listOf("A5", ".", "A5"), 0.5, 0.2, 0.6) }
            Sfx.REVEAL -> {
                out = FloatArray(len(0.9))
                notes(out, 0, 0.05, listOf("C6", "G6", "D6", "A6", "E6", "B6", "G6", "D7", "A6", "E7"), 0.125, 0.22, 1.3)
            }
            Sfx.OVER -> {
                out = FloatArray(len(2.2))
                notes(out, 0, 0.3, listOf("E5", "D5", "C5", "A4"), 0.5, 0.26, 0.9)
                tri(out, 0, 1.2, hz("A3"), hz("A3"), 0.4, 0.8)
                tri(out, len(1.2), 1.0, hz("A2"), hz("A2"), 0.5, 0.6)
            }
            Sfx.LAND -> { out = FloatArray(len(0.06)); noise(out, 0, 0.05, 2200.0, 900.0, 0.12, 0.02) }
        }
        return out
    }
}

/**
 * Original chiptune music: a pulse lead, a softer pulse for chords, a triangle bass and noise drums,
 * sequenced in sixteenth notes. The tunes are written here in note names.
 */
class Song(val bpm: Int, val lead: List<String>, val harm: List<String>, val bass: List<String>, val drums: String) {
    val steps get() = lead.size
}

object Tunes {
    private fun bars(vararg b: String): List<String> = b.flatMap { it.trim().split(Regex("\\s+")) }

    /** "C3 G3 A3 ..." chord roots, one per bar, into a bouncing bass line. */
    private fun bassFrom(roots: String): List<String> {
        val out = ArrayList<String>()
        for (r in roots.trim().split(Regex("\\s+"))) {
            val f = Chip.hz(r)
            val name = r
            val fifth = fifthOf(r)
            val oct = r.dropLast(1) + (r.last().digitToInt() + 1)
            out += listOf(name, "-", ".", name, fifth, "-", name, ".", name, "-", ".", name, fifth, "-", oct, ".")
            check(f > 0)
        }
        return out
    }

    private fun fifthOf(r: String): String {
        val order = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
        val n = r.dropLast(1)
        val o = r.last().digitToInt()
        val i = order.indexOf(n)
        val j = i + 7
        return order[j % 12] + (o + j / 12)
    }

    /** Off-beat chord stabs, from chord spellings like "E4G4" (one per bar, two notes alternating). */
    private fun harmFrom(chords: String): List<String> {
        val out = ArrayList<String>()
        for (c in chords.trim().split(Regex("\\s+"))) {
            val a = c.substring(0, 2).let { if (c[1] == 'b' || c[1] == '#') c.substring(0, 3) else it }
            val b = c.substring(a.length)
            for (k in 0 until 16) out += when (k % 4) { 2 -> if (k % 8 == 2) a else b; else -> "." }
        }
        return out
    }

    // The jungle theme: a pentatonic tune that skips along, then dips into the shade and comes back.
    val JUNGLE = Song(
        bpm = 138,
        lead = bars(
            "E5 - G5 - A5 - - G5 E5 - D5 - C5 - D5 -",
            "E5 - - - G5 - E5 - D5 - C5 - A4 - - -",
            "C5 - D5 - E5 - G5 - A5 - C6 - A5 - G5 -",
            "A5 - - - G5 - - - E5 - D5 - E5 - - -",
            "E5 - G5 - A5 - - G5 E5 - D5 - C5 - D5 -",
            "E5 - - - G5 - A5 - C6 - - - D6 - C6 -",
            "A5 - G5 - E5 - G5 - A5 - - - G5 - E5 -",
            "D5 - - - C5 - - - - - - - . . . .",
            "A4 - C5 - D5 - E5 - D5 - C5 - A4 - - -",
            "G4 - A4 - C5 - D5 - E5 - - - D5 - - -",
            "A4 - C5 - D5 - E5 - G5 - E5 - D5 - C5 -",
            "D5 - - - - - E5 - G5 - - - - - . .",
            "A4 - C5 - D5 - E5 - D5 - C5 - A4 - C5 -",
            "D5 - E5 - G5 - A5 - C6 - - - A5 - - -",
            "G5 - E5 - D5 - C5 - D5 - E5 - G5 - A5 -",
            "G5 - - - - - - - . . . . . . . .",
        ),
        harm = harmFrom("E4G4 C4E4 E4G4 D4G4 E4G4 C4E4 F4A4 D4G4 C4E4 D4G4 C4E4 D4G4 C4E4 F4A4 D4G4 D4G4"),
        bass = bassFrom("C3 A2 F2 G2 C3 A2 F2 G2 A2 G2 A2 D3 A2 F2 C3 G2"),
        drums = "K.h.S.h.K.hKS.hh".repeat(15) + "K.h.S.h.K.S.SSSS",
    )

    // The title: slower, a lazy morning version over a held bass.
    val TITLE = Song(
        bpm = 96,
        lead = bars(
            "C5 - - - E5 - G5 - A5 - - - G5 - - -",
            "E5 - - - D5 - C5 - D5 - - - - - - -",
            "C5 - - - E5 - G5 - A5 - - - C6 - - -",
            "A5 - G5 - E5 - - - G5 - - - - - . .",
        ),
        harm = harmFrom("E4G4 D4G4 E4A4 D4G4"),
        bass = bars(
            "C3 - - - - - - - G2 - - - - - - -",
            "A2 - - - - - - - G2 - - - - - - -",
            "F2 - - - - - - - A2 - - - - - - -",
            "G2 - - - - - - - G2 - - - C3 - - -",
        ),
        drums = "K.......h...h...".repeat(4),
    )
}

/** Plays a Song in real time. Channel notes keep sounding through "-" and stop at ".". */
class Player(private val rate: Int) {
    var song: Song? = null
        set(v) { if (field !== v) { field = v; step = -1; sampleInStep = 0 } }
    private var step = -1
    private var sampleInStep = 0
    private val ph = DoubleArray(4)
    private val freq = DoubleArray(4)
    private val age = IntArray(4)
    private var drum = ' '
    private var drumAge = 0
    private var lfsr = 0x4321
    private var noiseAcc = 0.0
    private var noiseV = 1.0

    fun render(out: FloatArray, n: Int, vol: Float) {
        val s = song ?: return
        val spb = (rate * 60.0 / s.bpm / 4).toInt()
        for (i in 0 until n) {
            if (step < 0 || sampleInStep >= spb) { advance(s); sampleInStep = 0 }
            sampleInStep++
            var v = 0.0
            // lead: 25% pulse with a slight decay and vibrato after a while
            if (freq[0] > 0) {
                val vib = if (age[0] > rate / 5) 1 + 0.004 * sin(age[0] * 2 * PI * 5.5 / rate) else 1.0
                ph[0] += freq[0] * vib / rate
                val env = 0.55 + 0.45 * exp(-age[0] / (rate * 0.25))
                v += (if (ph[0] % 1.0 < 0.25) 1 else -1) * 0.13 * env
            }
            if (freq[1] > 0) {
                ph[1] += freq[1] / rate
                val env = exp(-age[1] / (rate * 0.06))
                v += (if (ph[1] % 1.0 < 0.125) 1 else -1) * 0.07 * env
            }
            if (freq[2] > 0) {
                ph[2] += freq[2] / rate
                val p = ph[2] % 1.0
                val tri = if (p < 0.5) p * 4 - 1 else 3 - p * 4
                v += tri * 0.26 * (0.7 + 0.3 * exp(-age[2] / (rate * 0.1)))
            }
            if (drum != ' ') {
                val (r, d, a) = when (drum) { 'K' -> Triple(1800.0, 0.045, 0.32); 'S' -> Triple(7000.0, 0.07, 0.22); else -> Triple(15000.0, 0.018, 0.08) }
                noiseAcc += r / rate
                while (noiseAcc >= 1) {
                    noiseAcc -= 1
                    val bit = (lfsr xor (lfsr shr 1)) and 1
                    lfsr = (lfsr shr 1) or (bit shl 14)
                    noiseV = if (lfsr and 1 == 1) 1.0 else -1.0
                }
                var dv = noiseV * a * exp(-drumAge / (rate * d))
                if (drum == 'K') dv += sin(2 * PI * (90.0 - drumAge * 0.01).coerceAtLeast(40.0) * drumAge / rate) * 0.35 * exp(-drumAge / (rate * 0.07))
                v += dv
                drumAge++
                if (drumAge > rate / 4) drum = ' '
            }
            for (c in 0..2) age[c]++
            out[i] += (v * vol).toFloat()
        }
    }

    private fun advance(s: Song) {
        step = (step + 1) % s.steps
        fun note(c: Int, t: String) {
            when (t) {
                "-" -> {}
                "." -> freq[c] = 0.0
                else -> { freq[c] = Chip.hz(t); age[c] = 0 }
            }
        }
        note(0, s.lead[step])
        note(1, s.harm[step % s.harm.size])
        note(2, s.bass[step % s.bass.size])
        // staccato: a lead note that is followed by a new note is cut a little early by the next one anyway
        val d = s.drums[step % s.drums.length]
        if (d != '.') { drum = d; drumAge = 0 }
    }
}

/** Mixes the music and the effects into 16-bit samples. Safe to call play() from the game thread. */
class Mixer {
    val rate = Chip.RATE
    private val bank: Map<Sfx, FloatArray> = Sfx.entries.associateWith { Chip.make(it) }
    private val requests = ConcurrentLinkedQueue<Sfx>()
    private class Voice(val data: FloatArray, var pos: Int)
    private val voices = ArrayList<Voice>()
    private val player = Player(rate)
    @Volatile var sound = true
    @Volatile var music = true
    @Volatile private var nextSong: Song? = null
    @Volatile private var songChanged = false
    private var scratch = FloatArray(0)

    fun play(s: Sfx) { if (sound) requests.add(s) }

    fun song(s: Song?) { nextSong = s; songChanged = true }

    fun render(out: ShortArray, n: Int) {
        if (scratch.size < n) scratch = FloatArray(n)
        val buf = scratch
        java.util.Arrays.fill(buf, 0, n, 0f)
        if (songChanged) { songChanged = false; player.song = nextSong }
        if (music) player.render(buf, n, 0.62f)
        while (true) {
            val r = requests.poll() ?: break
            if (voices.size >= 8) voices.removeAt(0)
            voices.removeAll { it.data === bank[r] && it.pos < rate / 30 }
            voices.add(Voice(bank[r]!!, 0))
        }
        val it = voices.iterator()
        while (it.hasNext()) {
            val v = it.next()
            val m = minOf(n, v.data.size - v.pos)
            for (i in 0 until m) buf[i] += v.data[v.pos + i] * 0.7f
            v.pos += m
            if (v.pos >= v.data.size) it.remove()
        }
        for (i in 0 until n) {
            var x = buf[i]
            x = if (x > 1f) 1f else if (x < -1f) -1f else x
            out[i] = (x * 28000).toInt().toShort()
        }
    }
}
