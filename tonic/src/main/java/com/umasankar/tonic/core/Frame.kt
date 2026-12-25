package com.umasankar.tonic.core

/**
 * The whole game draws into this small framebuffer of "virtual pixels" (ARGB ints), which the platform then scales up
 * with no smoothing. Every pixel on screen is a real pixel of the art, the way old consoles looked, and the same
 * drawing runs on a computer for screenshots.
 */
class Frame(val w: Int, val h: Int, val u: Int = 1) {
    val px = IntArray(w * h)
    /** Size in layout units: every layout call below takes units, each [u] art pixels wide. */
    val lw = w / u
    val lh = h / u

    // Drawing offset and clip, so a scene can draw a panel in its own coordinates.
    private var ox = 0
    private var oy = 0
    private var cx0 = 0; private var cy0 = 0; private var cx1 = w; private var cy1 = h

    fun origin(x: Int, y: Int) { ox = x; oy = y }
    fun clip(x0: Int, y0: Int, x1: Int, y1: Int) {
        cx0 = ((x0 + ox) * u).coerceIn(0, w); cy0 = ((y0 + oy) * u).coerceIn(0, h)
        cx1 = ((x1 + ox) * u).coerceIn(0, w); cy1 = ((y1 + oy) * u).coerceIn(0, h)
    }
    fun reset() { ox = 0; oy = 0; cx0 = 0; cy0 = 0; cx1 = w; cy1 = h }

    fun clear(c: Int) { px.fill(c) }

    fun dot(x: Int, y: Int, c: Int) = fill(x, y, 1, 1, c)

    /** One art pixel, at art-pixel position (not units): for fine highlights and hand-drawn detail. */
    fun pix(x: Int, y: Int, c: Int) {
        val ax = x + ox * u; val ay = y + oy * u
        if (ax < cx0 || ay < cy0 || ax >= cx1 || ay >= cy1) return
        if (c ushr 24 == 0) return
        px[ay * w + ax] = if (c ushr 24 == 0xFF) c else blend(px[ay * w + ax], c)
    }

    fun fill(x: Int, y: Int, rw: Int, rh: Int, c: Int) = fillPx((x + ox) * u, (y + oy) * u, rw * u, rh * u, c)

    /** A rectangle in art pixels. */
    fun fillPx(x: Int, y: Int, rw: Int, rh: Int, c: Int) {
        val x0 = maxOf(x, cx0); val y0 = maxOf(y, cy0)
        val x1 = minOf(x + rw, cx1); val y1 = minOf(y + rh, cy1)
        if (x0 >= x1 || y0 >= y1) return
        val opaque = c ushr 24 == 0xFF
        for (yy in y0 until y1) {
            val row = yy * w
            if (opaque) px.fill(c, row + x0, row + x1)
            else for (xx in x0 until x1) px[row + xx] = blend(px[row + xx], c)
        }
    }

    /** A rectangle outline [t] pixels thick. */
    fun box(x: Int, y: Int, rw: Int, rh: Int, c: Int, t: Int = 1) {
        fill(x, y, rw, t, c); fill(x, y + rh - t, rw, t, c)
        fill(x, y + t, t, rh - 2 * t, c); fill(x + rw - t, y + t, t, rh - 2 * t, c)
    }

    /** A rectangle with rounded corners (cut in art pixels, so they stay smooth at any unit size). */
    fun round(x: Int, y: Int, rw: Int, rh: Int, c: Int) {
        val X = (x + ox) * u; val Y = (y + oy) * u; val RW = rw * u; val RH = rh * u
        val r = if (u >= 2) 3 else 1
        for (k in 0 until r) {
            val cut = if (u >= 2) intArrayOf(3, 1, 1)[k] else 1
            fillPx(X + cut, Y + k, RW - 2 * cut, 1, c)
            fillPx(X + cut, Y + RH - 1 - k, RW - 2 * cut, 1, c)
        }
        fillPx(X, Y + r, RW, RH - 2 * r, c)
    }

    fun hline(x: Int, y: Int, len: Int, c: Int) = fill(x, y, len, 1, c)
    fun vline(x: Int, y: Int, len: Int, c: Int) = fill(x, y, 1, len, c)

    /** Draws a sprite: [rows] of characters looked up in [pal]; characters not in the palette are transparent. */
    /** Draws a sprite at unit position (x, y); each sprite pixel is [scale] units. */
    fun sprite(s: Sprite, x: Int, y: Int, pal: Map<Char, Int>, flipX: Boolean = false, scale: Int = 1) =
        spritePx(s, (x + ox) * u, (y + oy) * u, pal, flipX, scale * u)

