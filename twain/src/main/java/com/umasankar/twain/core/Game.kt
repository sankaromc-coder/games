package com.umasankar.twain.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A short-lived mark on the table: a ripple where a finger landed, a burst where something broke. */
class Fx(val kind: Int, val x: Float, val y: Float, val p: Int, var age: Float, val life: Float) {
    companion object { const val RIPPLE = 0; const val BURST = 1; const val FLASH = 2; const val DUST = 3 }
}

/**
 * What every game in Twain shares: the table (1000 by 2000 units, player 0 at the bottom on paper, player 1 at the
 * top on ink), the match from "tap when ready" to the winner, scores, pausing, and the snapshot the host sends to
 * the other phone. A game fills in its round, its rules and its drawing.
 */
abstract class Game {
    companion object {
        const val W = 1000f
        const val H = 2000f
        const val MID = 1000f
        const val STEP = 1f / 120f
        const val COUNT_TIME = 2.4f
        const val HOLD_PAUSE = 0.7f
    }

    enum class Phase { READY, COUNT, PLAY, POINT, OVER }

    abstract val kind: Kind
    open val target = 5
    open val pointPause = 1.3f

    var phase = Phase.READY; private set
    var phaseT = 0f
    var clock = 0f
    val score = IntArray(2)
    /** Who took the last point: 0 or 1, 2 for nobody, -1 before the first. */
    var lastPoint = -1
    var winner = -1
    val ready = BooleanArray(2)
    var paused = false
    val pauseHold = FloatArray(2)
    /** Set when someone chose to leave; the shell takes it from here. */
    var exitAsked = false
    /** Extra wait before deciding who tapped first, when one player's taps come over Wi-Fi. */
    var grace = 0f

    /** Sounds made since the shell last looked. */
    val events = ArrayList<Sfx>()
    val fx = ArrayList<Fx>()
    /** On the joining phone: the game is only drawn from the host's snapshots, never stepped. */
    var mirror = false
    /** On the joining phone: its own fingers, so its own piece can be drawn under the finger at once. */
    var localPad: Pad? = null
    var localPlayer = 0

    fun start() {
        score.fill(0); winner = -1; lastPoint = -1; ready.fill(false); fx.clear(); paused = false
        newMatch(); newRound(); go(Phase.READY)
    }

    protected fun go(p: Phase) { phase = p; phaseT = 0f }

    open fun newMatch() {}
    abstract fun newRound()
    abstract fun play(dt: Float, pads: Array<Pad>)
    abstract fun drawField(g: Gfx)
    abstract fun drawPieces(g: Gfx)
    /** Extra writing for player [p], in that player's own frame (their side at the bottom). */
    open fun drawHud(g: Gfx, p: Int) {}
    open fun save(o: SnapOut) {}
    open fun load(i: SnapIn) {}

    fun sfx(s: Sfx) { if (!mirror) events.add(s) }
    fun addFx(kind: Int, x: Float, y: Float, p: Int, life: Float) { fx.add(Fx(kind, x, y, p, 0f, life)); if (fx.size > 40) fx.removeAt(0) }

    /** A point in the table turned to face player [p]: their side is always the bottom half. */
    fun lx(p: Int, x: Float) = if (p == 0) x else W - x
    fun ly(p: Int, y: Float) = if (p == 0) y else H - y

