package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Slot racing: two cars in their own lanes on one oval. Hold to go faster, ease off before the bends or the car
 * slides off and waits. First to three laps takes the race.
 */
class Laps : Game() {
    override val kind get() = Games.LAPS
    override val target = 3
    override val pointPause = 1.8f

    companion object {
        const val CX = W / 2
        const val R = 300f
        const val HL = 420f
        const val TOPC = MID - HL
        const val BOTC = MID + HL
        const val STRAIGHT = 2 * HL
        val ARC = (PI * R).toFloat()
        val LAP = 2 * STRAIGHT + 2 * ARC
        const val LANE = 46f
        const val TRACK = 190f
        const val LAPS = 3
        const val START_S = HL         // the start line crosses the right straight on the seam
        const val ACC = 950f
        const val BRAKE = 1300f
        const val VMAX = 1500f
        const val SAFE = 850f
        const val OFF_TIME = 1.1f
        const val LIGHTS = 1.5f
    }

    val dist = FloatArray(2); val v = FloatArray(2)
    val skid = FloatArray(2); val off = FloatArray(2)
    val revs = FloatArray(2)
    var rt = 0f
    private var skidCool = FloatArray(2)

    override fun newRound() { dist.fill(0f); v.fill(0f); skid.fill(0f); off.fill(0f); revs.fill(0f); rt = 0f }

    /** A point on the centre line [s] units from the bottom of the right straight, with its heading. */
    fun at(s0: Float, out: FloatArray) {
        var s = ((s0 % LAP) + LAP) % LAP
        if (s < STRAIGHT) { out[0] = CX + R; out[1] = BOTC - s; out[2] = -90f; out[3] = 0f; return }
        s -= STRAIGHT
        if (s < ARC) { val th = s / R; out[0] = CX + R * cos(th); out[1] = TOPC - R * sin(th); out[2] = -90f - th * 180f / PI.toFloat(); out[3] = 1f; return }
        s -= ARC
        if (s < STRAIGHT) { out[0] = CX - R; out[1] = TOPC + s; out[2] = 90f; out[3] = 0f; return }
        s -= STRAIGHT
        val th = (PI + s / R).toFloat()
        out[0] = CX + R * cos(th); out[1] = BOTC - R * sin(th); out[2] = -90f - th * 180f / PI.toFloat(); out[3] = 1f
    }

    private val tmp = FloatArray(4)
    private fun inBend(p: Int): Boolean { at(START_S + dist[p], tmp); return tmp[3] > 0.5f }

    override fun play(dt: Float, pads: Array<Pad>) {
        rt += dt
        for (p in 0..1) {
            skidCool[p] -= dt
            val h = pads[p].held
            revs[p] = if (h) minOf(1f, revs[p] + dt * 3f) else maxOf(0f, revs[p] - dt * 2f)
            if (rt < LIGHTS) continue
            if (off[p] > 0f) { off[p] -= dt; v[p] = 0f; continue }
            v[p] = if (h) minOf(VMAX, v[p] + ACC * dt) else maxOf(0f, v[p] - BRAKE * dt)
            if (inBend(p) && v[p] > SAFE) {
                skid[p] += dt * (1f + (v[p] - SAFE) / 300f)
                if (skidCool[p] <= 0f) { sfx(Sfx.SKID); skidCool[p] = 0.35f }
                if (skid[p] > 0.16f) { off[p] = OFF_TIME; skid[p] = 0f; sfx(Sfx.CRASH); at(START_S + dist[p], tmp); addFx(Fx.BURST, tmp[0], tmp[1], p, 0.7f) }
            } else skid[p] = maxOf(0f, skid[p] - dt * 0.8f)
            dist[p] += v[p] * dt
        }
        val done0 = dist[0] >= LAPS * LAP; val done1 = dist[1] >= LAPS * LAP
        if (done0 || done1) point(if (done0 && done1) (if (dist[0] >= dist[1]) 0 else 1) else if (done0) 0 else 1)
    }

