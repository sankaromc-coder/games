import com.umasankar.twain.core.Align
import com.umasankar.twain.core.Face
import com.umasankar.twain.core.Gfx
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.Graphics2D
import java.awt.MultipleGradientPaint
import java.awt.RadialGradientPaint
import java.awt.RenderingHints
import java.awt.Shape
import java.awt.geom.AffineTransform
import java.awt.geom.Arc2D
import java.awt.geom.Ellipse2D
import java.awt.geom.Line2D
import java.awt.geom.Path2D
import java.awt.geom.Point2D
import java.awt.geom.Rectangle2D
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.io.File

/** Twain's drawing surface on the desktop, for screenshots and tests. Mirrors the Android one. */
class AwtGfx(val img: BufferedImage, fontDir: File = File(System.getProperty("twain.fonts") ?: "../src/main/assets/fonts")) : Gfx {
    private val g: Graphics2D = img.createGraphics().apply {
        setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
        setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE)
        setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON)
    }
    private val stack = ArrayList<Pair<AffineTransform, Shape?>>()
    private val fonts: Array<Font> = arrayOf("newsreader_display.ttf", "atkinson_medium.ttf", "atkinson_bold.ttf").map {
        Font.createFont(Font.TRUETYPE_FONT, File(fontDir, it))
    }.toTypedArray()
    private val cap = FloatArray(3) { i ->
        val f = fonts[i].deriveFont(100f)
        f.createGlyphVector(g.fontRenderContext, "H").visualBounds.height.toFloat() / 100f
    }

    override fun save() { stack.add(Pair(g.transform, g.clip)) }
    override fun restore() { val (t, c) = stack.removeAt(stack.size - 1); g.transform = t; g.clip = c }
    override fun translate(x: Float, y: Float) = g.translate(x.toDouble(), y.toDouble())
    override fun rotate(deg: Float) = g.rotate(Math.toRadians(deg.toDouble()))
    override fun scale(sx: Float, sy: Float) = g.scale(sx.toDouble(), sy.toDouble())
    override fun clipRect(l: Float, t: Float, r: Float, b: Float) = g.clip(Rectangle2D.Float(l, t, r - l, b - t))
    override fun clipPoly(xs: FloatArray, ys: FloatArray, n: Int) = g.clip(path(xs, ys, n, true))

    override var color: Int = 0
        set(v) { field = v; g.color = Color(v, true) }
    override var stroke: Float = 1f
        set(v) { field = v; g.stroke = BasicStroke(v, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND) }

    override fun rect(l: Float, t: Float, r: Float, b: Float) = g.fill(Rectangle2D.Float(l, t, r - l, b - t))
    override fun round(l: Float, t: Float, r: Float, b: Float, rad: Float) = g.fill(RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2))
    override fun roundOutline(l: Float, t: Float, r: Float, b: Float, rad: Float) = g.draw(RoundRectangle2D.Float(l, t, r - l, b - t, rad * 2, rad * 2))
    override fun circle(x: Float, y: Float, r: Float) = g.fill(Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r))
    override fun ring(x: Float, y: Float, r: Float) = g.draw(Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r))
    override fun line(x1: Float, y1: Float, x2: Float, y2: Float) = g.draw(Line2D.Float(x1, y1, x2, y2))
    override fun arc(x: Float, y: Float, r: Float, startDeg: Float, sweepDeg: Float) =
        g.draw(Arc2D.Float(x - r, y - r, 2 * r, 2 * r, -startDeg, -sweepDeg, Arc2D.OPEN))

    private fun path(xs: FloatArray, ys: FloatArray, n: Int, closed: Boolean): Path2D.Float {
        val p = Path2D.Float()
        if (n == 0) return p
        p.moveTo(xs[0], ys[0])
        for (i in 1 until n) p.lineTo(xs[i], ys[i])
        if (closed) p.closePath()
        return p
    }
    override fun poly(xs: FloatArray, ys: FloatArray, n: Int, fill: Boolean, closed: Boolean) {
        val p = path(xs, ys, n, closed || fill)
        if (fill) g.fill(p) else g.draw(p)
    }
    override fun radial(x: Float, y: Float, r: Float, inner: Int, outer: Int, fx: Float, fy: Float, gr: Float) {
        val old = g.paint
        g.paint = RadialGradientPaint(Point2D.Float(fx, fy), maxOf(0.5f, gr), floatArrayOf(0f, 1f),
            arrayOf(Color(inner, true), Color(outer, true)), MultipleGradientPaint.CycleMethod.NO_CYCLE)
        g.fill(Ellipse2D.Float(x - r, y - r, 2 * r, 2 * r))
        g.paint = old
    }

    override fun text(s: String, x: Float, y: Float, size: Float, face: Face, align: Align) {
        if (s.isEmpty()) return
        val f = fonts[face.ordinal].deriveFont(size)
        g.font = f
        val w = g.fontMetrics.stringWidth(s).toFloat().let { f.getStringBounds(s, g.fontRenderContext).width.toFloat() }
        val x0 = when (align) { Align.LEFT -> x; Align.CENTER -> x - w / 2; Align.RIGHT -> x - w }
        g.drawString(s, x0, y + cap[face.ordinal] * size / 2)
    }
    override fun textWidth(s: String, size: Float, face: Face): Float =
        fonts[face.ordinal].deriveFont(size).getStringBounds(s, g.fontRenderContext).width.toFloat()
}
