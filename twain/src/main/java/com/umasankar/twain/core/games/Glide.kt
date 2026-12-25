package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/** Air hockey: each player drags a striker in their own half and knocks the red puck into the far goal. */
class Glide : Game() {
    override val kind get() = Games.GLIDE
    override val target = 7

    companion object {
        const val RAIL = 42f
        const val GOAL = 340f
        const val SR = 74f
        const val PR = 46f
        const val MAX_PUCK = 3600f
    }

    val sx = FloatArray(2); val sy = FloatArray(2)
    private val svx = FloatArray(2); private val svy = FloatArray(2)
    private val grab = IntArray(2) { -1 }
    var px = W / 2; var py = MID
    var pvx = 0f; var pvy = 0f
    private var hitCool = FloatArray(2)
    private var wallCool = 0f

    private fun home(p: Int) { sx[p] = W / 2; sy[p] = if (p == 0) H - 250f else 250f; svx[p] = 0f; svy[p] = 0f }

    override fun newRound() {
        home(0); home(1); grab.fill(-1)
        px = W / 2; pvx = 0f; pvy = 0f
        py = when (lastPoint) { 0 -> MID - 280f; 1 -> MID + 280f; else -> MID }
    }

    private fun clampX(x: Float) = x.coerceIn(RAIL + SR, W - RAIL - SR)
    private fun clampY(p: Int, y: Float) = if (p == 0) y.coerceIn(MID + 6f, H - RAIL - SR) else y.coerceIn(RAIL + SR, MID - 6f)

    override fun play(dt: Float, pads: Array<Pad>) {
        for (p in 0..1) {
            hitCool[p] -= dt
            val live = pads[p].live
            val t = live.firstOrNull { it.id == grab[p] } ?: live.firstOrNull()
            val ox = sx[p]; val oy = sy[p]
            if (t != null) {
                grab[p] = t.id
                val tx = clampX(t.x); val ty = clampY(p, t.y)
                var dx = tx - sx[p]; var dy = ty - sy[p]
                val d = sqrt(dx * dx + dy * dy); val m = 6200f * dt
                if (d > m) { dx *= m / d; dy *= m / d }
                sx[p] += dx; sy[p] += dy
            } else grab[p] = -1
            val rvx = (sx[p] - ox) / dt; val rvy = (sy[p] - oy) / dt
            svx[p] = svx[p] * 0.4f + rvx * 0.6f; svy[p] = svy[p] * 0.4f + rvy * 0.6f
        }

        // puck
        px += pvx * dt; py += pvy * dt
        val damp = exp(-0.3f * dt); pvx *= damp; pvy *= damp
        for (p in 0..1) collideStriker(p)
        wallCool -= dt
        if (px < RAIL + PR) { px = RAIL + PR; if (pvx < 0) { wall(abs(pvx)); pvx = -pvx * 0.86f } }
        if (px > W - RAIL - PR) { px = W - RAIL - PR; if (pvx > 0) { wall(abs(pvx)); pvx = -pvx * 0.86f } }
        val inMouth = abs(px - W / 2) < GOAL / 2
        if (!inMouth) {
            if (py < RAIL + PR) { py = RAIL + PR; if (pvy < 0) { wall(abs(pvy)); pvy = -pvy * 0.86f } }
            if (py > H - RAIL - PR) { py = H - RAIL - PR; if (pvy > 0) { wall(abs(pvy)); pvy = -pvy * 0.86f } }
        }
        post(W / 2 - GOAL / 2, RAIL); post(W / 2 + GOAL / 2, RAIL); post(W / 2 - GOAL / 2, H - RAIL); post(W / 2 + GOAL / 2, H - RAIL)
        val sp = sqrt(pvx * pvx + pvy * pvy)
        if (sp > MAX_PUCK) { pvx *= MAX_PUCK / sp; pvy *= MAX_PUCK / sp }
        if (py < -PR * 0.4f) point(0)
        else if (py > H + PR * 0.4f) point(1)
    }

    private fun wall(v: Float) { if (v > 80f && wallCool <= 0f) { sfx(Sfx.WALL); wallCool = 0.06f } }

    private fun post(x: Float, y: Float) {
        val dx = px - x; val dy = py - y; val d = sqrt(dx * dx + dy * dy); val m = PR + 7f
        if (d < m && d > 0.01f) {
            val nx = dx / d; val ny = dy / d
            px = x + nx * m; py = y + ny * m
            val rel = pvx * nx + pvy * ny
            if (rel < 0) { pvx -= 1.8f * rel * nx; pvy -= 1.8f * rel * ny; wall(-rel) }
        }
    }

