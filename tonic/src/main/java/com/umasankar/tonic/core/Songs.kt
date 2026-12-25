package com.umasankar.tonic.core

/** A tune as one value per 16th-note step for each voice: a MIDI note, HOLD or REST. */
class Song(
    val id: Int, val name: String, val bpm: Double, val swing: Double, val loopStart: Int,
    val lead: IntArray, val harm: IntArray, val bass: IntArray, val drums: IntArray,
    val leadVol: Double = 0.55, val harmVol: Double = 0.22, val bassVol: Double = 0.6, val drumVol: Double = 0.5,
) { val length = lead.size }

/**
 * Tonic's music, written for this game. Melodies are bars of notes with lengths in 16ths ("E5/2" is an eighth note,
 * "r/4" a quarter rest). Bass and accompaniment are built from the chord of each bar.
 */
object Songs {
    private val NOTE = mapOf('C' to 0, 'D' to 2, 'E' to 4, 'F' to 5, 'G' to 7, 'A' to 9, 'B' to 11)

    fun midi(s: String): Int {
        var k = NOTE[s[0]] ?: error("bad note $s")
        var i = 1
        if (s[i] == '#') { k++; i++ } else if (s[i] == 'b') { k--; i++ }
        val oct = s.substring(i).toInt()
        return 12 * (oct + 1) + k
    }

    /** One bar of melody into 16 steps. */
    fun bar(src: String): IntArray {
        val out = ArrayList<Int>()
        for (tok in src.trim().split(Regex("\\s+"))) {
            if (tok.isEmpty()) continue
            val parts = tok.split("/")
            val len = if (parts.size > 1) parts[1].toInt() else 2
            if (parts[0] == "r") repeat(len) { out.add(Mixer.REST) }
            else { out.add(midi(parts[0])); repeat(len - 1) { out.add(Mixer.HOLD) } }
        }
        require(out.size == 16) { "bar is ${out.size} steps, not 16: $src" }
        return out.toIntArray()
    }

    /** Chord root (MIDI, octave 2) and whether it is minor. */
    private fun chord(name: String): Pair<Int, Boolean> {
        val minor = name.endsWith("m")
        val root = midi(name.removeSuffix("m").let { if (it.length >= 2 && (it[1] == '#' || it[1] == 'b')) it.substring(0, 2) else it.substring(0, 1) } + "2")
        return root to minor
    }

    private fun tones(name: String): IntArray { val (r, m) = chord(name); return intArrayOf(r, r + (if (m) 3 else 4), r + 7) }

    /** Splits "F G" into the chord for each half bar. */
    private fun halves(spec: String): Array<String> { val p = spec.trim().split(" "); return if (p.size == 1) arrayOf(p[0], p[0]) else arrayOf(p[0], p[1]) }

    fun bassBouncy(spec: String): IntArray {
        val h = halves(spec); val out = IntArray(16) { Mixer.HOLD }
        for (half in 0..1) {
            val t = tones(h[half]); val b = half * 8
            val seq = intArrayOf(t[0], t[0] + 12, t[2], t[0] + 12)
            for (k in 0..3) { out[b + k * 2] = seq[k]; out[b + k * 2 + 1] = Mixer.HOLD }
        }
        return out
    }

    fun bassWalk(spec: String): IntArray {
        val h = halves(spec); val out = IntArray(16) { Mixer.HOLD }
        if (h[0] == h[1]) {
            val t = tones(h[0])
            out[0] = t[0]; out[6] = t[0]; out[8] = t[2]; out[12] = t[0] + 12
        } else {
            val a = tones(h[0]); val b = tones(h[1])
            out[0] = a[0]; out[4] = a[2]; out[8] = b[0]; out[12] = b[2]
        }
        return out
    }

