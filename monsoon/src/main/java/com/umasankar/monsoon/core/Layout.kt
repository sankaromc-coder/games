package com.umasankar.monsoon.core

import kotlin.math.hypot
import kotlin.math.roundToInt

enum class Btn { LEFT, RIGHT, JUMP, THROW, PAUSE }

class Button(val b: Btn) {
    var cx = 0
    var cy = 0
    var r = 0
}

/**
 * Where everything sits on this screen. The playfield is always 224 game pixels tall.
 *
 * - On a near-square screen (the Fold open) or in portrait, the playfield sits on top and the controls get a deck
 *   below it, so thumbs never cover the action.
 * - On a long screen held sideways (the Fold closed), the controls get a panel on each side.
 * - On a screen where neither fits, the controls float over the playfield.
 */
class Layout {
    enum class Mode { BOTTOM, SIDES, OVERLAY }

    var mode = Mode.BOTTOM; private set
    var lw = 384; private set          // whole screen, game pixels
    var lh = 224; private set
    var px = 0; private set            // playfield
    var py = 0; private set
    var pw = 384; private set
    val ph = PH
    var screenW = 1; private set       // real pixels
    var screenH = 1; private set
    val buttons = Btn.entries.associateWith { Button(it) }

    /** Game pixels per real pixel, sideways and down (nearly equal). */
    val sx get() = lw.toFloat() / screenW
    val sy get() = lh.toFloat() / screenH

    fun compute(sw: Int, sh: Int, cutTop: Int = 0, cutBottom: Int = 0) {
        screenW = maxOf(1, sw); screenH = maxOf(1, sh)
        val aspect = screenW.toFloat() / screenH
        if (aspect >= 1.75f) {
            val scale = screenH / PH.toFloat()
            lh = PH
            lw = (screenW / scale).roundToInt()
            val side = 86
            val w = minOf(MAX_W, lw - 2 * side)
            if (w >= 288) {
                mode = Mode.SIDES; pw = w; px = (lw - pw) / 2
            } else {
                mode = Mode.OVERLAY; pw = minOf(lw, MAX_W + 40); px = (lw - pw) / 2
            }
            py = 0
        } else {
            val landscape = screenW >= screenH
            val share = if (landscape) 0.70f else 0.52f
            pw = ((screenW.toFloat() / (share * screenH)) * PH).roundToInt().coerceIn(MIN_W, MAX_W)
            val scale = screenW / pw.toFloat()
            lw = pw
            lh = (screenH / scale).roundToInt()
            px = 0
            // keep the playfield below a camera cut-out at the top
            py = minOf((cutTop / scale).roundToInt(), maxOf(0, lh - PH - 90))
            val deck = lh - py - PH - (cutBottom / scale).roundToInt()
            mode = if (deck >= 72) Mode.BOTTOM else Mode.OVERLAY
            if (mode == Mode.OVERLAY) py = maxOf(0, (lh - PH) / 2)
        }
        place()
    }

    private fun set(b: Btn, x: Int, y: Int, r: Int) { buttons[b]!!.apply { cx = x; cy = y; this.r = r } }

    private fun place() {
        when (mode) {
            Mode.BOTTOM -> {
                val top = py + PH
                val dh = lh - top
                val r = minOf(30, (dh * 0.30f).toInt(), if (dh > 160) lw / 11 else lw / 13)
                // a tall deck (portrait): keep the buttons low, where thumbs rest
                val mid = top + (dh * if (dh > 160) 0.62f else 0.46f).toInt()
                set(Btn.LEFT, (lw * 0.13f).toInt() + 4, mid, r)
                set(Btn.RIGHT, (lw * 0.13f).toInt() + 4 + r * 2 + 12, mid, r)
                set(Btn.JUMP, lw - (lw * 0.11f).toInt() - 2, mid - r / 4, r)
                set(Btn.THROW, lw - (lw * 0.11f).toInt() - 2 - r * 2 - 12, mid + r / 4, r)
                set(Btn.PAUSE, lw / 2, top + 14, 9)
            }
            Mode.SIDES -> {
                val side = px
                val r = minOf(19, (side - 12) / 4)
                set(Btn.LEFT, side / 2 - r - 3, (lh * 0.70f).toInt(), r)
                set(Btn.RIGHT, side / 2 + r + 3, (lh * 0.70f).toInt(), r)
                val rx = px + pw
                set(Btn.JUMP, rx + side / 2 + r / 2 + 6, (lh * 0.62f).toInt(), r + 2)
                set(Btn.THROW, rx + side / 2 - r / 2 - 8, (lh * 0.80f).toInt(), r + 2)
                set(Btn.PAUSE, side / 2, 18, 9)
            }
            Mode.OVERLAY -> {
                val r = 18
                val base = py + PH - r - 8
                set(Btn.LEFT, px + r + 8, base, r)
                set(Btn.RIGHT, px + r * 3 + 16, base, r)
                set(Btn.JUMP, px + pw - r - 8, base - r, r)
                set(Btn.THROW, px + pw - r * 3 - 16, base, r)
                set(Btn.PAUSE, px + pw / 2, py + 34, 9)
            }
        }
    }

