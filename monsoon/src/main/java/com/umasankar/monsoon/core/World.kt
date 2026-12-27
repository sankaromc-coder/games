package com.umasankar.monsoon.core

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sign
import kotlin.math.sin

/** What carries over between lives in one game: score, lives, the last checkpoint, secrets already found. */
class Session(var level: Int = 1) {
    var score = 0
    var lives = 3
    var fruit = 0
    var checkpoint = -1           // column of the last pole passed, or -1 for the start
    val taken = HashSet<Int>()    // secrets found (by spawn index), so they don't come back after a life is lost

    fun encode() = listOf(level, score, lives, fruit, checkpoint, taken.joinToString(".")).joinToString(",")

    companion object {
        fun decode(s: String?): Session? {
            if (s.isNullOrBlank()) return null
            val p = s.split(",")
            if (p.size < 6) return null
            return Session(p[0].toIntOrNull() ?: return null).apply {
                score = p[1].toIntOrNull() ?: 0
                lives = (p[2].toIntOrNull() ?: 3).coerceIn(1, 9)
                fruit = p[3].toIntOrNull() ?: 0
                checkpoint = p[4].toIntOrNull() ?: -1
                if (p[5].isNotEmpty()) p[5].split(".").mapNotNullTo(taken) { it.toIntOrNull() }
            }
        }
    }
}

/** Sounds and buzzes the world asks for. */
interface Feedback {
    fun sfx(s: Sfx)
    fun buzz(ms: Int)
}

private const val T = Level.T
private const val GRAV = 0.32f
private const val GRAV_HOLD = 0.17f
private const val MAX_FALL = 5.0f
private const val RUN = 1.7f
private const val ACC = 0.075f
private const val ACC_AIR = 0.06f
private const val TURN = 0.16f
private const val FRICTION = 0.11f
const val ENERGY_MAX = 80        // ten leaves of 8
private const val DRAIN = 42     // ticks per energy point

// ======================================================================= the things in a level

abstract class Thing(var x: Float, var y: Float) {
    /** x is the middle, y is the bottom (the feet). */
    open val bw = 12f
    open val bh = 12f
    var gone = false
    var active = false
    var t = 0
    val left get() = x - bw / 2
    val right get() = x + bw / 2
    val top get() = y - bh
    open fun tick(w: World) {}
    abstract fun draw(p: Pix, cam: Int, w: World)
    fun overlaps(o: Thing) = left < o.right && right > o.left && top < o.y && y > o.top
    fun overlaps(l: Float, tp: Float, r: Float, b: Float) = left < r && right > l && top < b && y > tp
}

/** Rides and power-ups. The first level has the kite; later ones can add more (a board, a parasol...). */
abstract class Ride {
    open val maxSpeed = RUN
    /** Lets the ride change gravity (the kite slows a fall while jump is held). */
    open fun gravity(h: Hero, g: Float, jumpHeld: Boolean): Float = g
    open fun maxFall(h: Hero, jumpHeld: Boolean) = MAX_FALL
    open fun tick(h: Hero) {}
    open fun gliding(h: Hero, jumpHeld: Boolean) = false
    abstract fun drawBehind(p: Pix, cam: Int, h: Hero, t: Int)
    /** A ride takes one hit for you, then it's gone. */
    open val shield = true
}

class Kite : Ride() {
    override val maxSpeed = 1.95f
    var kx = Float.NaN
    var ky = 0f
    private var glide = false

    override fun gliding(h: Hero, jumpHeld: Boolean) = !h.ground && jumpHeld && h.vy > 0.2f
    override fun gravity(h: Hero, g: Float, jumpHeld: Boolean) = if (gliding(h, jumpHeld)) 0.06f else g
    override fun maxFall(h: Hero, jumpHeld: Boolean) = if (gliding(h, jumpHeld)) 0.75f else MAX_FALL

    override fun tick(h: Hero) {
        glide = h.glide
        val tx = if (glide) h.x - h.face * 2 else h.x - h.face * 22
        val ty = if (glide) h.y - 60 else h.y - 52 + sin(h.t * 0.08f) * 3
        if (kx.isNaN()) { kx = tx; ky = ty }
        kx += (tx - kx) * 0.12f
        ky += (ty - ky) * 0.12f
    }

    override fun drawBehind(p: Pix, cam: Int, h: Hero, t: Int) {
        if (kx.isNaN()) return
        val x = kx.toInt() - cam
        val y = ky.toInt()
        val handX = h.x.toInt() - cam + if (glide) 0 else h.face * 3
        val handY = h.y.toInt() - if (glide) 36 else 20
        // the string sags a little
        val mx = (handX + x) / 2
        val my = (handY + y + 8) / 2 + if (glide) 0 else 3
        p.line(handX, handY, mx, my, STRING)
        p.line(mx, my, x, y + 8, STRING)
        p.draw("kite_tail", x - 8 + ((t / 8) and 1), y + 8)
        p.draw("kite", x - 8, y - 8)
    }

    companion object { val STRING = Pix.rgb(64, 44, 36) }
}

class Hero(x: Float, y: Float) : Thing(x, y) {
    enum class S { NORMAL, SWING, TRIP, DEAD, DROWN, CLEAR }
    override val bw = 10f
    override val bh = 26f
    var vx = 0f
    var vy = 0f
    var face = 1
    var ground = false
    var state = S.NORMAL
    var stateT = 0
    var coyote = 0
    var buffer = 0
    var hold = 0
    var cool = 0
    var throwT = 0
    var inv = 0
    var ride: Ride? = null
    var swing: Swing? = null
    var regrab = 0
    var glide = false
    var platform: Lily? = null
    var slide = 0f
    private var stepT = 0f
    var landT = 0

