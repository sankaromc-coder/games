package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sqrt

/**
 * Disc football: three stones a side and a red ball. Put a finger on one of your stones, pull back like a
 * slingshot and let go. Both players flick at the same time, as many stones at once as they have fingers.
 */
class Flick : Game() {
    override val kind get() = Games.FLICK
    override val target = 5

    companion object {
        const val RAIL = 40f
        const val GOAL = 320f
        const val DR = 54f
        const val BR = 34f
        const val PULL = 270f
        const val POWER = 2800f
        const val N = 7
        const val BALL = 6
    }

    val x = FloatArray(N); val y = FloatArray(N); val vx = FloatArray(N); val vy = FloatArray(N)
    private val r = FloatArray(N) { if (it == BALL) BR else DR }
    private val m = FloatArray(N) { if (it == BALL) 0.55f else 1f }
    private fun owner(i: Int) = if (i == BALL) -1 else i / 3

    /** Fingers aiming a stone: which stone, and where the finger is. */
    class Aim(val touch: Int, val body: Int, var fx: Float, var fy: Float)
    val aims = ArrayList<Aim>()
    private var hitCool = 0f
    private var wallCool = 0f

    override fun newRound() {
        val f = floatArrayOf(500f, 1440f, 270f, 1650f, 730f, 1650f)
        for (k in 0 until 3) {
            x[k] = f[k * 2]; y[k] = f[k * 2 + 1]
            x[k + 3] = W - f[k * 2]; y[k + 3] = H - f[k * 2 + 1]
        }
        x[BALL] = W / 2; y[BALL] = MID
        vx.fill(0f); vy.fill(0f); aims.clear()
    }

    override fun play(dt: Float, pads: Array<Pad>) {
        hitCool -= dt; wallCool -= dt
        for (p in 0..1) {
            for (t in pads[p].freshDowns()) {
                var best = -1; var bd = Float.MAX_VALUE
                for (k in p * 3 until p * 3 + 3) {
                    if (aims.any { it.body == k }) continue
                    val dx = t.x - x[k]; val dy = t.y - y[k]; val d = dx * dx + dy * dy
                    val reach = DR + 80f
                    if (d < reach * reach && d < bd && speed(k) < 320f) { bd = d; best = k }
                }
                if (best >= 0) { aims.add(Aim(t.id, best, t.x, t.y)); t.used = true; sfx(Sfx.SELECT) }
            }
            for (t in pads[p].active) aims.firstOrNull { it.touch == t.id && owner(it.body) == p }?.let { it.fx = t.x; it.fy = t.y }
            for (t in pads[p].ups) {
                val a = aims.firstOrNull { it.touch == t.id && owner(it.body) == p } ?: continue
                aims.remove(a)
                var dx = x[a.body] - t.x; var dy = y[a.body] - t.y
                val d = sqrt(dx * dx + dy * dy)
                if (d > 26f) {
                    val k = minOf(d, PULL) / PULL
                    dx /= d; dy /= d
                    vx[a.body] = dx * k * POWER; vy[a.body] = dy * k * POWER
                    sfx(Sfx.TOK)
                }
            }
        }
        // a stone being aimed doesn't drift away from under the finger
        for (a in aims) { vx[a.body] *= 0.9f; vy[a.body] *= 0.9f }

        for (i in 0 until N) {
            x[i] += vx[i] * dt; y[i] += vy[i] * dt
            val damp = exp((if (i == BALL) -0.95f else -1.55f) * dt); vx[i] *= damp; vy[i] *= damp
        }
        for (i in 0 until N) for (j in i + 1 until N) collide(i, j)
        for (i in 0 until N) walls(i)
        post(W / 2 - GOAL / 2, RAIL); post(W / 2 + GOAL / 2, RAIL); post(W / 2 - GOAL / 2, H - RAIL); post(W / 2 + GOAL / 2, H - RAIL)
        if (y[BALL] < -BR * 0.3f) point(0) else if (y[BALL] > H + BR * 0.3f) point(1)
    }

    private fun speed(i: Int) = sqrt(vx[i] * vx[i] + vy[i] * vy[i])

