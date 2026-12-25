package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Tank duel with one control each: your tank turns on its own; hold your side to drive straight, let go to fire.
 * Shells bounce off walls twice, and after a bounce they can hit their own tank.
 */
class Tanks : Game() {
    override val kind get() = Games.TANKS
    override val target = 5

    companion object {
        const val RAIL = 40f
        const val TR = 46f
        const val TURN = 165f
        const val DRIVE = 430f
        const val SHELL = 1000f
        const val SHR = 10f
        const val COOL = 0.5f
        /** The cover on the table, laid out the same for both sides (turned round about the centre). */
        val BLOCKS: List<FloatArray> = run {
            val half = listOf(floatArrayOf(150f, 640f, 390f, 690f), floatArrayOf(640f, 420f, 690f, 640f), floatArrayOf(150f, 1180f, 200f, 1360f))
            val all = ArrayList<FloatArray>()
            for (b in half) { all.add(b); all.add(floatArrayOf(W - b[2], H - b[3], W - b[0], H - b[1])) }
            all.add(floatArrayOf(450f, 950f, 550f, 1050f))
            all
        }
    }

    val tx = FloatArray(2); val ty = FloatArray(2); val ta = FloatArray(2)
    val held = BooleanArray(2); val alive = BooleanArray(2)
    private val cool = FloatArray(2)

    class Shell(var x: Float, var y: Float, var vx: Float, var vy: Float, val owner: Int, var bounces: Int, var life: Float)
    val shells = ArrayList<Shell>()
    private var dustT = 0f

    override fun newRound() {
        tx[0] = W / 2; ty[0] = H - 200f; ta[0] = -90f
        tx[1] = W / 2; ty[1] = 200f; ta[1] = 90f
        held.fill(false); alive.fill(true); cool.fill(0.6f); shells.clear()
    }

