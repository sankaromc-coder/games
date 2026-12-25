package com.umasankar.twain.core

/** The three faces Twain draws with: a display serif for names and numbers, and a plain sans in two weights. */
enum class Face { DISPLAY, TEXT, BOLD }

enum class Align { LEFT, CENTER, RIGHT }

/**
 * Everything Twain draws goes through this small surface, so the same game code paints on an Android canvas on the
 * phone and on a desktop image for screenshots and tests. Shapes fill or stroke in the current [color]; strokes use
 * round caps and joins at the current [stroke] width. Text is placed by its visual middle, not its baseline.
 */
interface Gfx {
    fun save()
    fun restore()
    fun translate(x: Float, y: Float)
    fun rotate(deg: Float)
    fun scale(sx: Float, sy: Float = sx)
    fun clipRect(l: Float, t: Float, r: Float, b: Float)
    fun clipPoly(xs: FloatArray, ys: FloatArray, n: Int)

    var color: Int
    var stroke: Float

    fun rect(l: Float, t: Float, r: Float, b: Float)
    fun round(l: Float, t: Float, r: Float, b: Float, rad: Float)
    fun roundOutline(l: Float, t: Float, r: Float, b: Float, rad: Float)
    fun circle(x: Float, y: Float, r: Float)
    fun ring(x: Float, y: Float, r: Float)
    fun line(x1: Float, y1: Float, x2: Float, y2: Float)
    fun arc(x: Float, y: Float, r: Float, startDeg: Float, sweepDeg: Float)
    /** A polygon or polyline; [fill] paints the inside, otherwise it is stroked (closed or open). */
    fun poly(xs: FloatArray, ys: FloatArray, n: Int, fill: Boolean, closed: Boolean = true)
    /** Fills the circle at (x, y, r) with a radial blend from [inner] at (fx, fy) to [outer] at distance [gr]. */
    fun radial(x: Float, y: Float, r: Float, inner: Int, outer: Int, fx: Float, fy: Float, gr: Float)

    /**
     * Draws [block] once into a picture kept under [key] and reuses that picture until the key changes. The
     * tables never move, so the phone paints them once per game instead of every frame. [block] starts from
     * screen pixels.
     */
    fun layer(key: String, block: () -> Unit) = block()

    fun text(s: String, x: Float, y: Float, size: Float, face: Face = Face.TEXT, align: Align = Align.CENTER)
    fun textWidth(s: String, size: Float, face: Face = Face.TEXT): Float
}

/** A few drawing helpers built on [Gfx]. */
object Draw2 {
    fun dashed(g: Gfx, x1: Float, y1: Float, x2: Float, y2: Float, dash: Float, gap: Float) {
        val dx = x2 - x1; val dy = y2 - y1
        val len = kotlin.math.sqrt(dx * dx + dy * dy)
        if (len < 1f) return
        val ux = dx / len; val uy = dy / len
        var d = 0f
        while (d < len) {
            val e = minOf(d + dash, len)
            g.line(x1 + ux * d, y1 + uy * d, x1 + ux * e, y1 + uy * e)
            d += dash + gap
        }
    }

    /** A dotted circle: [n] short arcs. */
    fun dottedRing(g: Gfx, x: Float, y: Float, r: Float, n: Int, fill: Float = 0.5f) {
        val step = 360f / n
        for (i in 0 until n) g.arc(x, y, r, i * step, step * fill)
    }

    /** Splits [s] into lines no wider than [maxW]. */
    fun wrap(g: Gfx, s: String, maxW: Float, size: Float, face: Face = Face.TEXT): List<String> {
        val out = ArrayList<String>()
        var cur = ""
        for (w in s.split(" ")) {
            val t = if (cur.isEmpty()) w else "$cur $w"
            if (g.textWidth(t, size, face) <= maxW || cur.isEmpty()) cur = t else { out.add(cur); cur = w }
        }
        if (cur.isNotEmpty()) out.add(cur)
        return out
    }

    fun paragraph(g: Gfx, s: String, x: Float, y: Float, maxW: Float, size: Float, lead: Float = 1.34f,
                  face: Face = Face.TEXT, align: Align = Align.CENTER): Float {
        val lines = wrap(g, s, maxW, size, face)
        var yy = y
        for (l in lines) { g.text(l, x, yy, size, face, align); yy += size * lead }
        return yy
    }
}
