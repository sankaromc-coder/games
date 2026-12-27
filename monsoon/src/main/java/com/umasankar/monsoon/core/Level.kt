package com.umasankar.monsoon.core

/** A thing placed in the map: its letter and its cell. */
class Spawn(val kind: Char, val col: Int, val row: Int)

/**
 * A level map: 14 rows of 16-pixel cells, read from a text file (see art/level1.py for the letters).
 * Tiles: # ground, = stone, g carved glyph stone, - root bridge, ~ water. Every other letter is a thing.
 */
class Level(val name: String, val cols: Int, private val tiles: CharArray, val spawns: List<Spawn>) {
    val rows = ROWS
    val widthPx get() = cols * T

    fun tile(c: Int, r: Int): Char {
        if (c < 0) return '#'
        if (c >= cols || r < 0) return '.'
        if (r >= rows) return tile(c, rows - 1).let { if (it == '~' || it == '#') it else '.' }
        return tiles[r * cols + c]
    }

    fun setTile(c: Int, r: Int, ch: Char) { if (c in 0 until cols && r in 0 until rows) tiles[r * cols + c] = ch }

    fun solid(c: Int, r: Int): Boolean { val t = tile(c, r); return t == '#' || t == '=' || t == 'g' || t == 'h' }
    fun solidPx(x: Float, y: Float) = solid(Math.floorDiv(x.toInt(), T), Math.floorDiv(y.toInt(), T))
    fun bridge(c: Int, r: Int) = tile(c, r) == '-'
    fun water(c: Int, r: Int) = tile(c, r) == '~'

    /** The y of the ground top in a column (or -1 if the column is a pit or water all the way down). */
    fun groundTop(c: Int): Int {
        for (r in 0 until rows) if (solid(c, r)) return r * T
        return -1
    }

    /** True if the column has water, and where its surface tile row starts. */
    fun waterTop(c: Int): Int {
        for (r in 0 until rows) if (water(c, r)) return r * T
        return -1
    }

    companion object {
        const val T = 16
        const val ROWS = 14
        private const val TILE_CHARS = "#=g-~."

        fun parse(text: String): Level {
            var name = "Level"
            val rows = ArrayList<String>()
            for (line in text.lines()) {
                if (line.startsWith("name ")) { name = line.substring(5).trim(); continue }
                if (line.isBlank()) continue
                rows += line
            }
            require(rows.size == ROWS) { "a level has $ROWS rows, this one has ${rows.size}" }
            val cols = rows.maxOf { it.length }
            val tiles = CharArray(cols * ROWS) { '.' }
            val spawns = ArrayList<Spawn>()
            for (r in 0 until ROWS) for (c in 0 until cols) {
                val ch = rows[r].getOrElse(c) { '.' }
                if (ch in TILE_CHARS) tiles[r * cols + c] = ch else spawns += Spawn(ch, c, r)
            }
            // things that sit inside water or ground keep the tile around them
            for (s in spawns) {
                val i = s.row * cols + s.col
                when (s.kind) {
                    'c', 'L' -> tiles[i] = '~'
                    'v' -> tiles[i] = if (s.row > 0) tiles[i - cols] else '.'
                }
            }
            // water fills down to the bottom
            for (c in 0 until cols) {
                var wet = false
                for (r in 0 until ROWS) {
                    val i = r * cols + c
                    if (tiles[i] == '~') wet = true else if (wet && tiles[i] == '.') tiles[i] = '~'
                }
            }
            return Level(name, cols, tiles, spawns)
        }
    }
}