    override fun draw(p: Pix, cam: Int, w: World) {
        if (state == S.DROWN && stateT > 12) return
        if (inv > 0 && state != S.DEAD && (inv / 3) % 2 == 0) { ride?.drawBehind(p, cam, this, w.time); return }
        ride?.drawBehind(p, cam, this, w.time)
        val flip = face < 0
        val name = when (state) {
            S.DEAD -> "hero_jump"
            S.DROWN -> "hero_jump"
            S.TRIP -> "hero_trip"
            S.SWING -> "hero_hang"
            S.CLEAR -> if ((stateT / 20) % 2 == 0) "hero_idle" else "hero_blink"
            else -> when {
                glide -> "hero_glide"
                throwT > 0 -> if (ground) "hero_throw" else "hero_airthrow"
                !ground -> if (vy < 0) "hero_jump" else "hero_fall"
                abs(vx) > 0.15f -> arrayOf("hero_run1", "hero_run2", "hero_run3", "hero_run2")[(stepT / 6).toInt() and 3]
                (t % 180) in 170..175 -> "hero_blink"
                else -> "hero_idle"
            }
        }
        val f = p.atlas[name]
        val dx = x.toInt() - cam - 12
        val dy = y.toInt() - (f.h - 1)
        if (state == S.DEAD) p.draw(f, dx, dy - 4, flipX = flip, flipY = true)
        else p.draw(f, dx + if (flip) 0 else 0, dy, flipX = flip)
    }

    fun animate() {
        stepT += abs(vx) * 0.9f + if (abs(vx) > 0.15f) 0.25f else 0f
    }
}

class Seed(x: Float, y: Float, var vx: Float, var vy: Float) : Thing(x, y) {
    override val bw = 6f
    override val bh = 6f
    override fun tick(w: World) {
        t++
        x += vx; y += vy; vy += 0.035f
        if (t > 50 || w.level.solidPx(x, y - 3)) { gone = true; w.fx(Poof(x, y - 3, small = true)) }
    }
    override fun draw(p: Pix, cam: Int, w: World) {
        val sx = x.toInt() - cam
        val flip = vx < 0
        p.draw("seed_trail", if (flip) sx + 4 else sx - 12, y.toInt() - 5, flipX = flip)
        p.draw("seed", sx - 4, y.toInt() - 7)
    }
}

// ---------------------------------------------------------------- enemies

abstract class Foe(x: Float, y: Float) : Thing(x, y) {
    var hitT = 0
    open val points = 100
    open val hittable get() = true
    open val harmful get() = hitT == 0
    var vx = 0f
    var vy = 0f

    open fun hit(w: World) {
        if (hitT > 0) return
        hitT = 10
        w.freeze = 3
        w.fb.sfx(Sfx.POP)
        w.addScore(points, x, top)
    }

    protected fun dying(w: World): Boolean {
        if (hitT == 0) return false
        hitT--
        if (hitT == 0) { gone = true; w.fx(Poof(x, y - bh / 2)) }
        return true
    }
}

class Burr(x: Float, y: Float, val hops: Boolean) : Foe(x, y) {
    override val bw = 15f
    override val bh = 17f
    private var ground = false
    private var hopT = 50

    init { vx = -0.42f }

    override fun tick(w: World) {
        t++
        if (dying(w)) return
        vy = minOf(vy + GRAV, MAX_FALL)
        if (hops && ground) { if (--hopT <= 0) { vy = -3.4f; hopT = 70; ground = false } }
        val nx = x + vx
        val probe = if (vx < 0) nx - bw / 2 else nx + bw / 2
        if (w.level.solidPx(probe, y - 4) || w.level.solidPx(probe, y - bh + 2)) vx = -vx else x = nx
        val ny = y + vy
        val row = Math.floorDiv(ny.toInt(), T)
        if (vy >= 0 && (w.level.solidPx(x, ny) && y <= row * T + 0.01f)) { y = row * T.toFloat(); vy = 0f; ground = true }
        else { y = ny; ground = false }
        if (y > 260) gone = true
        if (w.level.water(Math.floorDiv(x.toInt(), T), Math.floorDiv((y - 4).toInt(), T)) && y > w.level.waterTop(Math.floorDiv(x.toInt(), T)) + 12) {
            gone = true; w.fx(Splash(x, w.level.waterTop(Math.floorDiv(x.toInt(), T)) + 8f))
        }
    }

    override fun draw(p: Pix, cam: Int, w: World) {
        val f = if (hitT > 0) "burr_hit" else if ((t / 10) % 2 == 0) "burr_a" else "burr_b"
        val fr = p.atlas[f]
        p.draw(fr, x.toInt() - cam - fr.w / 2, y.toInt() - fr.h + if (hitT > 0) 0 else 0, flipX = vx > 0,
            solid = if (hitT > 6 && hitT % 2 == 0) WHITE else 0)
    }
}

class Moth(x: Float, y: Float) : Foe(x, y) {
    override val bw = 16f
    override val bh = 10f
    override val points = 200
    private val baseY = y

    override fun tick(w: World) {
        t++
        if (dying(w)) { y += 1.5f; return }
        x -= 0.55f
        y = baseY + sin(t * 0.065f) * 14
    }

    override fun draw(p: Pix, cam: Int, w: World) {
        val up = (t / 7) % 2 == 0
        val fr = p.atlas[if (up) "moth_up" else "moth_down"]
        p.draw(fr, x.toInt() - cam - 12, y.toInt() - 12, solid = if (hitT > 6 && hitT % 2 == 0) WHITE else 0)
    }
}

class Crab(x: Float, private val surface: Float) : Foe(x, surface + 20) {
    override val bw = 16f
    override val bh = 8f
    override val points = 300
    private var wait = 40
    private var out = false
    override val hittable get() = out && y < surface + 10
    override val harmful get() = hitT == 0 && out && y < surface + 12

    override fun tick(w: World) {
        t++
        if (dying(w)) { y += 2f; return }
        if (!out) {
            if (--wait <= 0 && abs(w.hero.x - x) < 150) {
                out = true; vy = -5.3f; y = surface + 10
                w.fx(Splash(x, surface + 8))
                w.fb.sfx(Sfx.SPLASH)
            }
            return
        }
        vy += 0.16f
        y += vy
        if (vy > 0 && y > surface + 14) { out = false; wait = 70 + (t % 3) * 15; y = surface + 20; w.fx(Splash(x, surface + 8)) }
    }

