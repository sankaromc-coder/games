package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Light trails: both lines never stop growing. Hold the left or right of your side to turn that way (your own left
 * and right, as you sit). Touch any line or the wall and the round is lost.
 */
class Trails : Game() {
    override val kind get() = Games.TRAILS
    override val target = 5

    companion object {
        const val RAIL = 40f
        const val CELL = 6f
        const val TURN = 205f
        const val SPEED0 = 270f
        const val GW = (W / CELL).toInt() + 1
        const val GH = (H / CELL).toInt() + 1
    }

    val hx = FloatArray(2); val hy = FloatArray(2); val ha = FloatArray(2)
    val dead = BooleanArray(2)
    val turning = IntArray(2)
    /** Each line as points; on the joining phone they are rebuilt from the heads in each snapshot. */
    val trX = arrayOf(FloatArray(4096), FloatArray(4096)); val trY = arrayOf(FloatArray(4096), FloatArray(4096))
    val ln = IntArray(2)
    private val grid = IntArray(GW * GH)
    private var stepNo = 1
    var roundNo = 0
    var rt = 0f

    override fun newRound() {
        hx[0] = 330f; hy[0] = H - 300f; ha[0] = -90f
        hx[1] = W - 330f; hy[1] = 300f; ha[1] = 90f
        dead.fill(false); turning.fill(0); ln.fill(0); grid.fill(0); stepNo = 1; roundNo++; rt = 0f
        for (p in 0..1) addPoint(p)
    }

    private fun addPoint(p: Int) {
        if (ln[p] >= trX[p].size) { trX[p] = trX[p].copyOf(ln[p] * 2); trY[p] = trY[p].copyOf(ln[p] * 2) }
        trX[p][ln[p]] = hx[p]; trY[p][ln[p]] = hy[p]; ln[p]++
    }

    private fun cell(x: Float, y: Float): Int {
        val cx = (x / CELL).toInt(); val cy = (y / CELL).toInt()
        if (cx < 0 || cy < 0 || cx >= GW || cy >= GH) return -1
        return cy * GW + cx
    }

    override fun play(dt: Float, pads: Array<Pad>) {
        rt += dt
        stepNo++
        if (rt < 0.7f) return       // a moment to see where you start
        val speed = minOf(SPEED0 + (rt - 0.7f) * 7f, 430f)
        for (p in 0..1) {
            var left = false; var right = false
            for (t in pads[p].live) { if (lx(p, t.x) < W / 2) left = true else right = true }
            turning[p] = when { left && !right -> -1; right && !left -> 1; else -> 0 }
            ha[p] += turning[p] * TURN * dt
            val r = ha[p] * PI.toFloat() / 180f
            hx[p] += cos(r) * speed * dt; hy[p] += sin(r) * speed * dt
        }
        val crash = BooleanArray(2)
        for (p in 0..1) {
            if (hx[p] < RAIL || hx[p] > W - RAIL || hy[p] < RAIL || hy[p] > H - RAIL) { crash[p] = true; continue }
            // look a little ahead of the head
            val r = ha[p] * PI.toFloat() / 180f
            val c = cell(hx[p] + cos(r) * 6f, hy[p] + sin(r) * 6f)
            if (c >= 0) {
                val v = grid[c]
                if (v != 0) {
                    val owner = (v and 1)
                    val when_ = v shr 1
                    if (owner != p || stepNo - when_ > 14) crash[p] = true
                }
            }
        }
        // the heads meeting each other
        val ddx = hx[0] - hx[1]; val ddy = hy[0] - hy[1]
        if (ddx * ddx + ddy * ddy < 18f * 18f) { crash[0] = true; crash[1] = true }
        for (p in 0..1) {
            if (crash[p]) continue
            mark(p)
            val last = ln[p] - 1
            val ex = hx[p] - trX[p][last]; val ey = hy[p] - trY[p][last]
            if (ex * ex + ey * ey > 64f || turning[p] != 0 && ex * ex + ey * ey > 16f) addPoint(p)
        }
        if (crash[0] || crash[1]) {
            for (p in 0..1) if (crash[p]) { dead[p] = true; addFx(Fx.BURST, hx[p], hy[p], p, 0.9f) }
            sfx(Sfx.CRASH)
            for (p in 0..1) addPoint(p)
            when { crash[0] && crash[1] -> noPoint(); crash[0] -> point(1); else -> point(0) }
        }
    }