    /** Draws a fine sprite at unit position (x, y), one sprite pixel per art pixel (times [scale]). */
    fun spriteHD(s: Sprite, x: Int, y: Int, pal: Map<Char, Int>, scale: Int = 1, dx: Int = 0, dy: Int = 0) =
        spritePx(s, (x + ox) * u + dx, (y + oy) * u + dy, pal, false, scale)

    fun spritePx(s: Sprite, X: Int, Y: Int, pal: Map<Char, Int>, flipX: Boolean, ps: Int) {
        for (r in 0 until s.h) {
            val line = s.rows[r]
            for (c in 0 until s.w) {
                val ch = line[if (flipX) s.w - 1 - c else c]
                val col = pal[ch] ?: continue
                fillPx(X + c * ps, Y + r * ps, ps, ps, col)
            }
        }
    }

    // ---- text ----

    fun textWidth(s: String, scale: Int = 1): Int {
        var n = 0
        for (ch in s) n += (Font.glyph(ch).w + 1) * scale
        return if (n > 0) n - scale else 0
    }

    fun text(s: String, x: Int, y: Int, c: Int, scale: Int = 1, shadow: Int = 0) {
        if (shadow != 0) text(s, x + scale, y + scale, shadow, scale, 0)
        var cx = x
        for (ch in s) {
            val g = Font.glyph(ch)
            if (u == 2) {
                // Smoothed letters: the 7-pixel glyph doubled with its corners rounded off.
                val sm = g.smooth
                val X = (cx + ox) * u; val Y = (y + oy) * u
                for (r in 0 until sm.size) { val line = sm[r]; for (cc in line.indices) if (line[cc] == '#') fillPx(X + cc * scale, Y + r * scale, scale, scale, c) }
            } else for (r in 0 until 7) {
                val line = g.rows[r]
                for (cc in 0 until g.w) if (line[cc] == '#') fill(cx + cc * scale, y + r * scale, scale, scale, c)
            }
            cx += (g.w + 1) * scale
        }
    }

    fun textCentered(s: String, centerX: Int, y: Int, c: Int, scale: Int = 1, shadow: Int = 0) =
        text(s, centerX - textWidth(s, scale) / 2, y, c, scale, shadow)

    companion object {
        fun blend(dst: Int, src: Int): Int {
            val a = src ushr 24
            val ia = 255 - a
            val r = (((src shr 16) and 255) * a + ((dst shr 16) and 255) * ia) / 255
            val g = (((src shr 8) and 255) * a + ((dst shr 8) and 255) * ia) / 255
            val b = ((src and 255) * a + (dst and 255) * ia) / 255
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
}

class Sprite(vararg lines: String) {
    val rows: List<String> = lines.toList()
    val w = rows.maxOf { it.length }
    val h = rows.size
    init { require(rows.all { it.length == w }) { "ragged sprite: ${rows.joinToString("|")}" } }

    /** The same art turned a quarter turn clockwise (for upright capsules). */
    fun turned(): Sprite = Sprite(*Array(w) { c -> String(CharArray(h) { r -> rows[h - 1 - r][c] }) })
    fun mirrored(): Sprite = Sprite(*rows.map { it.reversed() }.toTypedArray())
    fun flipped(): Sprite = Sprite(*rows.reversed().toTypedArray())

    /** Doubled with Scale2x, which rounds off stair-steps on diagonals and curves while keeping edges sharp. */
    fun smooth(): Sprite = Sprite(*Scale2x.of(rows).toTypedArray())
}

object Scale2x {
    fun of(src: List<String>): List<String> {
        val h = src.size; val w = src[0].length
        fun at(x: Int, y: Int): Char = if (x < 0 || y < 0 || x >= w || y >= h) '.' else src[y][x]
        val out = Array(h * 2) { CharArray(w * 2) }
        for (y in 0 until h) for (x in 0 until w) {
            val p = at(x, y); val a = at(x, y - 1); val b = at(x + 1, y); val c = at(x - 1, y); val d = at(x, y + 1)
            var e0 = p; var e1 = p; var e2 = p; var e3 = p
            if (c == a && c != d && a != b) e0 = a
            if (a == b && a != c && b != d) e1 = b
            if (d == c && d != b && c != a) e2 = c
            if (b == d && b != a && d != c) e3 = d
            out[2 * y][2 * x] = e0; out[2 * y][2 * x + 1] = e1; out[2 * y + 1][2 * x] = e2; out[2 * y + 1][2 * x + 1] = e3
        }
        return out.map { String(it) }
    }
}