    // ------------------------------------------------------------------ drawing
    private val trackXs = FloatArray(200); private val trackYs = FloatArray(200)
    private fun outline(offset: Float, n: Int) {
        for (k in 0 until n) {
            at(LAP * k / n, tmp)
            // positive offsets go outward, away from the infield
            val a = tmp[2] * PI.toFloat() / 180f
            trackXs[k] = tmp[0] + cos(a + PI.toFloat() / 2) * offset
            trackYs[k] = tmp[1] + sin(a + PI.toFloat() / 2) * offset
        }
    }

    override fun drawField(g: Gfx) {
        Look.field(g)
        val n = 160
        Look.inverse(g) { c, bg ->
            outline(0f, n)
            g.color = c; g.stroke = TRACK; g.poly(trackXs, trackYs, n, fill = false, closed = true)
            g.color = Look.alpha(bg, 0.55f); g.stroke = 3f
            outline(LANE, n); g.poly(trackXs, trackYs, n, fill = false, closed = true)
            outline(-LANE, n); g.poly(trackXs, trackYs, n, fill = false, closed = true)
            g.color = Look.alpha(bg, 0.18f); g.stroke = 2f
            outline(0f, n); g.poly(trackXs, trackYs, n, fill = false, closed = true)
            // a thin edge line inside and out
            g.color = Look.alpha(c, 0.5f); g.stroke = 3f
            outline(TRACK / 2 + 14f, n); g.poly(trackXs, trackYs, n, fill = false, closed = true)
            outline(-TRACK / 2 - 14f, n); g.poly(trackXs, trackYs, n, fill = false, closed = true)
        }
        // red and paper kerbs on the outside of both bends
        for (k in 0 until 24) {
            val s0 = STRAIGHT + ARC * k / 24; val s1 = STRAIGHT + ARC * (k + 0.5f) / 24
            kerb(g, s0, s1, if (k % 2 == 0) Look.SEAL else Look.PAPER)
            kerb(g, s0 + STRAIGHT + ARC, s1 + STRAIGHT + ARC, if (k % 2 == 0) Look.SEAL else Look.PAPER)
        }
        // the start line, chequered
        at(START_S, tmp)
        val sq = TRACK / 6
        for (row in 0 until 2) for (col in 0 until 6) {
            g.color = if ((row + col) % 2 == 0) Look.INK else Look.PAPER
            val x0 = CX + R - TRACK / 2 + col * sq
            g.rect(x0, MID - sq + row * sq, x0 + sq, MID + row * sq)
        }
    }

    private fun kerb(g: Gfx, s0: Float, s1: Float, c: Int) {
        at(s0, tmp); val a0 = tmp[2] * PI.toFloat() / 180f; val x0 = tmp[0] + cos(a0 + PI.toFloat() / 2) * (TRACK / 2 + 8); val y0 = tmp[1] + sin(a0 + PI.toFloat() / 2) * (TRACK / 2 + 8)
        at(s1, tmp); val a1 = tmp[2] * PI.toFloat() / 180f; val x1 = tmp[0] + cos(a1 + PI.toFloat() / 2) * (TRACK / 2 + 8); val y1 = tmp[1] + sin(a1 + PI.toFloat() / 2) * (TRACK / 2 + 8)
        g.color = c; g.stroke = 14f; g.line(x0, y0, x1, y1)
    }

    override fun drawPieces(g: Gfx) {
        // start lights in the middle of the infield
        if (phase == Phase.PLAY && rt < LIGHTS + 0.6f) {
            for (k in 0 until 3) {
                val on = rt >= k * (LIGHTS / 3)
                val go = rt >= LIGHTS
                val c = if (go) Look.PAPER else if (on) Look.SEAL else Look.STONE
                g.color = Look.alpha(0xFF000000.toInt(), 0.3f); g.circle(CX - 70f + k * 70f + 3, MID + 5, 24f)
                g.color = c; g.circle(CX - 70f + k * 70f, MID, 22f)
            }
        }
        for (p in 0..1) car(g, p)
    }

