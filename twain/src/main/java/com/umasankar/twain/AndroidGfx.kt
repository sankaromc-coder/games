package com.umasankar.twain

import android.content.res.AssetManager
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.Typeface
import com.umasankar.twain.core.Align
import com.umasankar.twain.core.Face
import com.umasankar.twain.core.Gfx

/** Twain's drawing surface on the phone: an Android canvas, smooth edges, the app's own three fonts. */
class AndroidGfx(assets: AssetManager) : Gfx {
    lateinit var canvas: Canvas
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val type = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG)
    private val path = Path()
    private val faces: Array<Typeface> = arrayOf("newsreader_display.ttf", "atkinson_medium.ttf", "atkinson_bold.ttf").map {
        try { Typeface.createFromAsset(assets, "fonts/$it") } catch (_: Exception) { Typeface.DEFAULT }
    }.toTypedArray()
    private val cap = FloatArray(3) { i ->
        val p = Paint().apply { typeface = faces[i]; textSize = 100f }
        val r = Rect(); p.getTextBounds("H", 0, 1, r); r.height() / 100f
    }

    override fun save() { canvas.save() }
    override fun restore() { canvas.restore() }
    override fun translate(x: Float, y: Float) = canvas.translate(x, y)
    override fun rotate(deg: Float) = canvas.rotate(deg)
    override fun scale(sx: Float, sy: Float) = canvas.scale(sx, sy)
    override fun clipRect(l: Float, t: Float, r: Float, b: Float) { canvas.clipRect(l, t, r, b) }
    override fun clipPoly(xs: FloatArray, ys: FloatArray, n: Int) { build(xs, ys, n, true); canvas.clipPath(path) }

    override var color: Int = 0
        set(v) { field = v; fill.color = v; line.color = v; type.color = v }
    override var stroke: Float = 1f
        set(v) { field = v; line.strokeWidth = v }

    override fun rect(l: Float, t: Float, r: Float, b: Float) = canvas.drawRect(l, t, r, b, fill)
    override fun round(l: Float, t: Float, r: Float, b: Float, rad: Float) = canvas.drawRoundRect(l, t, r, b, rad, rad, fill)
    override fun roundOutline(l: Float, t: Float, r: Float, b: Float, rad: Float) = canvas.drawRoundRect(l, t, r, b, rad, rad, line)
    override fun circle(x: Float, y: Float, r: Float) = canvas.drawCircle(x, y, r, fill)
    override fun ring(x: Float, y: Float, r: Float) = canvas.drawCircle(x, y, r, line)
    override fun line(x1: Float, y1: Float, x2: Float, y2: Float) = canvas.drawLine(x1, y1, x2, y2, line)
    override fun arc(x: Float, y: Float, r: Float, startDeg: Float, sweepDeg: Float) =
        canvas.drawArc(x - r, y - r, x + r, y + r, startDeg, sweepDeg, false, line)

    private fun build(xs: FloatArray, ys: FloatArray, n: Int, closed: Boolean) {
        path.reset()
        if (n == 0) return
        path.moveTo(xs[0], ys[0])
        for (i in 1 until n) path.lineTo(xs[i], ys[i])
        if (closed) path.close()
    }

    override fun poly(xs: FloatArray, ys: FloatArray, n: Int, fill: Boolean, closed: Boolean) {
        build(xs, ys, n, closed || fill)
        canvas.drawPath(path, if (fill) this.fill else line)
    }

    override fun radial(x: Float, y: Float, r: Float, inner: Int, outer: Int, fx: Float, fy: Float, gr: Float) {
        fill.shader = RadialGradient(fx, fy, maxOf(0.5f, gr), inner, outer, Shader.TileMode.CLAMP)
        canvas.drawCircle(x, y, r, fill)
        fill.shader = null
    }

    private var layerKey = ""
    private var layerBmp: android.graphics.Bitmap? = null

    override fun layer(key: String, block: () -> Unit) {
        val w = canvas.width; val h = canvas.height
        var b = layerBmp
        if (key != layerKey || b == null || b.width != w || b.height != h) {
            if (b == null || b.width != w || b.height != h) { b?.recycle(); b = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888); layerBmp = b }
            b.eraseColor(0)
            val screen = canvas
            canvas = Canvas(b)
            try { block() } finally { canvas = screen }
            layerKey = key
        }
        canvas.drawBitmap(b, 0f, 0f, null)
    }

    override fun text(s: String, x: Float, y: Float, size: Float, face: Face, align: Align) {
        if (s.isEmpty()) return
        type.typeface = faces[face.ordinal]; type.textSize = size
        val w = type.measureText(s)
        val x0 = when (align) { Align.LEFT -> x; Align.CENTER -> x - w / 2; Align.RIGHT -> x - w }
        canvas.drawText(s, x0, y + cap[face.ordinal] * size / 2, type)
    }

    override fun textWidth(s: String, size: Float, face: Face): Float {
        type.typeface = faces[face.ordinal]; type.textSize = size
        return type.measureText(s)
    }
}
