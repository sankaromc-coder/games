package com.umasankar.tonic.core

/** Small, fast, repeatable random numbers: the same seed gives both players the same capsules. */
class Rng(var state: Long) {
    init { if (state == 0L) state = 0x9E3779B97F4A7C15uL.toLong() }
    fun next(): Int {
        var x = state
        x = x xor (x shl 13); x = x xor (x ushr 7); x = x xor (x shl 17)
        state = x
        return ((x ushr 33).toInt()) and 0x7FFFFFFF
    }
    fun below(n: Int) = next() % n
}

/** The bottle: 8 columns, 16 rows, row 0 at the top. Germs never move; capsule halves fall when nothing holds them. */
class Board {
    companion object {
        const val COLS = 8
        const val ROWS = 16
        const val EMPTY = 0
        const val GERM = 1
        const val HALF = 2
        // Where a half's partner sits.
        const val NONE = 0
        const val LEFT = 1
        const val RIGHT = 2
        const val UP = 3
        const val DOWN = 4

        fun germCount(level: Int) = minOf(4 * level.coerceAtLeast(1), 84)
        fun germRows(level: Int) = when {
            level <= 15 -> 10
            level <= 17 -> 11
            level <= 19 -> 12
            else -> 13
        }
    }

    val kind = IntArray(COLS * ROWS)
    val color = IntArray(COLS * ROWS)
    val link = IntArray(COLS * ROWS)

    fun i(x: Int, y: Int) = y * COLS + x
    fun inside(x: Int, y: Int) = x in 0 until COLS && y in 0 until ROWS
    fun empty(x: Int, y: Int) = inside(x, y) && kind[i(x, y)] == EMPTY
    /** Free for the falling capsule: rows above the bottle (the neck) count as free. */
    fun free(x: Int, y: Int) = x in 0 until COLS && y < ROWS && (y < 0 || kind[i(x, y)] == EMPTY)

    fun clearAll() { kind.fill(0); color.fill(0); link.fill(0) }

    fun germsLeft(): Int = kind.count { it == GERM }
    fun germsLeft(c: Int): Int { var n = 0; for (k in kind.indices) if (kind[k] == GERM && color[k] == c) n++; return n }

    /** Places [n] germs in the lower rows, spread over the three colours, never three of a colour in a line. */
    fun placeGerms(level: Int, rng: Rng) {
        clearAll()
        val n = germCount(level)
        val top = ROWS - germRows(level)
        var placed = 0
        var guard = 0
        while (placed < n && guard < 20000) {
            guard++
            val x = rng.below(COLS)
            val y = top + rng.below(ROWS - top)
            if (kind[i(x, y)] != EMPTY) continue
            val want = placed % 3
            var ok = -1
            for (t in 0 until 3) {
                val c = (want + t) % 3
                if (!makesThree(x, y, c)) { ok = c; break }
            }
            if (ok < 0) continue
            kind[i(x, y)] = GERM; color[i(x, y)] = ok; link[i(x, y)] = NONE
            placed++
        }
    }

    private fun same(x: Int, y: Int, c: Int) = inside(x, y) && kind[i(x, y)] != EMPTY && color[i(x, y)] == c

    private fun makesThree(x: Int, y: Int, c: Int): Boolean {
        fun run(dx: Int, dy: Int): Int { var n = 0; var xx = x + dx; var yy = y + dy; while (same(xx, yy, c)) { n++; xx += dx; yy += dy }; return n }
        return run(-1, 0) + run(1, 0) >= 2 || run(0, -1) + run(0, 1) >= 2
    }

    fun put(x: Int, y: Int, k: Int, c: Int, l: Int) { val j = i(x, y); kind[j] = k; color[j] = c; link[j] = l }

    /** Cells in a line of four or more of one colour, across or down. */
    fun findMatches(): BooleanArray {
        val hit = BooleanArray(COLS * ROWS)
        for (y in 0 until ROWS) {
            var x = 0
            while (x < COLS) {
                val j = i(x, y)
                if (kind[j] == EMPTY) { x++; continue }
                var e = x + 1
                while (e < COLS && kind[i(e, y)] != EMPTY && color[i(e, y)] == color[j]) e++
                if (e - x >= 4) for (k in x until e) hit[i(k, y)] = true
                x = e
            }
        }
        for (x in 0 until COLS) {
            var y = 0
            while (y < ROWS) {
                val j = i(x, y)
                if (kind[j] == EMPTY) { y++; continue }
                var e = y + 1
                while (e < ROWS && kind[i(x, e)] != EMPTY && color[i(x, e)] == color[j]) e++
                if (e - y >= 4) for (k in y until e) hit[i(x, k)] = true
                y = e
            }
        }
        return hit
    }

