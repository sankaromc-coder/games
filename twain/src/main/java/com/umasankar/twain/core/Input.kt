package com.umasankar.twain.core

/** One finger on the table, in table units. [at] is the game clock when it went down. */
class Touch(val id: Int, var x: Float, var y: Float, val at: Float) {
    val x0 = x
    val y0 = y
    var age = 0f
    /** Set when the shell has used this finger (a pause press), so games leave it alone. */
    var used = false
    /** Resting on the pause mark. */
    var pausing = false
}

/**
 * One player's fingers. The shell feeds it down, move and up events (from this phone's screen, or from the other
 * phone over Wi-Fi); a game reads the fingers that are on the table, the ones that went down since its last step
 * and the ones that lifted.
 */
class Pad {
    val active = ArrayList<Touch>()
    val downs = ArrayList<Touch>()
    val ups = ArrayList<Touch>()

    /** Fingers on the table that the shell hasn't taken. */
    val live: List<Touch> get() = active.filter { !it.used }
    val held: Boolean get() = active.any { !it.used }
    fun freshDowns(): List<Touch> = downs.filter { !it.used }
    fun freshUps(): List<Touch> = ups.filter { !it.used }

    fun down(id: Int, x: Float, y: Float, at: Float) {
        active.removeAll { it.id == id }
        val t = Touch(id, x, y, at)
        active.add(t); downs.add(t)
    }

    fun move(id: Int, x: Float, y: Float) {
        for (t in active) if (t.id == id) { t.x = x; t.y = y }
    }

    fun up(id: Int, x: Float, y: Float) {
        val t = active.firstOrNull { it.id == id } ?: return
        t.x = x; t.y = y
        active.remove(t); ups.add(t)
    }

    fun find(id: Int): Touch? = active.firstOrNull { it.id == id }

    fun advance(dt: Float) { for (t in active) t.age += dt }

    /** Called after each game step: what went down or up has now been seen. */
    fun endStep() { downs.clear(); ups.clear() }

    fun clear() { active.clear(); downs.clear(); ups.clear() }
}