    /** Off-beat chord taps, one voice: the third, then the fifth. */
    fun harmOffbeat(spec: String): IntArray {
        val h = halves(spec); val out = IntArray(16) { Mixer.REST }
        for (beat in 0..3) {
            val t = tones(h[beat / 2])
            out[beat * 4 + 2] = (if (beat % 2 == 0) t[1] else t[2]) + 24
        }
        return out
    }

    /** A soft broken chord in eighths. */
    fun harmArp(spec: String): IntArray {
        val h = halves(spec); val out = IntArray(16) { Mixer.HOLD }
        for (k in 0..7) {
            val t = tones(h[k / 4])
            val order = intArrayOf(0, 1, 2, 1)
            out[k * 2] = t[order[k % 4]] + 24
        }
        return out
    }

    fun drums(p: String): IntArray {
        require(p.length == 16) { "drum bar must be 16: $p" }
        return IntArray(16) { when (p[it]) { 'k' -> 1; 's' -> 2; 'h' -> 3; 'o' -> 4; else -> 0 } }
    }

    private class B(val melody: String, val chord: String, val drum: String, val harmStyle: Int, val bassStyle: Int)

    private fun build(id: Int, name: String, bpm: Double, swing: Double, intro: List<B>, body: List<B>, loop: Boolean = true,
                      lv: Double = 0.55, hv: Double = 0.22, bv: Double = 0.6, dv: Double = 0.5): Song {
        val all = intro + body
        fun cat(f: (B) -> IntArray) = all.flatMap { f(it).toList() }.toIntArray()
        return Song(
            id, name, bpm, swing, if (loop) intro.size * 16 else 0,
            cat { bar(it.melody) },
            cat { if (it.harmStyle == 0) IntArray(16) { Mixer.REST } else if (it.harmStyle == 1) harmOffbeat(it.chord) else harmArp(it.chord) },
            cat { if (it.bassStyle == 0) IntArray(16) { Mixer.REST } else if (it.bassStyle == 1) bassBouncy(it.chord) else bassWalk(it.chord) },
            cat { drums(it.drum) },
            lv, hv, bv, dv,
        )
    }

    // ---------------------------------------------------------------- SUNNY: bright and bouncy, for brisk play
    private const val D1 = "k.h.s.h.k.k.s.h."
    private const val D2 = "k.h.s.h.k.h.s.ss"
    private const val DB = "k...s...k.k.s..."

    val SUNNY: Song by lazy {
        val a = listOf(
            "E5/2 r/1 G5/1 C6/4 B5/2 G5/2 E5/2 G5/2" to "C",
            "D5/4 E5/2 G5/6 r/4" to "C",
            "F5/2 r/1 A5/1 C6/4 A5/2 F5/2 C5/2 F5/2" to "F",
            "D5/4 G5/2 B5/6 r/2 G5/2" to "G",
            "C6/3 B5/1 A5/2 E5/2 A5/2 B5/2 C6/4" to "Am",
            "B5/2 G5/2 E5/4 G5/2 B5/2 G5/4" to "Em",
            "A5/2 G5/2 F5/2 A5/2 G5/2 F5/2 E5/2 D5/2" to "F G",
            "C5/6 r/2 E5/2 G5/2 C6/2 B5/2" to "C",
        )
        val a2 = a.toMutableList().also {
            it[1] = "D5/4 E5/2 C6/6 r/4" to "C"
            it[7] = "C6/8 r/8" to "C"
        }
        val b = listOf(
            "F5/4 E5/2 D5/2 A4/4 D5/4" to "Dm",
            "B4/4 D5/2 G5/6 F5/2 G5/2" to "G",
            "E5/4 G5/2 B5/6 A5/2 G5/2" to "Em",
            "A5/8 r/4 E5/2 G5/2" to "Am",
            "F5/4 A5/2 D6/6 C6/2 A5/2" to "Dm",
            "B5/4 A5/2 G5/4 F5/2 D5/4" to "G",
            "C5/2 F5/2 A5/2 C6/2 B5/2 A5/2 G5/2 F5/2" to "F",
            "G5/4 D5/2 B4/2 G5/2 A5/2 B5/4" to "G",
        )
        val intro = listOf(
            B("r/16", "C", "k.h.k.h.k.h.k.h.", 0, 1),
            B("r/8 C5/2 E5/2 G5/2 B5/2", "C", "k.h.k.h.s.s.ssss", 0, 1),
        )
        fun sec(l: List<Pair<String, String>>, hs: Int, last: String) = l.mapIndexed { i, (m, c) -> B(m, c, if (i == l.size - 1) last else if (i % 2 == 0) D1 else D2, hs, 1) }
        build(0, "SUNNY", 148.0, 0.0, intro, sec(a, 1, D2) + sec(a2, 1, "k.h.s.h.k.k.ssss") + sec(b, 2, "k.k.s.k.s.s.ssss").map { B(it.melody, it.chord, if (it.drum == D1) DB else it.drum, it.harmStyle, it.bassStyle) } + sec(a2, 1, D2))
    }