    override fun draw(p: Pix, cam: Int, w: World) {
        if (!out && hitT == 0) {
            // eye stalks peep above the water now and then
            if ((t / 30) % 3 != 0) { p.dot(x.toInt() - cam - 4, surface.toInt() + 6, WHITE); p.dot(x.toInt() - cam + 4, surface.toInt() + 6, WHITE) }
            return
        }
        val fr = p.atlas[if (vy < 0) "crab_b" else "crab_a"]
        p.draw(fr, x.toInt() - cam - 10, y.toInt() - 10, solid = if (hitT > 6 && hitT % 2 == 0) WHITE else 0)
    }
}

class Rock(x: Float, y: Float) : Thing(x, y) {
    override val bw = 10f
    override val bh = 8f
    var cool = 0
    override fun tick(w: World) { if (cool > 0) cool-- }
    override fun draw(p: Pix, cam: Int, w: World) = p.draw("rock", x.toInt() - cam - 8, y.toInt() - 11)
}

class Thorns(x: Float, y: Float) : Foe(x, y) {
    override val bw = 10f
    override val bh = 9f
    override val hittable get() = false
    override fun draw(p: Pix, cam: Int, w: World) = p.draw("thorns", x.toInt() - cam - 8, y.toInt() - 12)
}

// ---------------------------------------------------------------- pickups and props

class Fruit(x: Float, y: Float, val kind: Char, var vx: Float = 0f, var vy: Float = 0f, val secret: Int = -1) : Thing(x, y) {
    override val bw = 12f
    override val bh = 14f
    private var flying = vx != 0f || vy != 0f
    private val phase = (x * 0.7f).toInt()
    private var settle = 0

    override fun tick(w: World) {
        t++
        if (settle > 0) settle--
        if (!flying) return
        vy = minOf(vy + 0.22f, 4f)
        val nx = x + vx
        if (!w.level.solidPx(nx + sign(vx) * 6, y - 6)) x = nx else vx = -vx * 0.5f
        val ny = y + vy
        val row = Math.floorDiv(ny.toInt(), T)
        if (vy > 0 && w.level.solidPx(x, ny)) { y = row * T.toFloat(); vy = -vy * 0.3f; vx *= 0.6f; if (abs(vy) < 0.6f) { flying = false; vy = 0f } }
        else y = ny
        if (y > 240) gone = true
    }

    val bob get() = if (flying) 0 else (sin((t + phase) * 0.08f) * 1.5f).toInt()

    override fun draw(p: Pix, cam: Int, w: World) {
        val name = when (kind) { 'o' -> "mango"; 'l' -> "lychee"; else -> "mango_gold" }
        val f = p.atlas[name]
        p.draw(f, x.toInt() - cam - f.w / 2, y.toInt() - f.h + bob)
        if (kind == 'G' && (t / 6) % 4 == 0) p.draw("spark_s", x.toInt() - cam + 4, y.toInt() - f.h - 2)
    }
}

class KitePickup(x: Float, y: Float) : Thing(x, y) {
    override val bw = 14f
    override val bh = 16f
    override fun tick(w: World) { t++ }
    override fun draw(p: Pix, cam: Int, w: World) {
        val b = (sin(t * 0.06f) * 2).toInt()
        p.draw("kite_tail", x.toInt() - cam - 16 + ((t / 10) and 1), y.toInt() - 4 + b)
        p.draw("kite", x.toInt() - cam - 8, y.toInt() - 17 + b)
        if ((t / 8) % 5 == 0) p.draw("spark", x.toInt() - cam + 6, y.toInt() - 22 + b)
    }
}

class Lily(x: Float, val surface: Float) : Thing(x, surface + 10) {
    override val bw = 16f
    override val bh = 4f
    var load = 0f
    override fun tick(w: World) {
        t++
        val target = if (w.hero.platform === this) 2f else 0f
        load += (target - load) * 0.2f
        y = surface + 10 + sin(t * 0.05f + x) * 0.8f + load
    }
    override fun draw(p: Pix, cam: Int, w: World) = p.draw("lily", x.toInt() - cam - 8, y.toInt() - 2)
}

class Pole(x: Float, y: Float, val col: Int) : Thing(x, y) {
    var raised = false
    var raise = 0f
    override fun tick(w: World) {
        if (!raised && w.hero.x > x - 4 && w.hero.state == Hero.S.NORMAL) {
            raised = true
            w.checkpoint(col)
        }
        if (raised && raise < 1f) raise = minOf(1f, raise + 0.04f)
    }
    override fun draw(p: Pix, cam: Int, w: World) {
        val sx = x.toInt() - cam - 3
        val base = y.toInt()
        for (k in 1..3) p.draw("pole_seg", sx, base - k * 16)
        p.draw("pole_top", sx, base - 52)
        val py = base - 22 - (raise * 26).toInt()
        val wave = if (raised) (w.time / 8) % 2 else 0
        p.draw("pennant", sx + 6, py - wave)
    }
}

class Gate(x: Float, y: Float) : Thing(x, y) {
    var rung = 0
    val center get() = x + 32
    override fun draw(p: Pix, cam: Int, w: World) {
        val sx = x.toInt() - cam
        val base = y.toInt()
        for (k in 0 until 4) {
            val n = if (k == 3) "t_stone_top" else "t_stone"
            p.draw(n, sx, base - 16 * (k + 1))
            p.draw(n, sx + 48, base - 16 * (k + 1))
        }
        val lt = base - 64 - 11
        p.draw("lintel", sx, lt)
        val swingX = if (rung > 0) (sin(rung * 0.25f) * rung / 14f).toInt() else 0
        p.line(sx + 32, lt + 10, sx + 32 + swingX / 2, lt + 15, Kite.STRING)
        p.draw("bell", sx + 25 + swingX, lt + 14)
    }
    override fun tick(w: World) { if (rung > 0) rung-- }
}