    /** How many separate lines the matches form (for two-player attacks), with one colour per line. */
    fun lineColours(hit: BooleanArray): List<Int> {
        val out = ArrayList<Int>()
        for (y in 0 until ROWS) { var x = 0; while (x < COLS) { if (!hit[i(x, y)]) { x++; continue }; var e = x; val c = color[i(x, y)]; while (e < COLS && hit[i(e, y)] && color[i(e, y)] == c) e++; if (e - x >= 4) out.add(c); x = maxOf(e, x + 1) } }
        for (x in 0 until COLS) { var y = 0; while (y < ROWS) { if (!hit[i(x, y)]) { y++; continue }; var e = y; val c = color[i(x, y)]; while (e < ROWS && hit[i(x, e)] && color[i(x, e)] == c) e++; if (e - y >= 4) out.add(c); y = maxOf(e, y + 1) } }
        return out
    }

    /** Removes matched cells; a half whose partner went becomes a single. Returns germs cleared per colour. */
    fun removeMatches(hit: BooleanArray): IntArray {
        val germs = IntArray(3)
        for (y in 0 until ROWS) for (x in 0 until COLS) {
            val j = i(x, y)
            if (!hit[j]) continue
            if (kind[j] == GERM) germs[color[j]]++
            if (kind[j] == HALF) {
                val p = partner(x, y)
                if (p >= 0 && !hit[p]) link[p] = NONE
            }
            kind[j] = EMPTY; link[j] = NONE
        }
        return germs
    }

    fun partner(x: Int, y: Int): Int {
        val j = i(x, y)
        if (kind[j] != HALF) return -1
        return when (link[j]) {
            LEFT -> if (x > 0) i(x - 1, y) else -1
            RIGHT -> if (x < COLS - 1) i(x + 1, y) else -1
            UP -> if (y > 0) i(x, y - 1) else -1
            DOWN -> if (y < ROWS - 1) i(x, y + 1) else -1
            else -> -1
        }
    }

    private fun move(fx: Int, fy: Int, tx: Int, ty: Int) {
        val a = i(fx, fy); val b = i(tx, ty)
        kind[b] = kind[a]; color[b] = color[a]; link[b] = link[a]
        kind[a] = EMPTY; link[a] = NONE
    }

    /** Lets every unsupported capsule piece fall one row. Returns true if anything moved. */
    fun fallStep(): Boolean {
        var moved = false
        for (y in ROWS - 2 downTo 0) for (x in 0 until COLS) {
            val j = i(x, y)
            if (kind[j] != HALF) continue
            when (link[j]) {
                NONE -> if (empty(x, y + 1)) { move(x, y, x, y + 1); moved = true }
                RIGHT -> if (empty(x, y + 1) && empty(x + 1, y + 1)) {
                    move(x, y, x, y + 1); move(x + 1, y, x + 1, y + 1); moved = true
                }
                UP -> if (empty(x, y + 1)) {
                    move(x, y, x, y + 1); move(x, y - 1, x, y); moved = true
                }
                else -> {} // LEFT and DOWN halves move with their partner
            }
        }
        return moved
    }

    /** The topmost row holding a settled piece, or ROWS if the bottle is empty. */
    fun stackTop(): Int {
        for (y in 0 until ROWS) for (x in 0 until COLS) if (kind[i(x, y)] != EMPTY) return y
        return ROWS
    }

    // ---- saving ----
    fun encode(): String {
        val sb = StringBuilder(COLS * ROWS)
        for (j in kind.indices) sb.append(if (kind[j] == EMPTY) '.' else ('a' + (kind[j] - 1) * 15 + color[j] * 5 + link[j]))
        return sb.toString()
    }

    fun decode(s: String): Boolean {
        if (s.length != COLS * ROWS) return false
        for (j in s.indices) {
            val ch = s[j]
            if (ch == '.') { kind[j] = EMPTY; color[j] = 0; link[j] = NONE; continue }
            val v = ch - 'a'
            if (v !in 0 until 30) return false
            kind[j] = v / 15 + 1; color[j] = (v % 15) / 5; link[j] = v % 5
        }
        return true
    }
}