    private fun car(g: Gfx, p: Int) {
        at(START_S + dist[p], tmp)
        val a = tmp[2]
        val ar = a * PI.toFloat() / 180f
        // player 0 takes the outer lane, player 1 the inner one
        val lane = if (p == 0) LANE else -LANE
        val ox = cos(ar + PI.toFloat() / 2); val oy = sin(ar + PI.toFloat() / 2)
        var x = tmp[0] + ox * lane
        var y = tmp[1] + oy * lane
        var spin = 0f
        if (off[p] > 0f) {
            val k = off[p] / OFF_TIME
            val push = 70f * k
            x += ox * push; y += oy * push
            spin = 540f * (1 - k) * k * 2
        } else if (skid[p] > 0f) spin = sin(clock * 50f) * 9f * (skid[p] / 0.16f)
        val l = if (Look.lightFlip) -1f else 1f
        g.save(); g.translate(x + 4 * l, y + 7 * l); g.rotate(a + 90f + spin)
        g.color = Look.alpha(0xFF000000.toInt(), 0.28f); g.round(-23f, -39f, 23f, 39f, 14f)
        g.restore()
        g.save(); g.translate(x, y); g.rotate(a + 90f + spin)
        val body = if (p == 0) 0xFF141416.toInt() else 0xFFF3EEE4.toInt()
        val rim = if (p == 0) Look.alpha(Look.PAPER, 0.7f) else Look.alpha(Look.INK, 0.55f)
        g.color = body; g.round(-22f, -38f, 22f, 38f, 14f)
        g.color = rim; g.stroke = 3f; g.roundOutline(-22f, -38f, 22f, 38f, 14f)
        g.color = Look.SEAL; g.rect(-5f, -38f, 5f, 38f)
        g.color = if (p == 0) Look.alpha(Look.PAPER, 0.85f) else Look.alpha(Look.INK, 0.8f)
        g.round(-15f, -16f, 15f, -4f, 4f)
        g.restore()
    }

    override val scoreX = 112f
    override val scoreY = H - 250f

    override fun drawHud(g: Gfx, p: Int) {
        val fg = Look.fg(p)
        val lap = minOf(LAPS, (dist[p] / LAP).toInt() + 1)
        g.color = Look.alpha(fg, 0.8f)
        g.text("Lap $lap of $LAPS", W / 2, MID + 330f, 44f, Face.DISPLAY)
        // a speed bar along your own edge
        val sp = if (rt < LIGHTS) revs[p] * 0.4f else v[p] / VMAX
        val y = H - 90f
        g.color = Look.alpha(fg, 0.15f); g.round(120f, y - 10, W - 120f, y + 10, 10f)
        val safe = 120f + (W - 240f) * SAFE / VMAX
        g.color = if (v[p] > SAFE) Look.SEAL else Look.alpha(fg, 0.75f)
        g.round(120f, y - 10, 120f + (W - 240f) * sp.coerceIn(0f, 1f), y + 10, 10f)
        g.color = Look.alpha(fg, 0.6f); g.stroke = 3f; g.line(safe, y - 22, safe, y + 22)
        g.color = Look.alpha(fg, 0.45f); g.text("safe in the bends", safe, y - 44, 24f)
        if (off[p] > 0f) { g.color = Look.SEAL; g.text("Off the track", W / 2, MID + 420f, 46f, Face.DISPLAY) }
        else if (phase == Phase.PLAY && rt < LIGHTS) { g.color = Look.alpha(fg, 0.6f); g.text("Hold anywhere on your side to go", W / 2, MID + 420f, 32f) }
    }

    override fun save(o: SnapOut) { o.f(rt); for (p in 0..1) { o.f(dist[p]); o.f(v[p]); o.f(skid[p] * 100f); o.f(off[p]); o.f(revs[p]) } }
    override fun load(i: SnapIn) { rt = i.f(); for (p in 0..1) { dist[p] = i.f(); v[p] = i.f(); skid[p] = i.f() / 100f; off[p] = i.f(); revs[p] = i.f() } }
}