/** A long aerial root hanging from the canopy; jump into its leafy end to grab it and swing. */
class Swing(val ax: Float, val ay: Float, val len: Float) : Thing(ax, ay + len) {
    var theta = 0f
    var omega = 0f
    var held = false
    val tipX get() = ax + len * sin(theta)
    val tipY get() = ay + len * cos(theta)

    override fun tick(w: World) {
        if (!held) {
            omega += -(0.24f / len) * sin(theta)
            omega *= 0.985f
            theta += omega
        }
    }

    fun step(dir: Int) {
        omega += -(0.24f / len) * sin(theta)
        if (dir != 0 && (sign(omega).toInt() == dir || abs(omega) < 0.002f)) omega += dir * 0.00045f
        omega *= 0.9985f
        theta = (theta + omega).coerceIn(-1.05f, 1.05f)
        if (abs(theta) >= 1.05f) omega *= -0.3f
    }

    override fun draw(p: Pix, cam: Int, w: World) {
        val n = (len / 8).toInt()
        val sn = sin(theta); val cs = cos(theta)
        for (k in 0 until n) {
            val d = k * 8f
            p.draw("root_seg", (ax + d * sn).toInt() - cam - 2, (ay + d * cs).toInt())
        }
        p.draw("swing_loop", tipX.toInt() - cam - 3, tipY.toInt() - 3)
        p.draw("swing_tuft", tipX.toInt() - cam - 4, tipY.toInt() - 6)
    }
}

class Trunk(val col: Int, val groundY: Int, val knotRow: Int, val secret: Int) {
    var open = false
    val x0 get() = col * T
    val knotX get() = x0 + 12
    val knotY get() = knotRow * T + 4
}

// ---------------------------------------------------------------- effects

abstract class Effect(x: Float, y: Float) : Thing(x, y)

class Poof(x: Float, y: Float, val small: Boolean = false) : Effect(x, y) {
    override fun tick(w: World) { if (++t >= (if (small) 9 else 15)) gone = true }
    override fun draw(p: Pix, cam: Int, w: World) {
        val k = if (small) minOf(2, t / 3) else minOf(4, t / 3)
        p.draw("pop_$k", x.toInt() - cam - 10, y.toInt() - 10)
    }
}

class Splash(x: Float, y: Float) : Effect(x, y) {
    override fun tick(w: World) { if (++t >= 18) gone = true }
    override fun draw(p: Pix, cam: Int, w: World) = p.draw("splash_${minOf(2, t / 6)}", x.toInt() - cam - 8, y.toInt() - 10)
}

class Dust(x: Float, y: Float, val flip: Boolean) : Effect(x, y) {
    override fun tick(w: World) { if (++t >= 12) gone = true }
    override fun draw(p: Pix, cam: Int, w: World) = p.draw("dust_${minOf(1, t / 6)}", x.toInt() - cam - 4, y.toInt() - 6 - t / 6, flipX = flip)
}

class Points(x: Float, y: Float, val text: String) : Effect(x, y) {
    override fun tick(w: World) { if (++t >= 42) gone = true; if (t < 24) y -= 0.5f }
    override fun draw(p: Pix, cam: Int, w: World) {
        if (t > 30 && t % 2 == 0) return
        Font.center(p, text, x.toInt() - cam, y.toInt() - 8, WHITE, INK)
    }
}

class FlyingKite(x: Float, y: Float) : Effect(x, y) {
    override fun tick(w: World) { t++; x -= 0.6f; y -= 1.4f; if (y < -40) gone = true }
    override fun draw(p: Pix, cam: Int, w: World) {
        p.draw("kite_tail", x.toInt() - cam - 8 + ((t / 5) and 1), y.toInt() + 8)
        p.draw("kite", x.toInt() - cam - 8, y.toInt() - 8)
    }
}

val WHITE = Pix.rgb(255, 255, 255)
val INK = Pix.rgb(24, 20, 32)

// ======================================================================= the world

class World(val level: Level, val session: Session, val fb: Feedback, var pw: Int) {
    enum class Result { PLAYING, DIED, CLEARED }

    var result = Result.PLAYING
    var time = 0
    var freeze = 0
    var cam = 0f
    var energy = ENERGY_MAX
    private var drainT = 0
    private var lowT = 0
    val hero: Hero
    val things = ArrayList<Thing>()
    private val pending = ArrayList<Thing>()
    val effects = ArrayList<Thing>()
    val seeds = ArrayList<Seed>()
    val trunks = ArrayList<Trunk>()
    val swings = ArrayList<Swing>()
    val plants = ArrayList<Spawn>()
    val near = ArrayList<Spawn>()
    private val roots = ArrayList<IntArray>()   // decorative hanging roots: x, length
    var gate: Gate? = null
    var clearT = 0
    var bonus = 0
    var deathT = 0
    /** Why the last life ended (for tests and the preview). */
    var cause = ""

    init {
        val startCol = if (session.checkpoint >= 0) session.checkpoint else level.spawns.firstOrNull { it.kind == '@' }?.col ?: 2
        val startX = startCol * T + 8f
        hero = Hero(startX, (level.groundTop(startCol).takeIf { it > 0 } ?: 176).toFloat())
        cam = maxOf(0f, startX - pw * 0.36f)
        for ((i, s) in level.spawns.withIndex()) spawn(i, s, startCol)
        for (k in session.taken) if (k >= 100000) level.setTile((k - 100000) / 100, k % 100, 'h')
        // decorative roots: a few per screen, never over a swing root
        val swingCols = level.spawns.filter { it.kind == 'S' }.map { it.col }
        var c = 3
        while (c < level.cols) {
            val h = hash(c)
            if (swingCols.none { abs(it - c) <= 1 }) roots += intArrayOf(c * T + (h % 12), 14 + (h / 13) % 46)
            c += 2 + h % 4
        }
    }