    private fun collide(i: Int, j: Int) {
        val dx = x[j] - x[i]; val dy = y[j] - y[i]
        val d = sqrt(dx * dx + dy * dy); val mm = r[i] + r[j]
        if (d >= mm || d < 0.01f) return
        val nx = dx / d; val ny = dy / d
        val o = mm - d; val wi = m[j] / (m[i] + m[j]); val wj = m[i] / (m[i] + m[j])
        x[i] -= nx * o * wi; y[i] -= ny * o * wi; x[j] += nx * o * wj; y[j] += ny * o * wj
        val rel = (vx[j] - vx[i]) * nx + (vy[j] - vy[i]) * ny
        if (rel >= 0) return
        val jj = -(1 + 0.88f) * rel / (1 / m[i] + 1 / m[j])
        vx[i] -= jj / m[i] * nx; vy[i] -= jj / m[i] * ny; vx[j] += jj / m[j] * nx; vy[j] += jj / m[j] * ny
        if (hitCool <= 0f && -rel > 120f) { sfx(if (-rel > 900f) Sfx.CLACK else Sfx.TOK); hitCool = 0.05f }
    }

    private fun walls(i: Int) {
        val rr = r[i]
        var hit = 0f
        if (x[i] < RAIL + rr) { x[i] = RAIL + rr; if (vx[i] < 0) { hit = -vx[i]; vx[i] = -vx[i] * 0.8f } }
        if (x[i] > W - RAIL - rr) { x[i] = W - RAIL - rr; if (vx[i] > 0) { hit = vx[i]; vx[i] = -vx[i] * 0.8f } }
        val mouth = i == BALL && abs(x[i] - W / 2) < GOAL / 2
        if (!mouth) {
            if (y[i] < RAIL + rr) { y[i] = RAIL + rr; if (vy[i] < 0) { hit = -vy[i]; vy[i] = -vy[i] * 0.8f } }
            if (y[i] > H - RAIL - rr) { y[i] = H - RAIL - rr; if (vy[i] > 0) { hit = vy[i]; vy[i] = -vy[i] * 0.8f } }
        }
        if (hit > 150f && wallCool <= 0f) { sfx(Sfx.WALL); wallCool = 0.06f }
    }