    private fun mark(p: Int) {
        // a band two cells wide around the head, stamped with who drew it and when
        val cx = (hx[p] / CELL).toInt(); val cy = (hy[p] / CELL).toInt()
        for (oy in -1..1) for (ox in -1..1) {
            val x = cx + ox; val y = cy + oy
            if (x < 0 || y < 0 || x >= GW || y >= GH) continue
            val k = y * GW + x
            if (grid[k] == 0) grid[k] = (stepNo shl 1) or p
        }
    }

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.09f)
            var y = RAIL + 50f
            while (y < H - RAIL) { var x = RAIL + 50f; while (x < W - RAIL) { g.circle(x, y, 2.4f); x += 60f }; y += 60f }
            g.color = Look.alpha(c, 0.85f); g.stroke = 7f
            g.roundOutline(RAIL, RAIL, W - RAIL, H - RAIL, 26f)
        }
    }

    override fun drawPieces(g: Gfx) {
        if (Look.theme.teamLines) { teamLines(g); return }
        // player 0 draws a solid line, player 1 a hollow one, both in the colour that reads on the ground beneath
        Look.inverse(g) { c, bg ->
            for (p in 0..1) {
                val n = ln[p]; if (n < 2) continue
                val xs = trX[p]; val ys = trY[p]
                if (p == 0) { g.color = c; g.stroke = 10f; g.poly(xs, ys, n, fill = false, closed = false) }
                else {
                    g.color = c; g.stroke = 13f; g.poly(xs, ys, n, fill = false, closed = false)
                    g.color = bg; g.stroke = 5f; g.poly(xs, ys, n, fill = false, closed = false)
                }
            }
        }
        for (p in 0..1) {
            val n = ln[p]
            if (n > 0) {
                // join the last point to the head
                Look.inverse(g) { c, bg ->
                    g.color = c; g.stroke = if (p == 0) 10f else 13f; g.line(trX[p][n - 1], trY[p][n - 1], hx[p], hy[p])
                    if (p == 1) { g.color = bg; g.stroke = 5f; g.line(trX[p][n - 1], trY[p][n - 1], hx[p], hy[p]) }
                }
            }
            if (!dead[p]) {
                val glow = 0.5f + 0.5f * sin(clock * 8f)
                g.color = Look.alpha(Look.SEAL, 0.25f + 0.2f * glow); g.circle(hx[p], hy[p], 22f)
                Look.stone(g, hx[p], hy[p], 14f, p)
            }
        }
        if (phase == Phase.PLAY && rt < 0.7f) for (p in 0..1) {
            val r = ha[p] * PI.toFloat() / 180f
            g.color = Look.SEAL; g.stroke = 4f
            Draw2.dashed(g, hx[p] + cos(r) * 30, hy[p] + sin(r) * 30, hx[p] + cos(r) * 110, hy[p] + sin(r) * 110, 12f, 10f)
        }
    }

    /** Each line in its player's colour with a dark edge, and the heads as small round characters. */
    private fun teamLines(g: Gfx) {
        for (p in 0..1) {
            val n = ln[p]; if (n < 1) continue
            val m = if (n < trX[p].size) { trX[p][n] = hx[p]; trY[p][n] = hy[p]; n + 1 } else n
            g.color = Look.INK; g.stroke = 16f; g.poly(trX[p], trY[p], m, fill = false, closed = false)
            g.color = Look.piece(p); g.stroke = 9f; g.poly(trX[p], trY[p], m, fill = false, closed = false)
        }
        for (p in 0..1) if (!dead[p]) {
            Look.stone(g, hx[p], hy[p], 17f, p)
        }
        if (phase == Phase.PLAY && rt < 0.7f) for (p in 0..1) {
            val r = ha[p] * PI.toFloat() / 180f
            g.color = Look.SEAL; g.stroke = 5f
            Draw2.dashed(g, hx[p] + cos(r) * 30, hy[p] + sin(r) * 30, hx[p] + cos(r) * 110, hy[p] + sin(r) * 110, 12f, 10f)
        }
    }

    override fun drawHud(g: Gfx, p: Int) {
        val fg = Look.fg(p)
        if (phase == Phase.PLAY && rt < 2.5f && score[0] + score[1] == 0) {
            g.color = Look.alpha(fg, 0.5f)
            g.text("Hold here to turn left", W / 4, H - 120f, 28f)
            g.text("Hold here to turn right", W * 3 / 4, H - 120f, 28f)
        }
        // the two sides of your control, marked faintly along your edge
        g.color = Look.alpha(fg, if (turning[p] == -1) 0.5f else 0.14f); g.stroke = 6f
        g.line(RAIL + 30, H - RAIL - 22, W / 2 - 30, H - RAIL - 22)
        g.color = Look.alpha(fg, if (turning[p] == 1) 0.5f else 0.14f)
        g.line(W / 2 + 30, H - RAIL - 22, W - RAIL - 30, H - RAIL - 22)
    }

    // the joining phone adds each head position to its own copy of the lines
    override fun save(o: SnapOut) {
        o.i(roundNo); o.f(rt)
        for (p in 0..1) { o.f(hx[p]); o.f(hy[p]); o.f(ha[p]); o.b(dead[p]); o.i(turning[p]) }
    }
    override fun load(i: SnapIn) {
        val r = i.i(); rt = i.f()
        if (r != roundNo) { roundNo = r; ln.fill(0) }
        for (p in 0..1) {
            hx[p] = i.f(); hy[p] = i.f(); ha[p] = i.f(); dead[p] = i.b(); turning[p] = i.i()
            val n = ln[p]
            if (n == 0) addPoint(p) else {
                val ex = hx[p] - trX[p][n - 1]; val ey = hy[p] - trY[p][n - 1]
                if (ex * ex + ey * ey > 30f) addPoint(p)
            }
        }
    }
}
