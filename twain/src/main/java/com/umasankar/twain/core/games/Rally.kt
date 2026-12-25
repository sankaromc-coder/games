package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** A paddle rally: slide your paddle along your edge; the ball quickens with every return. */
class Rally : Game() {
    override val kind get() = Games.RALLY
    override val target = 7

    companion object {
        const val RAIL = 40f
        const val PW = 250f
        const val PH = 38f
        const val BR = 25f
        const val Y0 = H - 190f
        const val Y1 = 190f
        const val START = 1050f
        const val TOP = 2750f
    }

    val pxs = floatArrayOf(W / 2, W / 2)
    private val pv = FloatArray(2)
    var bx = W / 2; var by = MID; var bvx = 0f; var bvy = 0f
    var speed = START
    var serve = 0f
    var rallyCount = 0
    private val rnd = Random(11)
    private var wallCool = 0f

    override fun newRound() {
        pxs[0] = W / 2; pxs[1] = W / 2
        bx = W / 2; by = MID; bvx = 0f; bvy = 0f; speed = START; rallyCount = 0
        serve = 0.9f
    }

    private fun launch() {
        // towards whoever lost the last point, at a gentle angle
        val down = when (lastPoint) { 0 -> false; 1 -> true; else -> rnd.nextBoolean() }
        val a = (rnd.nextFloat() * 2 - 1) * 0.35f
        bvx = sin(a) * speed; bvy = cos(a) * speed * (if (down) 1 else -1)
    }

    private fun clampP(x: Float) = x.coerceIn(RAIL + PW / 2, W - RAIL - PW / 2)

    override fun play(dt: Float, pads: Array<Pad>) {
        for (p in 0..1) {
            val t = pads[p].live.firstOrNull()
            val o = pxs[p]
            if (t != null) {
                val tx = clampP(t.x)
                val m = 6500f * dt
                pxs[p] += (tx - pxs[p]).coerceIn(-m, m)
            }
            pv[p] = pv[p] * 0.5f + (pxs[p] - o) / dt * 0.5f
        }
        if (serve > 0f) { serve -= dt; if (serve <= 0f) launch(); return }

        bx += bvx * dt; by += bvy * dt
        wallCool -= dt
        if (bx < RAIL + BR) { bx = RAIL + BR; bvx = abs(bvx); if (wallCool <= 0) { sfx(Sfx.WALL); wallCool = 0.05f } }
        if (bx > W - RAIL - BR) { bx = W - RAIL - BR; bvx = -abs(bvx); if (wallCool <= 0) { sfx(Sfx.WALL); wallCool = 0.05f } }

        if (bvy > 0 && by + BR >= Y0 - PH / 2 && by - BR <= Y0 + PH / 2 && abs(bx - pxs[0]) <= PW / 2 + BR) hit(0)
        if (bvy < 0 && by - BR <= Y1 + PH / 2 && by + BR >= Y1 - PH / 2 && abs(bx - pxs[1]) <= PW / 2 + BR) hit(1)

        if (by > H + BR) point(1) else if (by < -BR) point(0)
    }

    private fun hit(p: Int) {
        val off = ((bx - pxs[p]) / (PW / 2 + BR)).coerceIn(-1f, 1f)
        val ang = off * 1.0f   // up to about 57 degrees
        speed = minOf(speed * 1.055f, TOP)
        var vx = sin(ang) * speed + pv[p] * 0.16f
        var vy = cos(ang) * speed * (if (p == 0) -1 else 1)
        val n = sqrt(vx * vx + vy * vy); vx *= speed / n; vy *= speed / n
        // never let the ball travel almost sideways
        if (abs(vy) < speed * 0.42f) { vy = speed * 0.42f * (if (p == 0) -1 else 1); vx = sqrt(speed * speed - vy * vy) * (if (vx < 0) -1 else 1) }
        bvx = vx; bvy = vy
        by = if (p == 0) Y0 - PH / 2 - BR else Y1 + PH / 2 + BR
        rallyCount++
        sfx(if (speed > 2000f) Sfx.CLACK else Sfx.TOK)
        addFx(Fx.RIPPLE, bx, by, p, 0.45f)
    }

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.8f); g.stroke = 6f
            g.line(RAIL, RAIL, RAIL, H - RAIL); g.line(W - RAIL, RAIL, W - RAIL, H - RAIL)
            g.color = Look.alpha(c, 0.18f); g.stroke = 3f
            g.line(W / 2, RAIL + 60, W / 2, MID - 220); g.line(W / 2, MID + 220, W / 2, H - RAIL - 60)
            Draw2.dashed(g, RAIL, Y0 + PH, W - RAIL, Y0 + PH, 14f, 16f)
            Draw2.dashed(g, RAIL, Y1 - PH, W - RAIL, Y1 - PH, 14f, 16f)
            g.color = Look.alpha(c, 0.28f); g.ring(W / 2, MID, 90f)
        }
    }

    override fun drawPieces(g: Gfx) {
        // the ball's wake
        if (phase == Phase.PLAY && serve <= 0f) for (k in 1..4) {
            g.color = Look.alpha(Look.SEAL, 0.18f - k * 0.035f)
            g.circle(bx - bvx * 0.012f * k, by - bvy * 0.012f * k, BR * (1f - k * 0.12f))
        }
        val pulse = if (serve > 0f) 1f + 0.12f * sin(serve * 14f) else 1f
        Look.seal(g, bx, by, BR * pulse)
        for (p in 0..1) {
            var x = pxs[p]
            val lp = localPad
            if (mirror && p == localPlayer && lp != null && phase == Phase.PLAY) lp.live.firstOrNull()?.let { x = clampP(it.x) }
            paddle(g, x, if (p == 0) Y0 else Y1, p)
        }
    }

    private fun paddle(g: Gfx, x: Float, y: Float, p: Int) {
        val l = if (Look.lightFlip) -1f else 1f
        val r = PH / 2
        g.color = Look.alpha(0xFF000000.toInt(), 0.22f)
        g.round(x - PW / 2 + 4 * l, y - r + 7 * l, x + PW / 2 + 4 * l, y + r + 7 * l, r)
        g.color = if (p == 0) 0xFF1A1A1D.toInt() else 0xFFE9E3D7.toInt()
        g.round(x - PW / 2, y - r, x + PW / 2, y + r, r)
        g.color = if (p == 0) Look.alpha(0xFFFFFFFF.toInt(), 0.16f) else Look.alpha(0xFFFFFFFF.toInt(), 0.75f)
        val hy = if (l > 0) y - r + 6 else y + 2
        g.round(x - PW / 2 + 14, hy, x + PW / 2 - 14, hy + r * 0.55f, r * 0.3f)
        g.color = if (p == 0) Look.alpha(Look.PAPER, 0.4f) else Look.alpha(Look.INK, 0.3f); g.stroke = 2.5f
        g.roundOutline(x - PW / 2 + 1, y - r + 1, x + PW / 2 - 1, y + r - 1, r)
    }

    override fun save(o: SnapOut) { o.f(pxs[0]); o.f(pxs[1]); o.f(bx); o.f(by); o.f(bvx); o.f(bvy); o.f(serve) }
    override fun load(i: SnapIn) { pxs[0] = i.f(); pxs[1] = i.f(); bx = i.f(); by = i.f(); bvx = i.f(); bvy = i.f(); serve = i.f() }
}