    override fun play(dt: Float, pads: Array<Pad>) {
        dustT -= dt
        for (p in 0..1) {
            cool[p] -= dt
            val h = pads[p].held
            if (h) {
                val r = ta[p] * PI.toFloat() / 180f
                tx[p] += cos(r) * DRIVE * dt; ty[p] += sin(r) * DRIVE * dt
                pushOut(p)
                if (dustT <= 0f) addFx(Fx.DUST, tx[p] - cos(r) * TR, ty[p] - sin(r) * TR, p, 0.7f)
            } else ta[p] = (ta[p] + TURN * dt) % 360f
            if (held[p] && !h && pads[p].freshUps().isNotEmpty() && cool[p] <= 0f && shells.count { it.owner == p } < 3) fire(p)
            held[p] = h
        }
        if (dustT <= 0f) dustT = 0.09f
        // tanks can't drive through each other
        val dx = tx[1] - tx[0]; val dy = ty[1] - ty[0]; val d = sqrt(dx * dx + dy * dy)
        if (d < 2 * TR && d > 0.01f) { val o = (2 * TR - d) / 2; tx[0] -= dx / d * o; ty[0] -= dy / d * o; tx[1] += dx / d * o; ty[1] += dy / d * o }

        val dead = BooleanArray(2)
        val it = shells.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.life += dt
            val ox = s.x; val oy = s.y
            s.x += s.vx * dt; s.y += s.vy * dt
            var bounced = false
            if (s.x < RAIL + SHR) { s.x = RAIL + SHR; s.vx = abs(s.vx); bounced = true }
            if (s.x > W - RAIL - SHR) { s.x = W - RAIL - SHR; s.vx = -abs(s.vx); bounced = true }
            if (s.y < RAIL + SHR) { s.y = RAIL + SHR; s.vy = abs(s.vy); bounced = true }
            if (s.y > H - RAIL - SHR) { s.y = H - RAIL - SHR; s.vy = -abs(s.vy); bounced = true }
            for (b in BLOCKS) if (s.x > b[0] - SHR && s.x < b[2] + SHR && s.y > b[1] - SHR && s.y < b[3] + SHR) {
                val wasX = ox <= b[0] - SHR || ox >= b[2] + SHR
                val wasY = oy <= b[1] - SHR || oy >= b[3] + SHR
                if (wasX) { s.vx = -s.vx; s.x = ox } else if (wasY) { s.vy = -s.vy; s.y = oy } else { s.vx = -s.vx; s.vy = -s.vy; s.x = ox; s.y = oy }
                bounced = true
            }
            if (bounced) { s.bounces++; sfx(Sfx.TOK) }
            if (s.bounces > 2 || s.life > 3.6f) { it.remove(); continue }
            for (p in 0..1) {
                if (p == s.owner && s.bounces == 0) continue
                val ex = s.x - tx[p]; val ey = s.y - ty[p]
                if (ex * ex + ey * ey < (TR + SHR) * (TR + SHR)) { dead[p] = true; it.remove(); break }
            }
        }
        if (dead[0] || dead[1]) {
            for (p in 0..1) if (dead[p]) { alive[p] = false; addFx(Fx.BURST, tx[p], ty[p], p, 0.9f) }
            sfx(Sfx.BOOM)
            when { dead[0] && dead[1] -> noPoint(); dead[0] -> point(1); else -> point(0) }
        }
    }

    private fun fire(p: Int) {
        val r = ta[p] * PI.toFloat() / 180f
        shells.add(Shell(tx[p] + cos(r) * (TR + 18), ty[p] + sin(r) * (TR + 18), cos(r) * SHELL, sin(r) * SHELL, p, 0, 0f))
        cool[p] = COOL
        sfx(Sfx.SHOT)
    }

    private fun pushOut(p: Int) {
        tx[p] = tx[p].coerceIn(RAIL + TR, W - RAIL - TR); ty[p] = ty[p].coerceIn(RAIL + TR, H - RAIL - TR)
        for (b in BLOCKS) {
            val cx = tx[p].coerceIn(b[0], b[2]); val cy = ty[p].coerceIn(b[1], b[3])
            val dx = tx[p] - cx; val dy = ty[p] - cy; val d2 = dx * dx + dy * dy
            if (d2 < TR * TR) {
                if (d2 < 0.01f) { ty[p] = if (ty[p] < (b[1] + b[3]) / 2) b[1] - TR else b[3] + TR; continue }
                val d = sqrt(d2); tx[p] = cx + dx / d * TR; ty[p] = cy + dy / d * TR
            }
        }
    }

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.06f); g.stroke = 2f
            var v = RAIL + 80f
            while (v < H - RAIL) { g.line(RAIL, v, W - RAIL, v); v += 80f }
            v = RAIL + 80f
            while (v < W - RAIL) { g.line(v, RAIL, v, H - RAIL); v += 80f }
            g.color = Look.alpha(c, 0.85f); g.stroke = 7f
            g.roundOutline(RAIL, RAIL, W - RAIL, H - RAIL, 30f)
        }
        val l = if (Look.lightFlip) -1f else 1f
        for (b in BLOCKS) { g.color = Look.alpha(0xFF000000.toInt(), 0.2f); g.round(b[0] + 6 * l, b[1] + 10 * l, b[2] + 6 * l, b[3] + 10 * l, 10f) }
        Look.inverse(g) { c, bg ->
            for (b in BLOCKS) {
                g.color = c; g.round(b[0], b[1], b[2], b[3], 10f)
                g.color = Look.alpha(bg, 0.25f); g.stroke = 3f; g.roundOutline(b[0] + 7, b[1] + 7, b[2] - 7, b[3] - 7, 6f)
            }
        }
    }

    override fun drawPieces(g: Gfx) {
        for (s in shells) {
            g.color = Look.alpha(Look.SEAL, 0.25f); g.circle(s.x - s.vx * 0.014f, s.y - s.vy * 0.014f, SHR * 0.8f)
            Look.seal(g, s.x, s.y, SHR, shadow = false)
        }
        for (p in 0..1) if (alive[p] || phase != Phase.POINT) tank(g, p)
    }

    private fun tank(g: Gfx, p: Int) {
        val l = if (Look.lightFlip) -1f else 1f
        g.save(); g.translate(tx[p], ty[p])
        g.color = Look.alpha(0xFF000000.toInt(), 0.22f); g.circle(5 * l, 9 * l, TR * 1.05f)
        g.rotate(ta[p])
        val body = if (p == 0) 0xFF17171A.toInt() else 0xFFEDE7DB.toInt()
        val tread = if (p == 0) 0xFF2E2E33.toInt() else 0xFFC9C1B2.toInt()
        val rim = if (p == 0) Look.alpha(Look.PAPER, 0.45f) else Look.alpha(Look.INK, 0.35f)
        g.color = tread; g.round(-TR * 0.95f, -TR * 0.92f, TR * 0.95f, -TR * 0.52f, 8f); g.round(-TR * 0.95f, TR * 0.52f, TR * 0.95f, TR * 0.92f, 8f)
        g.color = rim; g.stroke = 2f
        var k = -TR * 0.8f
        while (k < TR * 0.9f) { g.line(k, -TR * 0.9f, k, -TR * 0.55f); g.line(k, TR * 0.55f, k, TR * 0.9f); k += 13f }
        g.color = body; g.round(-TR * 0.78f, -TR * 0.6f, TR * 0.78f, TR * 0.6f, 12f)
        g.color = rim; g.stroke = 2.5f; g.roundOutline(-TR * 0.78f, -TR * 0.6f, TR * 0.78f, TR * 0.6f, 12f)
        // the barrel, with a red band
        g.color = body; g.round(0f, -8f, TR * 1.35f, 8f, 5f)
        g.color = rim; g.roundOutline(0f, -8f, TR * 1.35f, 8f, 5f)
        g.color = Look.SEAL; g.rect(TR * 1.12f, -8f, TR * 1.24f, 8f)
        g.restore()
        Look.stone(g, tx[p], ty[p], TR * 0.36f, p, shadow = false)
        // the coming turn, so you can time your hold
        if (phase == Phase.PLAY && !held[p]) {
            g.color = Look.alpha(Look.SEAL, 0.5f); g.stroke = 3f
            g.arc(tx[p], ty[p], TR + 22f, ta[p], 40f)
        }
    }

    override fun drawHud(g: Gfx, p: Int) {
        if (phase == Phase.PLAY && clock % 6f < 3f && score[0] + score[1] == 0) {
            g.color = Look.alpha(Look.fg(p), 0.5f)
            g.text("Hold to drive, let go to fire", W / 2 + 20f, MID + 200f, 32f)
        }
    }

    override fun save(o: SnapOut) {
        for (p in 0..1) { o.f(tx[p]); o.f(ty[p]); o.f(ta[p]); o.b(held[p]); o.b(alive[p]) }
        o.i(shells.size); for (s in shells) { o.f(s.x); o.f(s.y); o.f(s.vx); o.f(s.vy); o.i(s.owner) }
    }
    override fun load(i: SnapIn) {
        for (p in 0..1) { tx[p] = i.f(); ty[p] = i.f(); ta[p] = i.f(); held[p] = i.b(); alive[p] = i.b() }
        shells.clear(); repeat(i.i().coerceIn(0, 20)) { shells.add(Shell(i.f(), i.f(), i.f(), i.f(), i.i(), 0, 0f)) }
    }
}