    // ------------------------------------------------------------------ the match
    fun step(dt: Float, pads: Array<Pad>) {
        clock += dt
        phaseT += dt
        val it = fx.iterator()
        while (it.hasNext()) { val f = it.next(); f.age += dt; if (f.age >= f.life) it.remove() }
        for (pd in pads) pd.advance(dt)

        // Holding the small pause mark beside the seam pauses; it is a hold so frantic tapping never trips it.
        for (p in 0..1) {
            var holding = false
            for (t in pads[p].active) {
                if (t.used && !t.pausing) continue
                // it has to start on the mark and stay still there, so a finger playing near it never pauses
                val onMark = near(lx(p, t.x0), ly(p, t.y0), PAUSE_X, PAUSE_Y, 48f) && near(t.x, t.y, t.x0, t.y0, 30f)
                if (onMark && phase != Phase.OVER && !paused) {
                    // a finger resting on the mark belongs to the pause, not to the game
                    t.pausing = true; t.used = true; holding = true
                    if (t.age >= HOLD_PAUSE) { t.pausing = false; paused = true; sfx(Sfx.SELECT) }
                } else t.pausing = false
            }
            pauseHold[p] = if (holding) minOf(1f, pauseHold[p] + dt / HOLD_PAUSE) else 0f
        }

        if (paused) {
            for (p in 0..1) for (t in pads[p].freshDowns()) {
                val x = lx(p, t.x); val y = ly(p, t.y)
                t.used = true
                if (Look.inRect(x, y, W / 2, MID + 560, 520f, 150f)) { paused = false; sfx(Sfx.SELECT) }
                else if (Look.inRect(x, y, W / 2, MID + 740, 520f, 130f)) { exitAsked = true; sfx(Sfx.SELECT) }
            }
            return
        }

        when (phase) {
            Phase.READY -> {
                for (p in 0..1) if (pads[p].freshDowns().isNotEmpty()) {
                    pads[p].freshDowns().forEach { it.used = true }
                    if (!ready[p]) { ready[p] = true; sfx(Sfx.SELECT) }
                }
                if (ready[0] && ready[1]) { go(Phase.COUNT); sfx(Sfx.TICK) }
            }
            Phase.COUNT -> {
                val before = ((phaseT - dt) / 0.8f).toInt(); val now = (phaseT / 0.8f).toInt()
                if (now != before && now < 3) sfx(Sfx.TICK)
                if (phaseT >= COUNT_TIME) { go(Phase.PLAY); sfx(Sfx.GO) }
            }
            Phase.PLAY -> play(dt, pads)
            Phase.POINT -> {
                if (phaseT >= pointPause) {
                    if (winner >= 0) { go(Phase.OVER); ready.fill(false); sfx(Sfx.WIN) }
                    else { newRound(); go(Phase.PLAY) }
                }
            }
            Phase.OVER -> {
                for (p in 0..1) for (t in pads[p].freshDowns()) {
                    t.used = true
                    if (phaseT < 0.8f) continue
                    val x = lx(p, t.x); val y = ly(p, t.y)
                    if (Look.inRect(x, y, W / 2, MID + 560, 520f, 150f)) { ready[p] = !ready[p]; sfx(Sfx.SELECT) }
                    else if (Look.inRect(x, y, W / 2, MID + 740, 520f, 130f)) { exitAsked = true; sfx(Sfx.SELECT) }
                }
                if (ready[0] && ready[1]) {
                    score.fill(0); winner = -1; lastPoint = -1; ready.fill(false); fx.clear()
                    newMatch(); newRound(); go(Phase.COUNT); sfx(Sfx.TICK)
                }
            }
        }
    }

    /** Player [p] takes the point. */
    fun point(p: Int) {
        if (phase != Phase.PLAY) return
        score[p]++
        lastPoint = p
        if (score[p] >= target) winner = p
        sfx(Sfx.GOAL)
        addFx(Fx.FLASH, W / 2, MID, p, 0.9f)
        go(Phase.POINT)
    }

    /** Nobody takes the point (both crashed, nobody answered). */
    fun noPoint() {
        if (phase != Phase.PLAY) return
        lastPoint = 2
        go(Phase.POINT)
    }

    private fun near(x: Float, y: Float, cx: Float, cy: Float, r: Float) = (x - cx) * (x - cx) + (y - cy) * (y - cy) <= r * r

    // ------------------------------------------------------------------ snapshot
    fun snapshot(ev: List<Sfx>): String {
        val o = SnapOut()
        o.i(phase.ordinal); o.ms(phaseT); o.ms(clock)
        o.i(score[0]); o.i(score[1]); o.b(ready[0]); o.b(ready[1]); o.i(winner); o.i(lastPoint); o.b(paused)
        o.f(pauseHold[0]); o.f(pauseHold[1])
        o.i(ev.size); for (e in ev) o.i(e.ordinal)
        o.i(fx.size); for (f in fx) { o.i(f.kind); o.f(f.x); o.f(f.y); o.i(f.p); o.f(f.age); o.f(f.life) }
        save(o)
        return o.toString()
    }

    /** Applies a host snapshot; returns the sounds it carried. */
    fun apply(line: String): List<Sfx> {
        val i = SnapIn(line)
        phase = Phase.entries.getOrElse(i.i()) { Phase.PLAY }; phaseT = i.ms(); clock = i.ms()
        score[0] = i.i(); score[1] = i.i(); ready[0] = i.b(); ready[1] = i.b(); winner = i.i(); lastPoint = i.i(); paused = i.b()
        pauseHold[0] = i.f(); pauseHold[1] = i.f()
        val ev = ArrayList<Sfx>()
        repeat(i.i().coerceIn(0, 64)) { Sfx.entries.getOrNull(i.i())?.let { ev.add(it) } }
        fx.clear()
        repeat(i.i().coerceIn(0, 64)) { fx.add(Fx(i.i(), i.f(), i.f(), i.i(), i.f(), i.f())) }
        load(i)
        return ev
    }

