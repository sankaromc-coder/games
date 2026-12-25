package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** Ring push: drag anywhere on your side to steer your stone; push the other stone out of the ring. */
class Sumo : Game() {
    override val kind get() = Games.SUMO
    override val target = 5

    companion object {
        const val CX = W / 2
        const val CY = MID
        const val RING = 400f
        const val SR = 84f
        const val STICK = 150f
        const val ACC = 2900f
        const val VMAX = 1500f
    }

    val x = FloatArray(2); val y = FloatArray(2)
    val vx = FloatArray(2); val vy = FloatArray(2)
    /** Each player's steering: where the finger went down and where it is now. */
    val jo = BooleanArray(2); val jx0 = FloatArray(2); val jy0 = FloatArray(2); val jx = FloatArray(2); val jy = FloatArray(2)
    private val grab = IntArray(2) { -1 }
    private var hitCool = 0f
    var outP = -1

    override fun newRound() {
        x[0] = CX; y[0] = CY + 210f; x[1] = CX; y[1] = CY - 210f
        vx.fill(0f); vy.fill(0f); jo.fill(false); grab.fill(-1); outP = -1
    }

    override fun play(dt: Float, pads: Array<Pad>) {
        hitCool -= dt
        for (p in 0..1) {
            val live = pads[p].live
            val t = live.firstOrNull { it.id == grab[p] } ?: live.firstOrNull()
            var ax = 0f; var ay = 0f
            if (t != null) {
                grab[p] = t.id; jo[p] = true; jx0[p] = t.x0; jy0[p] = t.y0; jx[p] = t.x; jy[p] = t.y
                var dx = t.x - t.x0; var dy = t.y - t.y0
                val d = sqrt(dx * dx + dy * dy)
                if (d > STICK) { dx *= STICK / d; dy *= STICK / d }
                if (d > 8f) { ax = dx / STICK * ACC; ay = dy / STICK * ACC }
            } else { grab[p] = -1; jo[p] = false }
            vx[p] += ax * dt; vy[p] += ay * dt
            val damp = exp(-1.5f * dt); vx[p] *= damp; vy[p] *= damp
            val s = sqrt(vx[p] * vx[p] + vy[p] * vy[p]); if (s > VMAX) { vx[p] *= VMAX / s; vy[p] *= VMAX / s }
            x[p] += vx[p] * dt; y[p] += vy[p] * dt
        }
        // the two stones meet
        val dx = x[1] - x[0]; val dy = y[1] - y[0]
        val d = sqrt(dx * dx + dy * dy)
        if (d < 2 * SR && d > 0.01f) {
            val nx = dx / d; val ny = dy / d
            val o = (2 * SR - d) / 2
            x[0] -= nx * o; y[0] -= ny * o; x[1] += nx * o; y[1] += ny * o
            val rel = (vx[1] - vx[0]) * nx + (vy[1] - vy[0]) * ny
            if (rel < 0) {
                val j = -(1 + 0.92f) * rel / 2
                vx[0] -= j * nx; vy[0] -= j * ny; vx[1] += j * nx; vy[1] += j * ny
                if (hitCool <= 0f) { sfx(if (-rel > 700f) Sfx.CLACK else Sfx.TOK); hitCool = 0.08f }
                if (-rel > 500f) addFx(Fx.RIPPLE, (x[0] + x[1]) / 2, (y[0] + y[1]) / 2, 0, 0.4f)
            }
        }
        val out0 = dist(0) > RING; val out1 = dist(1) > RING
        if (out0 && out1) { outP = 2; sfx(Sfx.WALL); noPoint() }
        else if (out0) { outP = 0; point(1) }
        else if (out1) { outP = 1; point(0) }
    }