    private fun post(px: Float, py: Float) {
        val i = BALL
        val dx = x[i] - px; val dy = y[i] - py; val d = sqrt(dx * dx + dy * dy); val mm = BR + 8f
        if (d < mm && d > 0.01f) {
            val nx = dx / d; val ny = dy / d
            x[i] = px + nx * mm; y[i] = py + ny * mm
            val rel = vx[i] * nx + vy[i] * ny
            if (rel < 0) { vx[i] -= 1.8f * rel * nx; vy[i] -= 1.8f * rel * ny }
        }
    }

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            // mown stripes, the faintest touch
            g.color = Look.alpha(c, 0.035f)
            var s = RAIL; var k = 0
            while (s < H - RAIL) { if (k % 2 == 0) g.rect(RAIL, s, W - RAIL, minOf(s + 125f, H - RAIL)); s += 125f; k++ }
            g.color = Look.alpha(c, 0.75f); g.stroke = 6f
            g.line(RAIL, RAIL, RAIL, H - RAIL); g.line(W - RAIL, RAIL, W - RAIL, H - RAIL)
            g.line(RAIL, RAIL, W / 2 - GOAL / 2, RAIL); g.line(W / 2 + GOAL / 2, RAIL, W - RAIL, RAIL)
            g.line(RAIL, H - RAIL, W / 2 - GOAL / 2, H - RAIL); g.line(W / 2 + GOAL / 2, H - RAIL, W - RAIL, H - RAIL)
            g.color = Look.alpha(c, 0.35f); g.stroke = 4f
            g.ring(W / 2, MID, 160f); g.circle(W / 2, MID, 8f)
            val bw = 290f; val bd = 230f
            g.line(W / 2 - bw, RAIL, W / 2 - bw, RAIL + bd); g.line(W / 2 + bw, RAIL, W / 2 + bw, RAIL + bd); g.line(W / 2 - bw, RAIL + bd, W / 2 + bw, RAIL + bd)
            g.line(W / 2 - bw, H - RAIL, W / 2 - bw, H - RAIL - bd); g.line(W / 2 + bw, H - RAIL, W / 2 + bw, H - RAIL - bd); g.line(W / 2 - bw, H - RAIL - bd, W / 2 + bw, H - RAIL - bd)
            g.arc(W / 2, RAIL + bd, 100f, 0f, 180f); g.arc(W / 2, H - RAIL - bd, 100f, 180f, 180f)
        }
        g.color = Look.SEAL; g.stroke = 10f
        g.line(W / 2 - GOAL / 2, RAIL - 2, W / 2 + GOAL / 2, RAIL - 2)
        g.line(W / 2 - GOAL / 2, H - RAIL + 2, W / 2 + GOAL / 2, H - RAIL + 2)
        // the nets behind the goal mouths
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.25f); g.stroke = 2f
            var gx = W / 2 - GOAL / 2
            while (gx <= W / 2 + GOAL / 2) { g.line(gx, RAIL - 4, gx, -40f); g.line(gx, H - RAIL + 4, gx, H + 40f); gx += 20f }
        }
    }

    override fun drawPieces(g: Gfx) {
        for (i in 0 until N) {
            if (i == BALL) {
                Look.seal(g, x[i], y[i], BR)
                g.color = Look.alpha(Look.ON_SEAL, 0.55f); g.stroke = 3f
                g.arc(x[i], y[i], BR * 0.62f, 200f, 140f); g.arc(x[i], y[i], BR * 0.62f, 20f, 140f)
            } else {
                val p = owner(i)
                val aimed = aims.any { it.body == i }
                Look.stone(g, x[i], y[i], DR * (if (aimed) 1.05f else 1f), p, lift = if (aimed) 1.4f else 1f)
                g.color = Look.alpha(Look.fg(1 - p), 0.25f); g.stroke = 3f; g.ring(x[i], y[i], DR * 0.55f)
            }
        }
        for (a in aims) {
            val bx = x[a.body]; val by = y[a.body]
            var dx = bx - a.fx; var dy = by - a.fy
            val d = sqrt(dx * dx + dy * dy); if (d < 10f) continue
            val k = minOf(d, PULL) / PULL
            dx /= d; dy /= d
            // the pull band behind, the flight ahead
            Look.inverse(g) { c, _ -> g.color = Look.alpha(c, 0.45f); g.stroke = 4f; Draw2.dashed(g, bx, by, bx - dx * minOf(d, PULL), by - dy * minOf(d, PULL), 10f, 9f) }
            val len = 80f + 260f * k
            val ex = bx + dx * (DR + len); val ey = by + dy * (DR + len)
            g.color = Look.alpha(Look.SEAL, 0.85f); g.stroke = 7f
            g.line(bx + dx * (DR + 8), by + dy * (DR + 8), ex, ey)
            val ax = -dy; val ay = dx
            g.line(ex, ey, ex - dx * 26 + ax * 18, ey - dy * 26 + ay * 18); g.line(ex, ey, ex - dx * 26 - ax * 18, ey - dy * 26 - ay * 18)
        }
    }

    override fun drawHud(g: Gfx, p: Int) {
        if (phase == Phase.PLAY && score[0] + score[1] == 0 && clock % 6f < 3.5f && aims.none { owner(it.body) == p }) {
            g.color = Look.alpha(Look.fg(p), 0.5f)
            g.text("Hold a stone, pull back, let go", W / 2, MID + 300f, 32f)
        }
    }

    override fun save(o: SnapOut) {
        for (i in 0 until N) { o.f(x[i]); o.f(y[i]) }
        o.i(aims.size); for (a in aims) { o.i(a.body); o.f(a.fx); o.f(a.fy) }
    }
    override fun load(i: SnapIn) {
        for (k in 0 until N) { x[k] = i.f(); y[k] = i.f() }
        aims.clear(); repeat(i.i().coerceIn(0, 6)) { aims.add(Aim(-1, i.i(), i.f(), i.f())) }
    }
}