    // ------------------------------------------------------------------ drawing
    fun draw(g: Gfx) {
        drawTable(g)
        drawTop(g)
    }

    /** The still part: the screen round the board, then the board itself, kept inside its edge. */
    fun drawTable(g: Gfx) {
        Look.surround(g)
        g.save(); Look.inBoard(g); drawField(g); g.restore()
    }

    /** The moving part, kept inside the board, then the board's edge over it. */
    fun drawTop(g: Gfx) {
        g.save(); Look.inBoard(g); drawOver(g); g.restore()
        Look.boardEdge(g)
    }

    /** Everything above the table: pieces, marks, scores and the words for each player. */
    fun drawOver(g: Gfx) {
        drawFxUnder(g)
        drawPieces(g)
        drawFxOver(g)
        for (p in 0..1) {
            g.save()
            if (p == 1) { g.translate(W / 2, H / 2); g.rotate(180f); g.translate(-W / 2, -H / 2) }
            drawScore(g, p)
            drawHud(g, p)
            drawPauseMark(g, p)
            drawOverlay(g, p)
            g.restore()
        }
    }

    open val scoreX = W - 112f
    open val scoreY = MID + 132f

    protected open fun drawScore(g: Gfx, p: Int) {
        val fg = Look.fg(p)
        val pulse = if (phase == Phase.POINT && lastPoint == p) 1f + 0.25f * sin((phaseT.coerceAtMost(0.5f) / 0.5f) * PI.toFloat()) else 1f
        g.color = Look.alpha(fg, 0.92f)
        g.text(score[p].toString(), scoreX, scoreY, 104f * pulse, Face.DISPLAY)
        // pips: one per point needed
        val n = target
        val gap = 20f
        val x0 = scoreX - (n - 1) * gap / 2
        for (k in 0 until n) {
            val x = x0 + k * gap; val y = scoreY + 76f
            if (k < score[p]) { g.color = if (k == score[p] - 1 && phase == Phase.POINT && lastPoint == p) Look.SEAL else Look.alpha(fg, 0.85f); g.circle(x, y, 6f) }
            else { g.color = Look.alpha(fg, 0.3f); g.stroke = 2f; g.ring(x, y, 5f) }
        }
    }

    private val PAUSE_X = 96f
    private val PAUSE_Y = MID + 78f

    private fun drawPauseMark(g: Gfx, p: Int) {
        if (phase == Phase.OVER || paused) return
        val fg = Look.fg(p)
        g.color = Look.alpha(fg, 0.38f); g.stroke = 3f
        g.ring(PAUSE_X, PAUSE_Y, 26f)
        g.rect(PAUSE_X - 9f, PAUSE_Y - 10f, PAUSE_X - 4f, PAUSE_Y + 10f)
        g.rect(PAUSE_X + 4f, PAUSE_Y - 10f, PAUSE_X + 9f, PAUSE_Y + 10f)
        if (pauseHold[p] > 0f) { g.color = Look.SEAL; g.stroke = 5f; g.arc(PAUSE_X, PAUSE_Y, 26f, -90f, 360f * pauseHold[p]) }
    }

    protected fun veil(g: Gfx, p: Int, a: Float) {
        g.save(); g.clipPoly(Look.paperXs, Look.paperYs, Look.polyN)
        g.color = Look.alpha(Look.bg(p), a); g.rect(-4000f, MID - 200f, W + 4000f, H + 4000f)
        g.restore()
    }

