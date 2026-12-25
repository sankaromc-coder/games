package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.random.Random

/**
 * Brain race: the same quick question faces both players: a sum, a times table, a comparison or a count of dots.
 * Tap Yes or No on your side. Right first takes the point; a wrong tap sits you out until the next question.
 */
class Sharp : Game() {
    override val kind get() = Games.SHARP
    override val target = 7
    override val pointPause = 1.6f

    companion object {
        const val Q_TIME = 7f
        const val BY = MID + 660f
        const val BW = 340f
        const val BH = 210f
        const val YES_X = W / 2 - 200f
        const val NO_X = W / 2 + 200f
    }

    class Question(val text: String, val truth: Boolean, val dots: FloatArray?)

    var seed = 1
    var qn = 0
    var q = make(1, 0)
    var qt = 0f
    val locked = BooleanArray(2)
    /** Who answered right, or -1; and which button each player last pressed (0 none, 1 yes, 2 no). */
    var right = -1
    val pressed = IntArray(2)
    private val race = Race()

    override fun newMatch() { seed = (System.nanoTime() and 0xFFFFFF).toInt() or 1; qn = 0 }

    override fun newRound() {
        qn++; q = make(seed, qn); qt = 0f; locked.fill(false); right = -1; pressed.fill(0); race.clear()
    }

    override fun play(dt: Float, pads: Array<Pad>) {
        qt += dt
        for (p in 0..1) for (t in pads[p].freshDowns()) {
            if (locked[p]) continue
            val x = lx(p, t.x); val y = ly(p, t.y)
            val ans = when {
                Look.inRect(x, y, YES_X, BY, BW + 30, BH + 40) -> 1
                Look.inRect(x, y, NO_X, BY, BW + 30, BH + 40) -> 2
                else -> 0
            }
            if (ans == 0) continue
            t.used = true
            if (race.entries.any { it.p == p }) continue
            race.add(p, qt - (clock - t.at).coerceAtLeast(0f), ans, qt)
            pressed[p] = ans
        }
        if (race.ready(qt, grace)) {
            for (e in race.ordered()) {
                if ((e.value == 1) == q.truth) { right = e.p; sfx(Sfx.RIGHT); point(e.p); return }
                if (!locked[e.p]) { locked[e.p] = true; sfx(Sfx.WRONG); addFx(Fx.RIPPLE, if (e.p == 0) (if (e.value == 1) YES_X else NO_X) else W - (if (e.value == 1) YES_X else NO_X), if (e.p == 0) BY else H - BY, e.p, 0.5f) }
            }
            race.clear()
        }
        if (locked[0] && locked[1]) { noPoint(); return }
        if (qt >= Q_TIME) noPoint()
    }