    /**
     * Which buttons a finger at x,y (game pixels) presses. Generous on purpose: the whole left side is the arrows,
     * split halfway between them, and on the right the nearer of the two wins, or both when the thumb rests between.
     */
    fun hit(x: Float, y: Float, out: MutableSet<Btn>) {
        val p = buttons[Btn.PAUSE]!!
        if (hypot(x - p.cx, y - p.cy) <= p.r + 7) { out += Btn.PAUSE; return }
        val inControls = when (mode) {
            Mode.BOTTOM -> y >= py + PH
            Mode.SIDES -> x < px || x >= px + pw
            Mode.OVERLAY -> y >= py + PH * 0.45f
        }
        if (!inControls) return
        val l = buttons[Btn.LEFT]!!
        val rr = buttons[Btn.RIGHT]!!
        val j = buttons[Btn.JUMP]!!
        val t = buttons[Btn.THROW]!!
        val split = (rr.cx + t.cx) / 2f
        if (x < split) {
            val mid = (l.cx + rr.cx) / 2f
            out += if (x < mid) Btn.LEFT else Btn.RIGHT
        } else {
            val dj = hypot(x - j.cx, y - j.cy)
            val dt = hypot(x - t.cx, y - t.cy)
            if (kotlin.math.abs(dj - dt) < j.r * 0.35f && dj < j.r * 1.6f) { out += Btn.JUMP; out += Btn.THROW }
            else out += if (dj < dt) Btn.JUMP else Btn.THROW
        }
    }

    companion object {
        const val PH = 224
        const val MIN_W = 288
        const val MAX_W = 400
    }
}

/** Fingers, keys and game controllers, read once per game tick. */
class Input {
    private val touches = HashMap<Int, FloatArray>()
    private val keys = HashSet<Btn>()
    private val held = HashSet<Btn>()
    private val last = HashSet<Btn>()
    private var pendingTap: FloatArray? = null
    private var tap: FloatArray? = null
    private val lock = Any()

    // called from the UI thread
    fun down(id: Int, x: Float, y: Float) = synchronized(lock) { touches[id] = floatArrayOf(x, y); pendingTap = floatArrayOf(x, y) }
    fun move(id: Int, x: Float, y: Float) = synchronized(lock) { touches[id]?.let { it[0] = x; it[1] = y } }
    fun up(id: Int) = synchronized(lock) { touches.remove(id) }
    fun cancel() = synchronized(lock) { touches.clear() }
    fun key(b: Btn, down: Boolean) = synchronized(lock) { if (down) keys += b else keys -= b }

    /** Called at the start of each tick on the game thread. */
    fun poll(layout: Layout) {
        last.clear(); last.addAll(held)
        held.clear()
        synchronized(lock) {
            for (t in touches.values) layout.hit(t[0], t[1], held)
            held.addAll(keys)
            tap = pendingTap
            pendingTap = null
        }
    }

    fun isDown(b: Btn) = b in held
    fun pressed(b: Btn) = b in held && b !in last
    fun released(b: Btn) = b !in held && b in last
    val anyPressed get() = held.any { it !in last }

    /** A new finger this tick, in game pixels, for menus. */
    fun takeTap(): FloatArray? = tap.also { tap = null }
}