    private fun hash(c: Int): Int { var x = c * 374761393 + 668265263; x = (x xor (x ushr 13)) * 1274126177; return (x xor (x ushr 16)) and 0x7FFFFFFF }

    private fun spawn(i: Int, s: Spawn, startCol: Int) {
        val x = s.col * T + 8f
        val ground = (s.row + 1) * T.toFloat()
        // only things ahead of the restart point come back
        val ahead = s.col > startCol + 2
        when (s.kind) {
            'b' -> if (ahead) things += Burr(x, ground, hops = false)
            'B' -> if (ahead) things += Burr(x, ground, hops = true)
            'm' -> if (ahead) things += Moth(x, s.row * T + 10f)
            'c' -> if (ahead) things += Crab(x, level.waterTop(s.col).toFloat())
            'r' -> things += Rock(x, ground)
            'n' -> things += Thorns(x, ground)
            'o', 'l' -> if (s.col > startCol) things += Fruit(x, ground, s.kind)
            'K' -> if (ahead) things += KitePickup(x, ground)
            'L' -> things += Lily(x, level.waterTop(s.col).toFloat())
            'P' -> things += Pole(x, ground, s.col).also { if (session.checkpoint >= s.col) { it.raised = true; it.raise = 1f } }
            'G' -> things += Gate(s.col * T.toFloat(), ground).also { gate = it }
            'S' -> { val sw = Swing(x, 22f, s.row * T + 8f - 22f); swings += sw; things += sw }
            'T' -> {
                val knot = level.spawns.withIndex().firstOrNull { (_, k) -> k.kind == 'H' && (k.col == s.col || k.col == s.col + 1) }
                trunks += Trunk(s.col, level.groundTop(s.col), knot?.value?.row ?: -1, knot?.index ?: -1).also { if (it.secret in session.taken) it.open = true }
            }
            'f', '*' -> plants += s
            'v' -> near += s
        }
    }

    fun fx(e: Thing) { effects += e }
    fun add(t: Thing) { pending += t }

    fun addScore(n: Int, x: Float, y: Float) {
        session.score += n
        fx(Points(x, y, n.toString()))
    }

    fun checkpoint(col: Int) {
        session.checkpoint = col
        energy = ENERGY_MAX
        fb.sfx(Sfx.CHECK)
    }

    // ------------------------------------------------------------------ tick

    fun tick(input: Input) {
        time++
        if (freeze > 0) { freeze--; return }
        val h = hero
        h.t++
        when (h.state) {
            Hero.S.DEAD -> { deathT++; h.vy = minOf(h.vy + 0.2f, 6f); h.y += h.vy; if (deathT > 110) result = Result.DIED; tickEffects(); return }
            Hero.S.DROWN -> { deathT++; h.stateT++; h.y += 0.6f; if (deathT > 80) result = Result.DIED; tickEffects(); return }
            Hero.S.CLEAR -> { tickClear(); tickEffects(); return }
            else -> {}
        }
        if (h.inv > 0) h.inv--
        if (h.cool > 0) h.cool--
        if (h.throwT > 0) h.throwT--
        if (h.regrab > 0) h.regrab--
        if (h.landT > 0) h.landT--

        val dir = (if (input.isDown(Btn.RIGHT)) 1 else 0) - (if (input.isDown(Btn.LEFT)) 1 else 0)
        val jumpHeld = input.isDown(Btn.JUMP)
        if (input.pressed(Btn.JUMP)) h.buffer = 7

        when (h.state) {
            Hero.S.SWING -> swingTick(h, dir)
            Hero.S.TRIP -> { if (++h.stateT > 28) { h.state = Hero.S.NORMAL }; move(h, 0, false) }
            else -> move(h, dir, jumpHeld)
        }
        if (input.pressed(Btn.THROW)) throwSeed(h)
        h.ride?.tick(h)
        h.animate()

        // energy runs down as you go; fruit fills it
        if (++drainT >= DRAIN) { drainT = 0; energy-- }
        if (energy <= 16 && ++lowT >= 50) { lowT = 0; fb.sfx(Sfx.LOW) }
        if (energy <= 0) { cause = "tired"; die(h, tired = true); return }

        // camera only moves forward
        val target = h.x - pw * 0.36f
        val maxCam = (level.widthPx - pw).toFloat()
        if (target > cam) cam = minOf(maxCam, cam + maxOf(0.5f, (target - cam) * 0.25f).coerceAtMost(target - cam))
        cam = cam.coerceIn(0f, maxOf(0f, maxCam))

        // wake things as they come into view
        val edge = cam + pw + 32
        for (t in things) if (!t.active && t.x - 24 < edge) t.active = true
        for (t in things) if (t.active) t.tick(this)
        for (s in seeds) s.tick(this)
        tickEffects()
        things.addAll(pending); pending.clear()

        interact(h)
        things.removeAll { it.gone || (it is Foe && it.x < cam - 64) }
        seeds.removeAll { it.gone }

        if (h.y > 250) { cause = "fell"; die(h) }
    }

    private fun tickEffects() {
        for (e in effects) e.tick(this)
        effects.removeAll { it.gone }
    }