    /** The same seed and number give the same question on both phones. */
    fun make(seed: Int, n: Int): Question {
        val r = Random(seed * 7919 + n * 104729)
        fun near(c: Int, spread: Int): Int { var v: Int; do { v = c + r.nextInt(-spread, spread + 1) } while (v == c || v < 0); return v }
        val truth = r.nextBoolean()
        return when (r.nextInt(4)) {
            0 -> { val a = r.nextInt(4, 20); val b = r.nextInt(3, 16); val c = a + b; val shown = if (truth) c else if (r.nextInt(4) == 0) (if (c < 12 || r.nextBoolean()) c + 10 else c - 10) else near(c, 3); Question("$a + $b = $shown", shown == c, null) }
            1 -> { val a = r.nextInt(2, 10); val b = r.nextInt(2, 10); val c = a * b; val shown = if (truth) c else if (r.nextBoolean()) c + a else near(c, 2); Question("$a × $b = $shown", shown == c, null) }
            2 -> {
                val a = r.nextInt(9, 25); val b = r.nextInt(2, 9); val left = a - b
                val c = maxOf(0, if (truth) left - r.nextInt(1, 4) else left + r.nextInt(0, 3))
                Question("$a − $b > $c", left > c, null)
            }
            else -> {
                val count = r.nextInt(5, 13)
                val shown = if (truth) count else near(count, 2)
                val pts = FloatArray(count * 2)
                var k = 0; var tries = 0
                while (k < count && tries < 2000) {
                    tries++
                    val x = r.nextFloat() * 520f - 260f; val y = r.nextFloat() * 220f - 110f
                    var ok = true
                    for (j in 0 until k) { val dx = pts[j * 2] - x; val dy = pts[j * 2 + 1] - y; if (dx * dx + dy * dy < 62f * 62f) { ok = false; break } }
                    if (ok) { pts[k * 2] = x; pts[k * 2 + 1] = y; k++ }
                }
                Question("$shown dots?", shown == k, pts.copyOf(k * 2))
            }
        }
    }

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.1f); g.stroke = 3f
            g.ring(W / 2, MID, 120f); g.ring(W / 2, MID, 72f)
        }
    }

    override fun drawPieces(g: Gfx) {
        // a thin ring that empties as the question's time runs out
        if (phase == Phase.PLAY) {
            g.color = Look.SEAL; g.stroke = 8f
            g.arc(W / 2, MID, 96f, -90f, 360f * (1f - qt / Q_TIME).coerceIn(0f, 1f))
        }
    }

    override val scoreY = MID + 120f

    override fun drawHud(g: Gfx, p: Int) {
        if (phase != Phase.PLAY && phase != Phase.POINT) return
        val fg = Look.fg(p); val bg = Look.bg(p)
        val qy = MID + 330f
        val d = q.dots
        if (d != null) {
            g.color = Look.alpha(fg, 0.07f); g.round(W / 2 - 300, qy - 150, W / 2 + 300, qy + 150, 30f)
            for (k in 0 until d.size / 2) Look.stone(g, W / 2 + d[k * 2], qy - 10 + d[k * 2 + 1], 24f, p, shadow = true)
            g.color = fg; g.text(q.text, W / 2, qy + 205f, 64f, Face.DISPLAY)
        } else { g.color = fg; g.text(q.text, W / 2, qy + 40f, 118f, Face.DISPLAY) }

        for (b in 1..2) {
            val x = if (b == 1) YES_X else NO_X
            val label = if (b == 1) "Yes" else "No"
            val isRight = (b == 1) == q.truth
            when {
                phase == Phase.POINT && isRight -> {
                    g.color = Look.SEAL; g.round(x - BW / 2, BY - BH / 2, x + BW / 2, BY + BH / 2, 44f)
                    g.color = Look.ON_SEAL; g.text(label, x, BY, 84f, Face.DISPLAY)
                }
                locked[p] && pressed[p] == b -> {
                    g.color = Look.alpha(fg, 0.25f); g.stroke = 4f; g.roundOutline(x - BW / 2, BY - BH / 2, x + BW / 2, BY + BH / 2, 44f)
                    g.color = Look.alpha(fg, 0.3f); g.text(label, x, BY, 84f, Face.DISPLAY)
                    g.color = Look.SEAL; g.stroke = 8f
                    g.line(x - 50, BY - 50, x + 50, BY + 50); g.line(x - 50, BY + 50, x + 50, BY - 50)
                }
                else -> {
                    val dim = if (locked[p] || phase == Phase.POINT) 0.3f else 1f
                    g.color = Look.alpha(fg, dim); g.round(x - BW / 2, BY - BH / 2, x + BW / 2, BY + BH / 2, 44f)
                    g.color = bg; g.text(label, x, BY, 84f, Face.DISPLAY)
                }
            }
        }
        g.color = Look.alpha(fg, 0.5f)
        val line = when {
            phase == Phase.POINT && right == p -> "Right, and first"
            phase == Phase.POINT && right >= 0 -> "They got there first"
            phase == Phase.POINT -> if (q.truth) "It was true" else "It wasn't true"
            locked[p] -> "Not quite. Wait for the next one"
            else -> "True or not?"
        }
        g.text(line, W / 2, BY + BH / 2 + 70f, 32f)
    }

    override fun save(o: SnapOut) { o.i(seed); o.i(qn); o.f(qt); o.b(locked[0]); o.b(locked[1]); o.i(right); o.i(pressed[0]); o.i(pressed[1]) }
    override fun load(i: SnapIn) {
        val s = i.i(); val n = i.i()
        if (s != seed || n != qn) { seed = s; qn = n; q = make(seed, qn) }
        qt = i.f(); locked[0] = i.b(); locked[1] = i.b(); right = i.i(); pressed[0] = i.i(); pressed[1] = i.i()
    }
}