    private fun dist(p: Int): Float { val dx = x[p] - CX; val dy = y[p] - CY; return sqrt(dx * dx + dy * dy) }

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.06f)
            g.circle(CX, CY, RING)
            g.color = Look.alpha(c, 0.9f); g.stroke = 10f
            g.ring(CX, CY, RING + 6f)
            // the straw bales of the ring edge
            g.color = Look.alpha(c, 0.4f); g.stroke = 16f
            Draw2.dottedRing(g, CX, CY, RING + 32f, 44, 0.62f)
            g.color = Look.alpha(c, 0.55f); g.stroke = 8f
            g.line(CX - 70, CY + 210 + SR + 22, CX + 70, CY + 210 + SR + 22)
            g.line(CX - 70, CY - 210 - SR - 22, CX + 70, CY - 210 - SR - 22)
        }
    }

    override fun drawPieces(g: Gfx) {
        for (p in 0..1) {
            val sink = if (phase == Phase.POINT && (outP == p || outP == 2)) (phaseT * 1.4f).coerceAtMost(0.5f) else 0f
            val rr = SR * (1f - sink * 0.3f)
            Look.stone(g, x[p], y[p], rr, p)
            val o = 1 - p
            var dx = x[o] - x[p]; var dy = y[o] - y[p]; val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1f); dx /= d; dy /= d
            val out = phase == Phase.POINT && (outP == p || outP == 2)
            Look.face(g, x[p], y[p], rr, dx, dy, if (out) 2 else if (jo[p]) 1 else 0)
        }
        // each player's steering mark, where their finger is
        for (p in 0..1) if (jo[p] && phase == Phase.PLAY) {
            val c = Look.fg(if (jy0[p] > MID) 0 else 1)
            g.color = Look.alpha(c, 0.22f); g.stroke = 4f
            g.ring(jx0[p], jy0[p], STICK)
            var dx = jx[p] - jx0[p]; var dy = jy[p] - jy0[p]
            val d = sqrt(dx * dx + dy * dy); if (d > STICK) { dx *= STICK / d; dy *= STICK / d }
            g.color = Look.alpha(c, 0.4f); g.circle(jx0[p] + dx, jy0[p] + dy, 34f)
            // a small arrow on the stone showing where it is being pushed
            if (d > 12f) {
                val a = kotlin.math.atan2(dy, dx)
                val r = SR * 0.55f
                g.color = Look.alpha(Look.fg(1 - p), 0.5f); g.stroke = 6f
                g.line(x[p] - cos(a) * r * 0.4f, y[p] - sin(a) * r * 0.4f, x[p] + cos(a) * r, y[p] + sin(a) * r)
                val b = (PI / 1.3).toFloat()
                g.line(x[p] + cos(a) * r, y[p] + sin(a) * r, x[p] + cos(a) * r + cos(a + b) * 22, y[p] + sin(a) * r + sin(a + b) * 22)
                g.line(x[p] + cos(a) * r, y[p] + sin(a) * r, x[p] + cos(a) * r + cos(a - b) * 22, y[p] + sin(a) * r + sin(a - b) * 22)
            }
        }
    }

    override val scoreY = MID + 600f

    override fun drawHud(g: Gfx, p: Int) {
        if (phase == Phase.PLAY && !jo[p] && clock % 5f < 3f) {
            g.color = Look.alpha(Look.fg(p), 0.5f)
            g.text("Put a finger down and drag", W / 2, H - 230f, 34f)
        }
    }

    override fun save(o: SnapOut) {
        for (p in 0..1) { o.f(x[p]); o.f(y[p]); o.b(jo[p]); o.f(jx0[p]); o.f(jy0[p]); o.f(jx[p]); o.f(jy[p]) }
        o.i(outP)
    }
    override fun load(i: SnapIn) {
        for (p in 0..1) { x[p] = i.f(); y[p] = i.f(); jo[p] = i.b(); jx0[p] = i.f(); jy0[p] = i.f(); jx[p] = i.f(); jy[p] = i.f() }
        outP = i.i()
    }
}