    private fun move(h: Hero, dir: Int, jumpHeld: Boolean) {
        val ride = h.ride
        val maxs = ride?.maxSpeed ?: RUN
        if (h.state == Hero.S.TRIP) {
            h.vx *= 0.9f
        } else if (dir != 0) {
            if (h.vx != 0f && sign(h.vx).toInt() != dir && h.ground) {
                h.vx += dir * TURN
                if (h.t % 6 == 0) fx(Dust(h.x - dir * 4, h.y, dir > 0))
            } else if (abs(h.vx) < maxs || sign(h.vx).toInt() != dir) {
                h.vx = (h.vx + dir * if (h.ground) ACC else ACC_AIR).coerceIn(-maxs, maxs)
            }
            // a fling from a swing keeps its extra speed for a while in the air
            if (abs(h.vx) > maxs) h.vx -= sign(h.vx) * if (h.ground) 0.08f else 0.012f
            h.face = dir
        } else {
            val f = if (h.ground) FRICTION else 0.015f
            h.vx = if (abs(h.vx) <= f) 0f else h.vx - sign(h.vx) * f
        }

        // jump: a short grace after leaving a ledge, and a press just before landing still counts
        if (h.ground) h.coyote = 6 else if (h.coyote > 0) h.coyote--
        if (h.buffer > 0 && h.coyote > 0 && h.state == Hero.S.NORMAL) {
            h.vy = -(4.0f + abs(h.vx) * 0.15f)
            h.ground = false; h.coyote = 0; h.buffer = 0; h.hold = 16
            h.platform = null
            fb.sfx(Sfx.JUMP)
        }
        if (h.buffer > 0) h.buffer--

        var g = if (h.vy < 0 && jumpHeld && h.hold > 0) { h.hold--; GRAV_HOLD } else { h.hold = 0; GRAV }
        if (ride != null) g = ride.gravity(h, g, jumpHeld)
        h.glide = ride?.gliding(h, jumpHeld) ?: false
        h.vy = minOf(h.vy + g, ride?.maxFall(h, jumpHeld) ?: MAX_FALL)

        collideX(h)
        val was = h.ground
        collideY(h)
        if (h.ground && !was && h.landT == 0) { fx(Dust(h.x - 5, h.y, false)); fx(Dust(h.x + 5, h.y, true)); fb.sfx(Sfx.LAND); h.landT = 10 }

        // grab a swing root
        if (!h.ground && h.regrab == 0) {
            for (s in swings) {
                // catch the root anywhere along its lower part, not only the leafy end
                val handY = h.y - 36
                if (handY < s.tipY - 44 || handY > s.tipY + 8) continue
                val rootX = s.ax + (handY - s.ay) * (sin(s.theta) / cos(s.theta))
                if (abs(h.x - rootX) < 12f) {
                    h.slide = (s.tipY + 36 - h.y).coerceAtLeast(0f)
                    h.state = Hero.S.SWING; h.swing = s; s.held = true
                    s.omega += (h.vx / s.len) * 0.9f
                    h.vx = 0f; h.vy = 0f; h.glide = false
                    fb.sfx(Sfx.GRAB)
                    break
                }
            }
        }
    }

    private fun collideX(h: Hero) {
        var nx = h.x + h.vx
        val minX = cam + h.bw / 2 + 2
        if (nx < minX) { nx = minX; if (h.vx < 0) h.vx = 0f }
        val r0 = Math.floorDiv((h.y - h.bh).toInt(), T)
        val r1 = Math.floorDiv((h.y - 1).toInt(), T)
        if (h.vx > 0) {
            val c = Math.floorDiv((nx + h.bw / 2).toInt(), T)
            if ((r0..r1).any { level.solid(c, it) }) { nx = c * T - h.bw / 2 - 0.01f; h.vx = 0f }
        } else if (h.vx < 0) {
            val c = Math.floorDiv((nx - h.bw / 2).toInt(), T)
            if ((r0..r1).any { level.solid(c, it) }) { nx = (c + 1) * T + h.bw / 2 + 0.01f; h.vx = 0f }
        }
        h.x = nx
    }

    private fun collideY(h: Hero) {
        val ny = h.y + h.vy
        val c0 = Math.floorDiv((h.x - h.bw / 2).toInt(), T)
        val c1 = Math.floorDiv((h.x + h.bw / 2 - 0.01f).toInt(), T)
        if (h.vy >= 0) {
            // lily pads first: they float above the water line
            for (t in things) if (t is Lily && t.active && h.x > t.left - 2 && h.x < t.right + 2 && h.y <= t.y + 1 && ny >= t.y) {
                h.y = t.y; h.vy = 0f; h.ground = true; h.platform = t; return
            }
            h.platform = null
            val row = Math.floorDiv(ny.toInt(), T)
            val top = row * T
            val land = (c0..c1).any { level.solid(it, row) || (level.bridge(it, row) && h.y <= top + 0.5f) }
            if (land && h.y <= top + 1f) { h.y = top.toFloat(); h.vy = 0f; h.ground = true; return }
            h.y = ny; h.ground = false
        } else {
            val head = ny - h.bh
            val row = Math.floorDiv(head.toInt(), T)
            val hitCol = (c0..c1).firstOrNull { level.solid(it, row) }
            if (hitCol != null) {
                h.y = (row + 1) * T + h.bh; h.vy = 0f; h.hold = 0
                bump(hitCol, row)
            } else h.y = ny
            h.ground = false
        }
    }

    private fun bump(c: Int, r: Int) {
        fb.sfx(Sfx.BUMP)
        if (level.tile(c, r) == 'g') {
            level.setTile(c, r, 'h')
            fb.sfx(Sfx.REVEAL)
            fx(Poof(c * T + 8f, r * T + 8f))
            // a fountain of fruit from the carved stone
            val kinds = "lolol"
            for (k in kinds.indices) {
                add(Fruit(c * T + 8f, r * T.toFloat(), kinds[k], vx = -1.2f + k * 0.6f, vy = -3.2f - (k % 2) * 0.8f))
            }
            addScore(500, c * T + 8f, r * T.toFloat())
            session.taken += 100000 + c * 100 + r
        }
    }

    private fun swingTick(h: Hero, dir: Int) {
        val s = h.swing ?: run { h.state = Hero.S.NORMAL; return }
        s.step(dir)
        h.slide *= 0.7f
        h.x = s.tipX; h.y = s.tipY + 36 - h.slide
        if (abs(s.omega) > 0.002f) h.face = sign(s.omega).toInt()
        if (h.buffer > 0) {
            h.buffer = 0
            val dirNow = if (dir != 0) dir else h.face
            h.vx = (s.omega * s.len * cos(s.theta) + dirNow * 0.7f).coerceIn(-3f, 3f)
            h.vy = (-s.omega * s.len * sin(s.theta)) - 2.6f
            h.state = Hero.S.NORMAL; h.hold = 10; h.regrab = 24
            s.held = false; h.swing = null
            fb.sfx(Sfx.JUMP)
        }
        h.ground = false
    }

