package com.umasankar.twain.core.games

import com.umasankar.twain.core.*
import kotlin.math.sin
import kotlin.random.Random

/**
 * The quick draw: both wait with a finger ready; when the red seal is stamped in the middle, the first tap wins.
 * Tap before it and the point goes the other way. From the third point on, a grey seal may come first to tempt.
 */
class Quick : Game() {
    override val kind get() = Games.QUICK
    override val target = 5
    override val pointPause = 2.0f

    var rt = 0f
    var fireAt = 2f
    var decoyAt = -1f
    var signaled = false
    /** The result: who won the round, who jumped early, and how quick the winner was. */
    var won = -1
    var foul = -1
    var reactMs = 0
    private val race = Race()
    private val rnd = Random(23)

    override fun newRound() {
        rt = 0f; signaled = false; won = -1; foul = -1; reactMs = 0; race.clear()
        fireAt = 1.7f + rnd.nextFloat() * 2.8f
        decoyAt = if (score[0] + score[1] >= 2 && rnd.nextFloat() < 0.35f && fireAt > 2.3f) 0.9f + rnd.nextFloat() * (fireAt - 1.6f) else -1f
    }

    override fun play(dt: Float, pads: Array<Pad>) {
        rt += dt
        if (!signaled && rt >= fireAt) { signaled = true; sfx(Sfx.SEAL) }
        for (p in 0..1) for (t in pads[p].freshDowns()) {
            t.used = true
            // the tap's own time on the round clock
            val at = rt - (clock - t.at).coerceAtLeast(0f)
            race.add(p, at, 0, rt)
            addFx(Fx.RIPPLE, t.x, t.y, p, 0.5f)
        }
        if (race.ready(rt, grace)) {
            val first = race.ordered().first()
            if (first.at < fireAt) { foul = first.p; sfx(Sfx.FOUL); point(1 - first.p) }
            else { won = first.p; reactMs = ((first.at - fireAt) * 1000).toInt().coerceAtLeast(1); point(first.p) }
        }
    }

    private fun decoyOn() = decoyAt >= 0 && rt >= decoyAt && rt < decoyAt + 0.6f && !signaled

    override fun drawField(g: Gfx) {
        Look.field(g)
        Look.inverse(g) { c, _ ->
            g.color = Look.alpha(c, 0.22f); g.stroke = 4f
            Draw2.dottedRing(g, W / 2, MID, 205f, 36, 0.45f)
            g.color = Look.alpha(c, 0.12f); g.stroke = 3f
            g.ring(W / 2, H - 470f, 230f); g.ring(W / 2, 470f, 230f)
            g.ring(W / 2, H - 470f, 150f); g.ring(W / 2, 470f, 150f)
        }
    }

    override fun drawPieces(g: Gfx) {
        if (phase == Phase.PLAY || phase == Phase.POINT) {
            // the stamp keeps settling while the point is shown
            val extra = if (phase == Phase.POINT) phaseT else 0f
            if (signaled && foul < 0) stamp(g, Look.SEAL, rt - fireAt + extra)
            else if (decoyOn()) stamp(g, Look.STONE, rt - decoyAt)
        }
    }

    /** A square seal pressed onto the table, with a mark of its own cut into it. */
    private fun stamp(g: Gfx, c: Int, since: Float) {
        val k = (since / 0.12f).coerceIn(0f, 1f)
        val s = 150f * (1.35f - 0.35f * k) * (1f + 0.04f * sin(since * 30f) * (1 - k))
        g.save(); g.translate(W / 2, MID); g.rotate(-7f)
        g.color = Look.alpha(Look.shadow(0.25f), k); g.round(-s + 8, -s + 12, s + 8, s + 12, s * 0.16f)
        g.color = Look.alpha(c, 0.4f + 0.6f * k); g.round(-s, -s, s, s, s * 0.16f)
        g.color = Look.alpha(if (c == Look.SEAL) Look.ON_SEAL else Look.PAPER, 0.92f * k); g.stroke = s * 0.085f
        g.roundOutline(-s * 0.8f, -s * 0.8f, s * 0.8f, s * 0.8f, s * 0.1f)
        // the sun clearing the horizon
        g.stroke = s * 0.1f
        g.arc(0f, s * 0.14f, s * 0.32f, 180f, 180f)
        g.line(-s * 0.52f, s * 0.14f, s * 0.52f, s * 0.14f)
        g.line(-s * 0.3f, s * 0.38f, s * 0.3f, s * 0.38f)
        g.restore()
    }

    override fun drawHud(g: Gfx, p: Int) {
        val fg = Look.fg(p)
        when (phase) {
            Phase.PLAY -> {
                if (!signaled) {
                    val a = 0.45f + 0.25f * sin(clock * 4f)
                    g.color = Look.alpha(fg, a); g.text("Wait for the red seal", W / 2, H - 470f, 40f)
                    g.color = Look.alpha(fg, 0.5f); g.text(if (decoyOn()) "Not that one" else "then tap", W / 2, H - 410f, 30f)
                } else { g.color = fg; g.text("Tap!", W / 2, H - 470f, 110f, Face.DISPLAY) }
            }
            Phase.POINT -> {
                g.color = fg
                when {
                    foul == p -> { g.text("Too soon", W / 2, H - 500f, 96f, Face.DISPLAY); g.color = Look.alpha(fg, 0.6f); g.text("The point goes across", W / 2, H - 400f, 34f) }
                    foul >= 0 -> { g.text("They jumped", W / 2, H - 500f, 96f, Face.DISPLAY); g.color = Look.alpha(fg, 0.6f); g.text("Your point", W / 2, H - 400f, 34f) }
                    won == p -> { g.text("${reactMs} ms", W / 2, H - 500f, 110f, Face.DISPLAY); g.color = Look.alpha(fg, 0.6f); g.text("You were first", W / 2, H - 400f, 34f) }
                    else -> { g.text("Just behind", W / 2, H - 500f, 96f, Face.DISPLAY); g.color = Look.alpha(fg, 0.6f); g.text("They took it in ${reactMs} ms", W / 2, H - 400f, 34f) }
                }
            }
            else -> {}
        }
    }

    override fun save(o: SnapOut) { o.ms(rt); o.ms(fireAt); o.ms(decoyAt); o.b(signaled); o.i(won); o.i(foul); o.i(reactMs) }
    override fun load(i: SnapIn) { rt = i.ms(); fireAt = i.ms(); decoyAt = i.ms(); signaled = i.b(); won = i.i(); foul = i.i(); reactMs = i.i() }
}
