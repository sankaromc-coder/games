package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.abs
import kotlin.math.sin

/** Rope pull: every tap hauls the red knot a little towards you. Pull it over your line to take the round. */
class Tug : Game() {
    override val kind get() = Games.TUG
    override val target = 3

    companion object {
        const val LINE = 560f
        const val PULL = 24f
    }

    /** The knot's distance from the seam; positive is towards player 0. */
    var k = 0f
    /** Drawn position, easing after [k] so the rope moves like rope. */
    var shown = 0f
    private val taps = IntArray(2)
    var strain = FloatArray(2)
    private var pullCool = 0f

    override fun newRound() { k = 0f; shown = 0f; taps.fill(0); strain.fill(0f) }

    override fun play(dt: Float, pads: Array<Pad>) {
        pullCool -= dt
        for (p in 0..1) {
            strain[p] = (strain[p] - dt * 2.2f).coerceAtLeast(0f)
            for (t in pads[p].freshDowns()) {
                t.used = true
                k += if (p == 0) PULL else -PULL
                taps[p]++
                strain[p] = minOf(1f, strain[p] + 0.18f)
                addFx(Fx.RIPPLE, t.x, t.y, p, 0.45f)
                if (pullCool <= 0f) { sfx(Sfx.PULL); pullCool = 0.05f }
            }
        }
        shown += (k - shown) * minOf(1f, dt * 16f)
        if (k >= LINE) point(0) else if (k <= -LINE) point(1)
    }

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.75f); g.stroke = 6f
            Draw2.dashed(g, 70f, MID + LINE, W - 70f, MID + LINE, 26f, 18f)
            Draw2.dashed(g, 70f, MID - LINE, W - 70f, MID - LINE, 26f, 18f)
            g.color = Look.alpha(c, 0.12f); g.stroke = 3f
            var y = MID + 100f
            while (y < MID + LINE) { g.line(W / 2 - 40, y, W / 2 + 40, y); g.line(W / 2 - 40, H - y, W / 2 + 40, H - y); y += 100f }
        }
    }

    override fun drawPieces(g: Gfx) {
        val ky = MID + shown
        // the rope: a twisted cord, its twist sliding as it is hauled
        Look.inverse(g) { c, bg ->
            g.color = c; g.stroke = 26f
            g.line(W / 2, -100f, W / 2, H + 100f)
            g.color = Look.alpha(bg, 0.55f); g.stroke = 5f
            val off = ((shown % 34f) + 34f) % 34f
            var y = -100f + off
            while (y < H + 100f) { g.line(W / 2 - 11, y - 9, W / 2 + 11, y + 9); y += 34f }
        }
        // the knot, tied with two tails
        val sway = sin(clock * 7f) * 4f * (strain[0] + strain[1])
        g.color = Look.SEAL_DEEP; g.stroke = 12f
        g.line(W / 2, ky, W / 2 - 52 + sway, ky + 46); g.line(W / 2, ky, W / 2 + 48 + sway, ky - 50)
        g.color = Look.SEAL; g.stroke = 9f
        g.line(W / 2, ky, W / 2 - 52 + sway, ky + 46); g.line(W / 2, ky, W / 2 + 48 + sway, ky - 50)
        Look.seal(g, W / 2, ky, 36f)
        g.color = Look.alpha(Look.ON_SEAL, 0.55f); g.stroke = 3f
        g.line(W / 2 - 22, ky - 10, W / 2 + 22, ky + 10); g.line(W / 2 - 22, ky + 10, W / 2 + 22, ky - 10)
    }

    override fun drawHud(g: Gfx, p: Int) {
        val fg = Look.fg(p)
        // how near the knot is to this player's line
        val mine = if (p == 0) shown else -shown
        g.color = Look.alpha(fg, 0.55f)
        g.text(if (phase == Phase.PLAY && abs(shown) < 30f && clock % 4f < 2.2f) "Tap anywhere on your side" else "", W / 2, MID + LINE + 120f, 34f)
        if (mine > LINE * 0.6f && phase == Phase.PLAY) { g.color = Look.SEAL; g.text("Nearly!", W / 2, MID + LINE + 120f, 52f, Face.DISPLAY) }
    }

    override fun save(o: SnapOut) { o.f(k); o.f(shown); o.f(strain[0]); o.f(strain[1]) }
    override fun load(i: SnapIn) { k = i.f(); shown = i.f(); strain[0] = i.f(); strain[1] = i.f() }
}