    private fun throwSeed(h: Hero) {
        if (h.cool > 0 || seeds.size >= 2 || h.state == Hero.S.TRIP) return
        h.cool = 14; h.throwT = 10
        val sx = h.x + h.face * 12
        seeds += Seed(sx, h.y - 14, h.face * 3.6f + h.vx * 0.5f, 0f)
        fb.sfx(Sfx.THROW)
    }

    private fun interact(h: Hero) {
        // seeds against enemies and the knothole
        for (s in seeds) {
            if (s.gone) continue
            for (t in things) if (t is Foe && t.active && t.hittable && t.hitT == 0 && s.overlaps(t)) { t.hit(this); s.gone = true; break }
            if (s.gone) continue
            for (tr in trunks) if (!tr.open && tr.knotRow >= 0 && abs(s.x - tr.knotX - 4) < 7 && abs(s.y - 3 - tr.knotY - 4) < 7) {
                tr.open = true; s.gone = true
                session.taken += tr.secret
                fb.sfx(Sfx.REVEAL)
                fx(Poof(tr.knotX + 4f, tr.knotY + 4f))
                add(Fruit(tr.knotX + 4f, tr.knotY + 10f, 'G', vx = -h.face * 0.6f, vy = -2.5f))
            }
        }
        if (h.state != Hero.S.NORMAL && h.state != Hero.S.SWING && h.state != Hero.S.TRIP) return
        for (t in things) {
            if (!t.active || t.gone) continue
            when (t) {
                is Foe -> if (t.harmful && t.overlaps(h.left + 2, h.top + 4, h.right - 2, h.y - 1)) { cause = t.javaClass.simpleName; hurt(h); if (h.state == Hero.S.DEAD) return }
                is Rock -> if (h.ground && t.cool == 0 && h.state == Hero.S.NORMAL && h.overlaps(t)) {
                    t.cool = 70; h.state = Hero.S.TRIP; h.stateT = 0; h.vy = -1.6f; h.ground = false
                    energy = maxOf(0, energy - 16)
                    fb.sfx(Sfx.TRIP); fb.buzz(20)
                }
                is Fruit -> if (h.overlaps(t)) {
                    t.gone = true
                    when (t.kind) {
                        'o' -> { energy = minOf(ENERGY_MAX, energy + 24); addScore(100, t.x, t.top); fb.sfx(Sfx.FRUIT) }
                        'l' -> { energy = minOf(ENERGY_MAX, energy + 12); addScore(50, t.x, t.top); fb.sfx(Sfx.FRUIT) }
                        else -> { energy = ENERGY_MAX; session.lives = minOf(9, session.lives + 1); addScore(1000, t.x, t.top); fb.sfx(Sfx.ONE_UP) }
                    }
                    session.fruit++
                    fx(Poof(t.x, t.y - 7, small = true))
                }
                is KitePickup -> if (h.overlaps(t)) {
                    t.gone = true
                    if (h.ride is Kite) addScore(500, t.x, t.top) else { h.ride = Kite(); addScore(200, t.x, t.top) }
                    fb.sfx(Sfx.KITE)
                }
                else -> {}
            }
        }
        // drowning: the feet go under the water line
        val col = Math.floorDiv(h.x.toInt(), T)
        val wt = level.waterTop(col)
        if (wt >= 0 && h.platform == null && h.state != Hero.S.SWING && h.y > wt + 12) {
            h.state = Hero.S.DROWN; h.stateT = 0; deathT = 0; h.vx = 0f; cause = "water"
            fx(Splash(h.x, wt + 8f)); fb.sfx(Sfx.SPLASH); fb.buzz(40)
            h.ride = null
            fb.sfx(Sfx.DEATH)
            return
        }
        val g = gate
        if (g != null && h.x >= g.center - 2 && h.state == Hero.S.NORMAL && h.ground) {
            h.state = Hero.S.CLEAR; h.stateT = 0; h.vx = 0f; h.face = 1
            g.rung = 120
            fb.sfx(Sfx.BELL)
        }
    }

    private fun hurt(h: Hero) {
        if (h.inv > 0) return
        val r = h.ride
        if (r != null && r.shield) {
            h.ride = null; h.inv = 100
            fx(FlyingKite(h.x, h.y - 40))
            fb.sfx(Sfx.KITE_LOST); fb.buzz(30)
            return
        }
        die(h)
    }

    private fun die(h: Hero, tired: Boolean = false) {
        if (h.state == Hero.S.DEAD || h.state == Hero.S.DROWN) return
        if (h.state == Hero.S.SWING) h.swing?.held = false
        h.state = Hero.S.DEAD; deathT = 0
        h.vx = 0f; h.vy = if (tired) -2.5f else -4.2f
        h.ride = null
        fb.sfx(Sfx.DEATH); fb.buzz(60)
    }

    private fun tickClear() {
        val h = hero
        h.stateT++
        clearT++
        gate?.tick(this)
        // leftover energy becomes points, a leaf at a time
        if (clearT > 90 && clearT % 8 == 0 && energy > 0) {
            val step = minOf(8, energy)
            energy -= step
            bonus += 100
            session.score += 100
            fb.sfx(Sfx.SELECT)
        }
        if (clearT == 90) fb.sfx(Sfx.CLEAR)
        if (energy <= 0 && clearT > 240) result = Result.CLEARED
    }

    // ------------------------------------------------------------------ draw

