package com.umasankar.twain.core

/**
 * The hosting phone runs the game and sends the other phone a picture of it, sixty times a second, as one line of
 * whole numbers. Floats travel in tenths. Both phones run the same code, so writer and reader stay in step.
 */
class SnapOut {
    private val sb = StringBuilder(512)
    fun f(v: Float) { sb.append(Math.round(v * 10f)).append(' ') }
    fun i(v: Int) { sb.append(v).append(' ') }
    /** Times that decide who was first travel in milliseconds. */
    fun ms(v: Float) { sb.append(Math.round(v * 1000f)).append(' ') }
    fun b(v: Boolean) { sb.append(if (v) '1' else '0').append(' ') }
    override fun toString() = sb.toString().trimEnd()
}

class SnapIn(line: String) {
    private val t = line.split(' ')
    private var k = 0
    val ok get() = k <= t.size
    private fun next(): Int { val s = t.getOrNull(k++) ?: return 0; return s.toIntOrNull() ?: 0 }
    fun f(): Float = next() / 10f
    fun i(): Int = next()
    fun ms(): Float = next() / 1000f
    fun b(): Boolean = next() != 0
    fun left() = t.size - k
}
