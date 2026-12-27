package com.umasankar.monsoon.core

/** An ARGB image: every pixel is 0xAARRGGBB, and alpha is either 0 (clear) or 255. */
class Img(val w: Int, val h: Int, val px: IntArray)

/** One named picture inside the atlas. */
class Frame(val x: Int, val y: Int, val w: Int, val h: Int)

/** The baked art: one sheet and the place of every picture on it (see art/bake.py). */
class Atlas(val sheet: Img, private val frames: Map<String, Frame>, val meta: Map<String, IntArray>) {
    operator fun get(name: String): Frame = frames[name] ?: error("no frame $name in the atlas")
    fun has(name: String) = name in frames

    companion object {
        fun parse(sheet: Img, text: String): Atlas {
            val frames = HashMap<String, Frame>()
            val meta = HashMap<String, IntArray>()
            for (line in text.lines()) {
                val t = line.trim()
                if (t.isEmpty() || t.startsWith("#")) continue
                val p = t.split(Regex("\\s+"))
                if (t.startsWith("@")) meta[p[0].substring(1)] = IntArray(p.size - 1) { p[it + 1].toInt() }
                else frames[p[0]] = Frame(p[1].toInt(), p[2].toInt(), p[3].toInt(), p[4].toInt())
            }
            return Atlas(sheet, frames, meta)
        }
    }
}

/**
 * The whole screen in game pixels. Everything is drawn here by code, then the phone scales it up once.
 * An origin and a clip rectangle let the playfield be drawn as if it started at 0,0.
 */
class Pix(w: Int, h: Int) {
    var w = w; private set
    var h = h; private set
    var px = IntArray(w * h); private set
    private var ox = 0
    private var oy = 0
    private var cx0 = 0
    private var cy0 = 0
    private var cx1 = w
    private var cy1 = h
    lateinit var atlas: Atlas

    fun resize(nw: Int, nh: Int) {
        if (nw == w && nh == h) return
        w = nw; h = nh; px = IntArray(w * h); reset()
    }

    /** Draw relative to x,y and only inside w x h from there. */
    fun view(x: Int, y: Int, vw: Int, vh: Int) {
        ox = x; oy = y
        cx0 = maxOf(0, x); cy0 = maxOf(0, y); cx1 = minOf(w, x + vw); cy1 = minOf(h, y + vh)
    }

    fun reset() = view(0, 0, w, h)

    fun fill(c: Int) {
        for (y in cy0 until cy1) java.util.Arrays.fill(px, y * w + cx0, y * w + cx1, c)
    }

    fun rect(x: Int, y: Int, rw: Int, rh: Int, c: Int) {
        val x0 = maxOf(cx0, x + ox); val x1 = minOf(cx1, x + ox + rw)
        val y0 = maxOf(cy0, y + oy); val y1 = minOf(cy1, y + oy + rh)
        if (x0 >= x1) return
        for (yy in y0 until y1) java.util.Arrays.fill(px, yy * w + x0, yy * w + x1, c)
    }

    fun dot(x: Int, y: Int, c: Int) {
        val xx = x + ox; val yy = y + oy
        if (xx in cx0 until cx1 && yy in cy0 until cy1) px[yy * w + xx] = c
    }

    /** Darkens or lightens towards c by k/16, on every other pixel of a 4x4 pattern for k < 16. */
    fun shade(x: Int, y: Int, rw: Int, rh: Int, c: Int, k: Int) {
        val x0 = maxOf(cx0, x + ox); val x1 = minOf(cx1, x + ox + rw)
        val y0 = maxOf(cy0, y + oy); val y1 = minOf(cy1, y + oy + rh)
        for (yy in y0 until y1) for (xx in x0 until x1) {
            val i = yy * w + xx
            px[i] = mix(px[i], c, k)
        }
    }

    fun shadeDot(x: Int, y: Int, c: Int, k: Int) {
        val xx = x + ox; val yy = y + oy
        if (xx in cx0 until cx1 && yy in cy0 until cy1) { val i = yy * w + xx; px[i] = mix(px[i], c, k) }
    }

    /** A filled circle. */
    fun disc(cx: Int, cy: Int, r: Int, c: Int) {
        val rr = r * r + r
        for (dy in -r..r) {
            var dx = 0
            while ((dx + 1) * (dx + 1) + dy * dy <= rr) dx++
            rect(cx - dx, cy + dy, dx * 2 + 1, 1, c)
        }
    }