    fun draw(p: Pix) {
        val c = cam.toInt()
        Scenery.back(p, cam, time, pw)
        drawTrunks(p, c)
        Scenery.shafts(p, cam, pw)
        Scenery.canopy(p, cam, pw)
        drawRoots(p, c)
        for (s in swings) if (s.x - c in -80f..pw + 80f) s.draw(p, c, this)
        drawTiles(p, c)
        drawPlants(p, c)
        gate?.let { if (it.x - c < pw + 10 && it.x + 70 - c > 0) it.draw(p, c, this) }
        for (t in things) if (t.active && t !is Swing && t !is Gate && t.x - c in -60f..pw + 60f) t.draw(p, c, this)
        for (s in seeds) s.draw(p, c, this)
        hero.draw(p, c, this)
        for (e in effects) e.draw(p, c, this)
        drawNear(p, c)
        drawHud(p)
    }

    private fun drawTrunks(p: Pix, c: Int) {
        val a = p.atlas
        for (tr in trunks) {
            val x = tr.x0 - c
            if (x < -60 || x > pw + 20) continue
            val bottom = tr.groundY - 8
            var y = 30
            while (y < bottom) { p.draw(a["trunk"], x, y); y += 16 }
            p.draw("flare", x - 8, bottom)
            val h = hash(tr.col)
            p.draw("moss", x + 4 + h % 12, 70 + h % 40)
            p.draw("moss", x + 8 + (h / 7) % 10, 120 + (h / 3) % 30)
            if (tr.knotRow >= 0) {
                p.draw(if (tr.open) "knothole_open" else "knothole", tr.knotX - c, tr.knotY)
                if (!tr.open && (time / 10) % 12 == 0) p.draw("spark_s", tr.knotX - c + 5, tr.knotY - 2)
            }
        }
    }

    private fun drawRoots(p: Pix, c: Int) {
        val a = p.atlas
        for (r in roots) {
            val x = r[0] - c
            if (x < -8 || x > pw + 8) continue
            var y = 34
            val end = 34 + r[1]
            while (y < end) { p.draw(a["root_seg"], x, y); y += 8 }
            p.draw(a["root_tip"], x, end)
        }
    }

    private fun drawTiles(p: Pix, c: Int) {
        val a = p.atlas
        val c0 = Math.floorDiv(c, T)
        val c1 = (c + pw) / T + 1
        for (col in c0..c1) {
            if (col < 0 || col >= level.cols) continue
            val x = col * T - c
            for (r in 0 until level.rows) {
                val y = r * T
                when (level.tile(col, r)) {
                    '#' -> p.draw(a[groundTile(col, r)], x, y)
                    '=' -> {
                        val top = !level.solid(col, r - 1)
                        p.draw(a[if (top) "t_stone_top" else "t_stone"], x, y)
                        if (top && hash(col * 31 + r) % 3 == 0) p.draw("moss_drip", x + 3, y + 5)
                    }
                    'g' -> p.draw(a["t_stone_glyph"], x, y)
                    'h' -> p.draw(a["t_stone"], x, y)
                    '-' -> p.draw(a["t_bridge"], x, y)
                    '~' -> if (!level.water(col, r - 1)) p.drawWrap(a["t_water_top"], x, y + 8, time / 6 + col * 3)
                           else p.drawWrap(a["t_water"], x, y, -time / 10 + col * 5)
                }
            }
        }
    }

    private fun groundTile(c: Int, r: Int): String {
        var d = 0
        while (d <= r && level.tile(c, r - d - 1) == '#') d++
        val base = when {
            !level.solid(c, r - 1) -> "t_grass"
            d <= 1 -> "t_soil"
            d == 2 -> if (hash(c) % 5 == 0) "t_soil_stones" else "t_soil_low"
            else -> "t_soil_deep"
        }
        val l = !level.solid(c - 1, r) && c > 0
        val rt = !level.solid(c + 1, r) && c < level.cols - 1
        return when { l -> base + "_l"; rt -> base + "_r"; else -> base }
    }

    private fun drawPlants(p: Pix, c: Int) {
        for (s in plants) {
            val x = s.col * T - c
            if (x < -24 || x > pw + 8) continue
            val g = (s.row + 1) * T
            if (s.kind == 'f') p.draw("fern", x - 2, g - 10, flipX = hash(s.col) % 2 == 0)
            else p.draw("flower", x + 5, g - 5)
        }
    }

    private fun drawNear(p: Pix, c: Int) {
        for (s in near) {
            val x = (s.col * T - c * 1.15f).toInt()
            if (x < -32 || x > pw + 4) continue
            p.draw("fg_leaf", x, 224 - 22, flipX = hash(s.col) % 2 == 0)
        }
    }

    fun drawHud(p: Pix) {
        val sh = Pix.rgb(16, 12, 24)
        p.draw("frame", 6, 4)
        p.draw("face", 9, 7)
        digits(p, "x" + session.lives, 28, 10)
        // energy: ten leaves on a vine, blinking when low
        val vine = p.atlas
        for (x in 58 until 148) p.dot(x, 17, if (x % 3 != 0) Pix.rgb(24, 88, 48) else Pix.rgb(56, 152, 56))
        val blink = energy <= 16 && (time / 12) % 2 == 0
        for (i in 0 until 10) {
            val on = energy > i * 8 && !(blink && energy <= (i + 1) * 8)
            p.draw(vine[if (on) "leaf_on" else "leaf_off"], 58 + i * 9, 8)
        }
        val mx = if (pw >= 340) 160 else 152
        p.draw(vine["hud_mango"], mx + 1, 7, solid = sh)
        p.draw(vine["hud_mango"], mx, 6)
        digits(p, session.fruit.toString().padStart(2, '0'), mx + 12, 10)
        digits(p, session.score.toString().padStart(6, '0'), pw - 54, 10)
    }

    fun digits(p: Pix, s: String, x0: Int, y: Int) {
        var x = x0
        val sh = Pix.rgb(16, 12, 24)
        for (ch in s) {
            val f = p.atlas["digit_$ch"]
            p.draw(f, x + 1, y + 1, solid = sh)
            p.draw(f, x, y)
            x += 8
        }
    }
}