    // ---------------------------------------------------------------- BREEZE: easy-going, swung, five-note tune
    private const val E1 = "k..hs.h.k.hhs.h."
    private const val E2 = "k..hs.h.k..hs.hh"

    val BREEZE: Song by lazy {
        val a = listOf(
            "A4/4 C5/2 D5/2 E5/4 D5/2 C5/2" to "F",
            "D5/6 C5/2 A4/4 G4/4" to "G",
            "E5/4 G5/2 E5/2 D5/4 E5/4" to "Em",
            "A4/12 r/4" to "Am",
            "D5/4 E5/2 G5/2 A5/4 G5/2 E5/2" to "Dm",
            "D5/4 G5/4 E5/2 D5/2 B4/4" to "G",
            "C5/4 E5/2 G5/2 A5/2 G5/2 E5/2 D5/2" to "C",
            "C5/12 r/4" to "C",
        )
        val c = listOf(
            "E5/2 A5/2 C6/4 A5/2 G5/2 E5/4" to "Am",
            "G5/6 E5/2 D5/4 E5/4" to "Em",
            "C6/4 A5/2 G5/2 A5/4 C6/4" to "F",
            "G5/12 E5/2 G5/2" to "C",
            "A5/4 G5/2 E5/2 D5/4 E5/2 G5/2" to "Dm",
            "E5/4 D5/2 B4/2 G4/8" to "Em",
            "A4/2 C5/2 D5/2 F5/2 E5/4 D5/4" to "F",
            "D5/8 G4/4 B4/4" to "G",
        )
        val intro = listOf(B("r/16", "F", "k...h...k...h...", 2, 2), B("r/12 G4/2 A4/2", "G", "k...h...k..hs.hh", 2, 2))
        fun sec(l: List<Pair<String, String>>) = l.mapIndexed { i, (m, ch) -> B(m, ch, if (i % 2 == 0) E1 else E2, 2, 2) }
        build(1, "BREEZE", 112.0, 0.16, intro, sec(a) + sec(c) + sec(a), lv = 0.5, hv = 0.18, bv = 0.65, dv = 0.38)
    }

    // ---------------------------------------------------------------- short pieces
    val CLEAR: Song by lazy {
        build(10, "CLEAR", 150.0, 0.0, emptyList(), listOf(
            B("C5/2 E5/2 G5/2 C6/4 r/2 G5/2 A5/2", "C", "k.h.s.h.k.h.s.ss", 1, 1),
            B("B5/2 C6/2 D6/2 E6/10", "G C", "k.k.s...k.......", 2, 2),
        ), loop = false)
    }
    val OVER: Song by lazy {
        build(11, "OVER", 96.0, 0.0, emptyList(), listOf(
            B("G4/4 F4/4 E4/4 D4/4", "G Dm", "k...s...k...s...", 0, 2),
            B("C4/12 r/4", "C", "k...............", 0, 2),
        ), loop = false)
    }

    val TRACKS by lazy { listOf(SUNNY, BREEZE) }
}