    protected open fun drawOverlay(g: Gfx, p: Int) {
        val fg = Look.fg(p); val bg = Look.bg(p)
        if (paused) {
            veil(g, p, 0.86f)
            g.color = fg
            g.text("Paused", W / 2, MID + 330, 110f, Face.DISPLAY)
            Look.pill(g, W / 2, MID + 560, 480f, 130f, "Keep playing", fg, bg, true)
            Look.pill(g, W / 2, MID + 740, 480f, 110f, "Leave", fg, bg, false)
            return
        }
        when (phase) {
            Phase.READY -> {
                veil(g, p, 0.82f)
                g.color = fg
                g.text(kind.name, W / 2, MID + 300, 128f, Face.DISPLAY)
                g.color = Look.alpha(fg, 0.75f)
                Draw2.paragraph(g, kind.rule, W / 2, MID + 420, 720f, 40f)
                if (ready[p]) {
                    g.color = Look.alpha(fg, 0.65f)
                    g.text("Waiting for the other player", W / 2, MID + 640, 36f)
                    Look.stone(g, W / 2, MID + 740, 26f, p)
                } else {
                    val k = 0.5f + 0.5f * sin(clock * 3f)
                    Look.pill(g, W / 2, MID + 640, 480f, 130f, "Tap when ready", fg, bg, true)
                    g.color = Look.alpha(fg, 0.15f + 0.2f * k); g.stroke = 3f
                    g.roundOutline(W / 2 - 256f, MID + 640 - 81f, W / 2 + 256f, MID + 640 + 81f, 81f)
                }
            }
            Phase.COUNT -> {
                val n = 3 - (phaseT / 0.8f).toInt()
                if (n in 1..3) {
                    val f = (phaseT % 0.8f) / 0.8f
                    g.color = Look.alpha(fg, 1f - f * 0.7f)
                    g.text(n.toString(), W / 2, MID + 500, 250f * (1.15f - 0.25f * f), Face.DISPLAY)
                }
            }
            Phase.OVER -> {
                veil(g, p, 0.88f)
                g.color = fg
                val won = winner == p
                g.text(if (won) "You win" else "Good game", W / 2, MID + 250, 120f, Face.DISPLAY)
                g.color = Look.alpha(fg, 0.7f)
                g.text("${score[p]}  ·  ${score[1 - p]}", W / 2, MID + 380, 64f, Face.DISPLAY)
                if (won) { Look.seal(g, W / 2 - 250f, MID + 250, 16f); Look.seal(g, W / 2 + 250f, MID + 250, 16f) }
                if (ready[p]) {
                    Look.pill(g, W / 2, MID + 560, 480f, 130f, "Ready", fg, bg, false)
                    g.color = Look.alpha(fg, 0.6f); g.text("Waiting for the other player", W / 2, MID + 650, 30f)
                } else Look.pill(g, W / 2, MID + 560, 480f, 130f, "Play again", fg, bg, true)
                Look.pill(g, W / 2, MID + 740, 480f, 110f, "All games", fg, bg, false)
            }
            else -> {}
        }
    }

    private fun drawFxUnder(g: Gfx) {
        for (f in fx) {
            val k = f.age / f.life
            when (f.kind) {
                Fx.RIPPLE -> {
                    Look.inverse(g) { c, _ -> g.color = Look.alpha(c, 0.35f * (1 - k)); g.stroke = 4f; g.ring(f.x, f.y, 30f + 110f * k) }
                }
                Fx.DUST -> { Look.inverse(g) { c, _ -> g.color = Look.alpha(c, 0.25f * (1 - k)); g.circle(f.x, f.y, 6f + 6f * k) } }
                Fx.FLASH -> {
                    val a = (1 - k)
                    g.color = Look.alpha(Look.SEAL, 0.9f * a); g.stroke = 6f + 10f * a
                    val n = 40
                    var px = 0f; var py = Look.seamY(0f)
                    for (s in 1..n) { val x = W * s / n; val y = Look.seamY(x); g.line(px, py, x, y); px = x; py = y }
                }
            }
        }
    }

    private fun drawFxOver(g: Gfx) {
        for (f in fx) {
            if (f.kind != Fx.BURST) continue
            val k = f.age / f.life
            for (s in 0 until 10) {
                val a = s * 36f * PI.toFloat() / 180f + f.x * 0.01f
                val d = 20f + 120f * k
                g.color = Look.alpha(if (s % 2 == 0) Look.SEAL else Look.STONE, 1 - k)
                g.circle(f.x + cos(a) * d, f.y + sin(a) * d, 9f * (1 - k) + 2f)
            }
        }
    }
}

/**
 * Who tapped first, when it matters (the quick draw, the brain race). Each tap carries the game clock of the phone
 * it was made on, so a tap that crossed the Wi-Fi isn't punished for the trip; the call waits [Game.grace] for it.
 */
class Race {
    class Entry(val p: Int, val at: Float, val value: Int)
    val entries = ArrayList<Entry>()
    var firstSeen = -1f
    fun add(p: Int, at: Float, value: Int, now: Float) { if (firstSeen < 0) firstSeen = now; entries.add(Entry(p, at, value)) }
    fun ready(now: Float, grace: Float) = firstSeen >= 0 && now - firstSeen >= grace
    fun ordered(): List<Entry> = entries.sortedBy { it.at }
    fun clear() { entries.clear(); firstSeen = -1f }
}

/** A game on the menu: its name, what kind of game it is, one line on how to play, its emblem. */
class Kind(
    val id: Int,
    val name: String,
    val sort: String,
    val rule: String,
    val make: () -> Game,
    val icon: (g: Gfx, cx: Float, cy: Float, s: Float, fg: Int) -> Unit,
)