    /** A ring of the given thickness. */
    fun ring(cx: Int, cy: Int, r: Int, thick: Int, c: Int) {
        val ro = r * r + r
        val ri = (r - thick) * (r - thick) + (r - thick)
        for (dy in -r..r) for (dx in -r..r) {
            val d = dx * dx + dy * dy
            if (d <= ro && d > ri) dot(cx + dx, cy + dy, c)
        }
    }

    /** A frame drawn with its pixels shifted sideways inside its own width (for moving water). */
    fun drawWrap(f: Frame, x: Int, y: Int, shift: Int) {
        val s = Math.floorMod(shift, f.w)
        val src = atlas.sheet.px
        for (fy in 0 until f.h) {
            val yy = y + oy + fy
            if (yy < cy0 || yy >= cy1) continue
            for (fx in 0 until f.w) {
                val xx = x + ox + fx
                if (xx < cx0 || xx >= cx1) continue
                val c = src[(f.y + fy) * atlas.sheet.w + f.x + (fx + s) % f.w]
                if (c ushr 24 != 0) px[yy * w + xx] = c
            }
        }
    }

    /** Line of single pixels (Bresenham). */
    fun line(x0: Int, y0: Int, x1: Int, y1: Int, c: Int) {
        var x = x0; var y = y0
        val dx = kotlin.math.abs(x1 - x0); val dy = -kotlin.math.abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1; val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            dot(x, y, c)
            if (x == x1 && y == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; x += sx }
            if (e2 <= dx) { err += dx; y += sy }
        }
    }

    fun draw(name: String, x: Int, y: Int, flipX: Boolean = false, flipY: Boolean = false) =
        draw(atlas[name], x, y, flipX, flipY)

    fun draw(f: Frame, x: Int, y: Int, flipX: Boolean = false, flipY: Boolean = false, solid: Int = 0) {
        val sx = x + ox; val sy = y + oy
        val x0 = maxOf(cx0, sx); val x1 = minOf(cx1, sx + f.w)
        val y0 = maxOf(cy0, sy); val y1 = minOf(cy1, sy + f.h)
        if (x0 >= x1 || y0 >= y1) return
        val src = atlas.sheet.px
        val sw = atlas.sheet.w
        for (yy in y0 until y1) {
            val fy = if (flipY) f.h - 1 - (yy - sy) else yy - sy
            val row = (f.y + fy) * sw + f.x
            var d = yy * w + x0
            for (xx in x0 until x1) {
                val fx = if (flipX) f.w - 1 - (xx - sx) else xx - sx
                val c = src[row + fx]
                if (c ushr 24 != 0) px[d] = if (solid != 0) solid else c
                d++
            }
        }
    }

    /** Copies a frame row by row with no transparency (for skies and other full images). */
    fun drawOpaque(f: Frame, x: Int, y: Int, srcX: Int = 0, width: Int = f.w) {
        val sx = x + ox; val sy = y + oy
        val x0 = maxOf(cx0, sx); val x1 = minOf(cx1, sx + width)
        val y0 = maxOf(cy0, sy); val y1 = minOf(cy1, sy + f.h)
        if (x0 >= x1 || y0 >= y1) return
        val src = atlas.sheet.px
        for (yy in y0 until y1) {
            System.arraycopy(src, (f.y + yy - sy) * atlas.sheet.w + f.x + srcX + (x0 - sx), px, yy * w + x0, x1 - x0)
        }
    }

    /** Draws a 512-wide strip so that it repeats sideways, scrolled by s. */
    fun strip(f: Frame, y: Int, scroll: Int, viewW: Int, opaque: Boolean = false) {
        val off = Math.floorMod(scroll, f.w)
        var x = -off
        while (x < viewW) {
            if (opaque) drawOpaque(f, x, y) else draw(f, x, y)
            x += f.w
        }
    }

    companion object {
        fun mix(a: Int, b: Int, k: Int): Int {
            val r = ((a shr 16 and 255) * (16 - k) + (b shr 16 and 255) * k) shr 4
            val g = ((a shr 8 and 255) * (16 - k) + (b shr 8 and 255) * k) shr 4
            val bl = ((a and 255) * (16 - k) + (b and 255) * k) shr 4
            return (0xFF shl 24) or (r shl 16) or (g shl 8) or bl
        }

        fun rgb(r: Int, g: Int, b: Int) = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
    }
}