    private fun collideStriker(p: Int) {
        val dx = px - sx[p]; val dy = py - sy[p]
        val d = sqrt(dx * dx + dy * dy); val m = PR + SR
        if (d >= m) return
        val nx: Float; val ny: Float
        if (d < 0.01f) { nx = 0f; ny = if (p == 0) -1f else 1f } else { nx = dx / d; ny = dy / d }
        px = sx[p] + nx * m; py = sy[p] + ny * m
        val rel = (pvx - svx[p]) * nx + (pvy - svy[p]) * ny
        if (rel < 0) {
            pvx -= 1.9f * rel * nx; pvy -= 1.9f * rel * ny
            if (hitCool[p] <= 0f) { sfx(if (-rel > 900f) Sfx.CLACK else Sfx.TOK); hitCool[p] = 0.07f }
        }
    }

    // ------------------------------------------------------------------ drawing
    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            // a faint dot grid: the air holes of the table
            g.color = Look.alpha(c, 0.07f)
            var y = RAIL + 40f
            while (y < H - RAIL) { var x = RAIL + 40f; while (x < W - RAIL) { g.circle(x, y, 2.6f); x += 52f }; y += 52f }
            g.color = Look.alpha(c, 0.32f); g.stroke = 4f
            g.ring(W / 2, MID, 150f)
            g.circle(W / 2, MID, 8f)
            g.arc(W / 2, RAIL, GOAL / 2 + 60f, 0f, 180f)
            g.arc(W / 2, H - RAIL, GOAL / 2 + 60f, 180f, 180f)
            // the rail, broken at each goal mouth
            g.color = Look.alpha(c, 0.85f); g.stroke = 7f
            val l = RAIL; val r = W - RAIL; val t = RAIL; val b = H - RAIL
            g.line(l, t + 40, l, b - 40); g.line(r, t + 40, r, b - 40)
            g.arc(l + 40, t + 40, 40f, 180f, 90f); g.arc(r - 40, t + 40, 40f, 270f, 90f)
            g.arc(l + 40, b - 40, 40f, 90f, 90f); g.arc(r - 40, b - 40, 40f, 0f, 90f)
            g.line(l + 40, t, W / 2 - GOAL / 2, t); g.line(W / 2 + GOAL / 2, t, r - 40, t)
            g.line(l + 40, b, W / 2 - GOAL / 2, b); g.line(W / 2 + GOAL / 2, b, r - 40, b)
        }
        g.color = Look.SEAL; g.stroke = 10f
        g.line(W / 2 - GOAL / 2, RAIL - 2, W / 2 + GOAL / 2, RAIL - 2)
        g.line(W / 2 - GOAL / 2, H - RAIL + 2, W / 2 + GOAL / 2, H - RAIL + 2)
        g.color = Look.SEAL_DEEP
        g.circle(W / 2 - GOAL / 2, RAIL, 9f); g.circle(W / 2 + GOAL / 2, RAIL, 9f)
        g.circle(W / 2 - GOAL / 2, H - RAIL, 9f); g.circle(W / 2 + GOAL / 2, H - RAIL, 9f)
    }

    override fun drawPieces(g: Gfx) {
        Look.seal(g, px, py, PR)
        g.color = Look.alpha(0xFF000000.toInt(), 0.22f); g.stroke = 3f; g.ring(px, py, PR * 0.62f)
        for (p in 0..1) {
            var x = sx[p]; var y = sy[p]
            // the joining phone draws its own striker under the finger straight away
            val lp = localPad
            if (mirror && p == localPlayer && lp != null && phase == Phase.PLAY) lp.live.firstOrNull()?.let { x = clampX(it.x); y = clampY(p, it.y) }
            striker(g, x, y, p)
        }
    }

    private fun striker(g: Gfx, x: Float, y: Float, p: Int) {
        Look.stone(g, x, y, SR, p)
        g.color = Look.alpha(Look.fg(1 - p), 0.22f); g.stroke = 3f
        g.ring(x, y, SR * 0.6f)
        Look.stone(g, x, y, SR * 0.4f, p, shadow = true, lift = 0.7f)
    }

    override fun save(o: SnapOut) { for (p in 0..1) { o.f(sx[p]); o.f(sy[p]) }; o.f(px); o.f(py); o.f(pvx); o.f(pvy) }
    override fun load(i: SnapIn) { for (p in 0..1) { sx[p] = i.f(); sy[p] = i.f() }; px = i.f(); py = i.f(); pvx = i.f(); pvy = i.f() }
}
