package com.umasankar.monsoon.core

/** A small hand-set pixel font, 5 x 7, capitals, digits and a little punctuation. */
object Font {
    private val GLYPHS: Map<Char, String> = mapOf(
        'A' to ".###.#...##...#######...##...##...#",
        'B' to "####.#...##...#####.#...##...#####.",
        'C' to ".####|#....|#....|#....|#....|#....|.####",
        'D' to "####.#...##...##...##...##...#####.",
        'E' to "######....#....####.#....#....#####",
        'F' to "######....#....####.#....#....#....",
        'G' to ".#####....#....#..###...##...#.####",
        'H' to "#...##...##...#######...##...##...#",
        'I' to "###|.#.|.#.|.#.|.#.|.#.|###",
        'J' to "....#....#....#....##...##...#.###.",
        'K' to "#...##..#.#.#..##...#.#..#..#.#...#",
        'L' to "#....#....#....#....#....#....#####",
        'M' to "#...###.###.#.##.#.##...##...##...#",
        'N' to "#...###..##.#.##..###...##...##...#",
        'O' to ".###.#...##...##...##...##...#.###.",
        'P' to "####.#...##...#####.#....#....#....",
        'Q' to ".###.#...##...##...##.#.##..#..##.#",
        'R' to "####.#...##...#####.#.#..#..#.#...#",
        'S' to ".#####....#.....###.....#....#####.",
        'T' to "#####..#....#....#....#....#....#..",
        'U' to "#...##...##...##...##...##...#.###.",
        'V' to "#...##...##...##...#.#.#..#.#...#..",
        'W' to "#...##...##...##.#.##.#.##.#.#.#.#.",
        'X' to "#...##...#.#.#...#...#.#.#...##...#",
        'Y' to "#...##...#.#.#...#....#....#....#..",
        'Z' to "#####....#...#...#...#...#....#####",
        '0' to ".###.#...##..###.#.###..##...#.###.",
        '1' to "..#...##....#....#....#....#...###.",
        '2' to ".###.#...#....#...#...#...#...#####",
        '3' to "#####...#...#.....#.....##...#.###.",
        '4' to "...#...##..#.#.#..#.#####...#....#.",
        '5' to "######....####.....#....##...#.###.",
        '6' to "..##..#...#....####.#...##...#.###.",
        '7' to "#####....#...#...#...#....#....#...",
        '8' to ".###.#...##...#.###.#...##...#.###.",
        '9' to ".###.#...##...#.####....#...#..##..",
        '.' to "..|..|..|..|..|##|##",
        ',' to "..|..|..|..|##|.#|#.",
        '!' to "##|##|##|##|##|..|##",
        '?' to ".###.#...#....#...#...#.......#....",
        ':' to "..|##|##|..|##|##|..",
        '\'' to "##|.#|#.|..|..|..|..",
        '-' to "....|....|....|####|....|....|....",
        '+' to ".....|..#..|..#..|#####|..#..|..#..|.....",
        '/' to "....#....#...#...#...#...#....#....",
        '(' to ".#|#.|#.|#.|#.|#.|.#",
        ')' to "#.|.#|.#|.#|.#|.#|#.",
        '%' to "##..###..#...#...#...#...#..###..##",
        '*' to ".....|#.#.#|.###.|#####|.###.|#.#.#|.....",
        ' ' to "...|...|...|...|...|...|...",
    )

    private class Glyph(val w: Int, val bits: BooleanArray)

    private val cache: Map<Char, Glyph> = GLYPHS.mapValues { (_, s) -> parse(s) }

    private fun parse(s: String): Glyph {
        val rows = if ('|' in s) s.split('|') else s.chunked(5)
        val w = rows.maxOf { it.length }
        val bits = BooleanArray(w * 7)
        for (y in 0 until 7) {
            val r = rows.getOrElse(y) { "" }
            for (x in r.indices) if (r[x] == '#') bits[y * w + x] = true
        }
        return Glyph(w, bits)
    }

    fun width(text: String, scale: Int = 1): Int {
        var w = 0
        for (ch in text.uppercase()) w += ((cache[ch]?.w ?: 3) + 1) * scale
        return maxOf(0, w - scale)
    }

    /** Draws text with an optional one-pixel shadow below-right. */
    fun draw(p: Pix, text: String, x: Int, y: Int, color: Int, shadow: Int = 0, scale: Int = 1) {
        if (shadow != 0) put(p, text, x + scale, y + scale, shadow, scale)
        put(p, text, x, y, color, scale)
    }

    fun center(p: Pix, text: String, cx: Int, y: Int, color: Int, shadow: Int = 0, scale: Int = 1) =
        draw(p, text, cx - width(text, scale) / 2, y, color, shadow, scale)

    /** Draws text with a solid outline all round, then the fill, then a lighter top half (for titles). */
    fun outlined(p: Pix, text: String, x: Int, y: Int, fill: Int, top: Int, outline: Int, scale: Int) {
        for (dy in -1..2) for (dx in -1..1) if (dx != 0 || dy != 0) put(p, text, x + dx * scale, y + dy * scale, outline, scale)
        put(p, text, x, y, fill, scale)
        put(p, text, x, y, top, scale, rowsTo = 3)
    }

    private fun put(p: Pix, text: String, x0: Int, y: Int, color: Int, scale: Int, rowsTo: Int = 7) {
        var x = x0
        for (ch in text.uppercase()) {
            val g = cache[ch] ?: cache[' ']!!
            for (gy in 0 until rowsTo) for (gx in 0 until g.w) if (g.bits[gy * g.w + gx]) {
                if (scale == 1) p.dot(x + gx, y + gy, color) else p.rect(x + gx * scale, y + gy * scale, scale, scale, color)
            }
            x += (g.w + 1) * scale
        }
    }
}
