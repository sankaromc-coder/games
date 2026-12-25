import com.umasankar.twain.core.Game
import com.umasankar.twain.core.Pad
import com.umasankar.twain.core.games.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Rough players for screenshots and tests: they press the table the way a person would, through the same pads,
 * so everything the games do with real fingers gets exercised.
 */
class Bots(private val g: Game, seed: Int = 3) {
    private val r = Random(seed)
    private val down = BooleanArray(2)
    private val tid = intArrayOf(100, 200)
    private var t = 0f
    private val hold = FloatArray(2)
    private val wait = FloatArray(2)
    private val ax = FloatArray(2); private val ay = FloatArray(2)

    private fun touch(p: Int, pad: Pad, x: Float, y: Float) {
        if (!down[p]) { tid[p]++; pad.down(tid[p], x, y, g.clock); down[p] = true } else pad.move(tid[p], x, y)
    }
    private fun lift(p: Int, pad: Pad) { if (down[p]) { pad.up(tid[p], pad.find(tid[p])?.x ?: 0f, pad.find(tid[p])?.y ?: 0f); down[p] = false } }
    private fun tap(p: Int, pad: Pad, x: Float, y: Float) { tid[p]++; pad.down(tid[p], x, y, g.clock); pad.up(tid[p], x, y) }
    private fun side(p: Int, x: Float, y: Float) = if (p == 0) floatArrayOf(x, y) else floatArrayOf(Game.W - x, Game.H - y)

    /** Feeds one step of input for both players. */
    fun drive(pads: Array<Pad>, dt: Float) {
        t += dt
        if (g.phase == Game.Phase.READY || g.phase == Game.Phase.OVER) {
            for (p in 0..1) if (!g.ready[p] && r.nextFloat() < 0.05f) { val s = side(p, 500f, 1640f); tap(p, pads[p], s[0], s[1]) }
            return
        }
        if (g.phase != Game.Phase.PLAY) { for (p in 0..1) lift(p, pads[p]); return }
        for (p in 0..1) when (g) {
            is Glide -> {
                val mine = if (p == 0) g.py >= Game.MID else g.py <= Game.MID
                if (mine) {
                    // get behind the puck, then drive through it towards the far goal
                    val gx = 500f + sin(t + p) * 120f; val gy = if (p == 0) 0f else Game.H
                    var dx = g.px - gx; var dy = g.py - gy; val d = maxOf(1f, kotlin.math.sqrt(dx * dx + dy * dy)); dx /= d; dy /= d
                    val behind = ((g.sx[p] - g.px) * dx + (g.sy[p] - g.py) * dy) > 40f
                    val k = if (behind) -30f else 150f
                    touch(p, pads[p], g.px + dx * k, g.py + dy * k)
                } else touch(p, pads[p], 500f + (g.px - 500f) * 0.5f, if (p == 0) Game.H - 300f else 300f)
            }
            is Rally -> touch(p, pads[p], g.bx + sin(t * 1.3f + p * 2) * 165f, if (p == 0) 1700f else 300f)
            is Quick -> if (g.signaled && g.rt - g.fireAt > 0.22f && r.nextFloat() < 0.05f) { val s = side(p, 500f, 1500f); tap(p, pads[p], s[0], s[1]) } else if (!g.signaled && r.nextFloat() < 0.0002f) { val s = side(p, 500f, 1500f); tap(p, pads[p], s[0], s[1]) }
            is Tug -> if (r.nextFloat() < 0.07f + p * 0.01f) { val s = side(p, 300f + r.nextFloat() * 400f, 1300f + r.nextFloat() * 500f); tap(p, pads[p], s[0], s[1]) }
            is Sumo -> {
                val o = 1 - p
                val dx = g.x[o] - g.x[p]; val dy = g.y[o] - g.y[p]
                val s = side(p, 500f, 1600f)
                if (!down[p]) { touch(p, pads[p], s[0], s[1]); ax[p] = s[0]; ay[p] = s[1] }
                val d = maxOf(1f, kotlin.math.sqrt(dx * dx + dy * dy))
                val sw = sin(t * 0.8f + p * 1.7f) * 0.9f
                touch(p, pads[p], ax[p] + (dx / d - dy / d * sw) * 120f, ay[p] + (dy / d + dx / d * sw) * 120f)
            }
            is Tanks -> {
                wait[p] -= dt
                if (wait[p] <= 0f) {
                    if (down[p]) { lift(p, pads[p]); wait[p] = 0.3f + r.nextFloat() * 0.8f }
                    else { val s = side(p, 500f, 1600f); touch(p, pads[p], s[0], s[1]); wait[p] = 0.2f + r.nextFloat() * 0.5f }
                }
            }
            is Trails -> {
                // steer gently towards the middle of the table, with some wandering
                val a = g.ha[p] * Math.PI.toFloat() / 180f
                val cx = 500f + sin(t * 0.7f + p * 3) * 250f - g.hx[p]; val cy = 1000f + cos(t * 0.5f + p) * 600f - g.hy[p]
                val cross = cos(a) * cy - sin(a) * cx
                if (abs(cross) > 60f) { val left = cross < 0; val lx = if (left) 250f else 750f; val s = side(p, lx, 1800f); lift(p, pads[p]); touch(p, pads[p], s[0], s[1]) } else lift(p, pads[p])
            }
            is Flick -> {
                wait[p] -= dt
                if (down[p]) {
                    hold[p] += dt
                    val k = p * 3 + (tid[p] % 3)
                    val dx = g.x[k] - g.x[Flick.BALL]; val dy = g.y[k] - g.y[Flick.BALL]
                    val d = maxOf(1f, kotlin.math.sqrt(dx * dx + dy * dy))
                    pads[p].move(tid[p], g.x[k] + dx / d * 200f * minOf(1f, hold[p] * 3), g.y[k] + dy / d * 200f * minOf(1f, hold[p] * 3))
                    if (hold[p] > 0.45f) { lift(p, pads[p]); wait[p] = 0.4f + r.nextFloat() }
                } else if (wait[p] <= 0f) {
                    tid[p]++; val k = p * 3 + (tid[p] % 3)
                    pads[p].down(tid[p], g.x[k] + 10f, g.y[k] + 10f, g.clock); down[p] = true; hold[p] = 0f
                }
            }
            is Laps -> {
                val s = Laps.START_S + g.dist[p]
                val tmp = FloatArray(4); g.at(s + 160f, tmp)
                val want = tmp[3] < 0.5f || g.v[p] < Laps.SAFE - 60f - p * 40f
                if (want) { val q = side(p, 500f, 1700f); touch(p, pads[p], q[0], q[1]) } else lift(p, pads[p])
            }
            is Sharp -> if (!g.locked[p] && g.qt > 1.2f + p * 0.3f && r.nextFloat() < 0.03f) {
                val yes = if (r.nextFloat() < 0.8f) g.q.truth else !g.q.truth
                val s = side(p, if (yes) Sharp.YES_X else Sharp.NO_X, Sharp.BY)
                tap(p, pads[p], s[0], s[1])
            }
            else -> {}
        }
    }
}
