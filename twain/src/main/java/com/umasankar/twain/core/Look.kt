package com.umasankar.twain.core

import kotlin.math.PI
import kotlin.math.sin

/**
 * Twain's look: ink and paper meeting along a soft S, the way the two halves of a taijitu meet, with one seal red
 * for the things both players chase. Player 0 sits on the paper side and plays black stones; player 1 sits on the
 * ink side and plays white ones. Lines on the table are drawn "inverse": ink where the ground is paper and paper
 * where it is ink, so one line reads on both sides.
 */
object Look {
    const val PAPER = 0xFFF1ECE2.toInt()
    const val PAPER_DEEP = 0xFFE3DCCF.toInt()
    const val INK = 0xFF121214.toInt()
    const val INK_LIFT = 0xFF222226.toInt()
    const val SEAL = 0xFFC4422C.toInt()
    const val SEAL_LIGHT = 0xFFE2694F.toInt()
    const val SEAL_DEEP = 0xFF9A2F1C.toInt()
    const val STONE = 0xFF8C877E.toInt()

    /** The ground colour on player [p]'s side, and the colour that reads on it. */
    fun bg(p: Int) = if (p == 0) PAPER else INK
    fun fg(p: Int) = if (p == 0) INK else PAPER

    fun alpha(c: Int, a: Float): Int {
        val aa = (((c ushr 24) and 0xFF) * a.coerceIn(0f, 1f)).toInt()
        return (aa shl 24) or (c and 0xFFFFFF)
    }

    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(s: Int) = ((a shr s and 0xFF) * (1 - t) + (b shr s and 0xFF) * t).toInt().coerceIn(0, 255)
        return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** When the phone shows the table turned round (the second phone), the light comes from the other corner. */
    var lightFlip = false

    // ------------------------------------------------------------------ the seam
    const val SEAM_AMP = 46f
    fun seamY(x: Float, w: Float = Game.W, mid: Float = Game.MID): Float =
        if (x <= 0f || x >= w) mid else mid - SEAM_AMP * sin(2 * PI * x / w).toFloat()

    private const val SEG = 48
    private const val FAR = 4000f
    /** The ink side of the game table (above the seam), stretched far past the table to fill any screen. */
    val inkXs = FloatArray(SEG + 5); val inkYs = FloatArray(SEG + 5)
    val paperXs = FloatArray(SEG + 5); val paperYs = FloatArray(SEG + 5)
    init { seamPolys(Game.W, Game.MID, inkXs, inkYs, paperXs, paperYs) }

    fun seamPolys(w: Float, mid: Float, ix: FloatArray, iy: FloatArray, px: FloatArray, py: FloatArray) {
        var k = 0
        ix[k] = -FAR; iy[k] = -FAR; k++
        ix[k] = w + FAR; iy[k] = -FAR; k++
        ix[k] = w + FAR; iy[k] = mid; k++
        for (i in SEG downTo 0) { val x = w * i / SEG; ix[k] = x; iy[k] = seamY(x, w, mid); k++ }
        ix[k] = -FAR; iy[k] = mid; k++
        k = 0
        px[k] = -FAR; py[k] = FAR; k++
        px[k] = -FAR; py[k] = mid; k++
        for (i in 0..SEG) { val x = w * i / SEG; px[k] = x; py[k] = seamY(x, w, mid); k++ }
        px[k] = w + FAR; py[k] = mid; k++
        px[k] = w + FAR; py[k] = FAR; k++
    }
    val polyN = SEG + 5

    /** Paints the table ground: paper below the seam, ink above it, filling well past the table's edges. */
    fun field(g: Gfx) {
        g.color = PAPER
        g.rect(-FAR, -FAR, Game.W + FAR, Game.H + FAR)
        g.color = INK
        g.poly(inkXs, inkYs, polyN, fill = true)
    }

    /** Draws [block] twice: in ink over the paper side and in paper over the ink side. */
    inline fun inverse(g: Gfx, block: (fg: Int, bg: Int) -> Unit) {
        g.save(); g.clipPoly(paperXs, paperYs, polyN); block(INK, PAPER); g.restore()
        g.save(); g.clipPoly(inkXs, inkYs, polyN); block(PAPER, INK); g.restore()
    }

    // ------------------------------------------------------------------ pieces
    /** A glossy stone, black for player 0 and white for player 1, with a rim that reads on either ground. */
    fun stone(g: Gfx, x: Float, y: Float, r: Float, p: Int, shadow: Boolean = true, lift: Float = 1f) {
        val l = if (lightFlip) -1f else 1f
        if (shadow) {
            g.color = alpha(0xFF000000.toInt(), 0.20f * lift)
            g.circle(x + r * 0.07f * l, y + r * 0.13f * l, r * 1.03f)
            g.color = alpha(0xFF000000.toInt(), 0.10f * lift)
            g.circle(x + r * 0.12f * l, y + r * 0.22f * l, r * 1.06f)
        }
        val fx = x - r * 0.36f * l; val fy = y - r * 0.42f * l
        if (p == 0) {
            g.radial(x, y, r, 0xFF5B5B61.toInt(), 0xFF0D0D0F.toInt(), fx, fy, r * 1.45f)
            g.radial(x, y, r * 0.98f, alpha(0xFFFFFFFF.toInt(), 0.20f), 0x00FFFFFF, fx, fy, r * 0.55f)
            g.color = alpha(PAPER, 0.42f); g.stroke = maxOf(0.5f, r * 0.05f)
            g.ring(x, y, r - g.stroke / 2)
        } else {
            g.radial(x, y, r, 0xFFFFFFFF.toInt(), 0xFFCBC4B6.toInt(), fx, fy, r * 1.5f)
            g.color = alpha(INK, 0.30f); g.stroke = maxOf(0.5f, r * 0.05f)
            g.ring(x, y, r - g.stroke / 2)
        }
    }

    /** The seal-red token both players chase: a puck, a ball, a knot. */
    fun seal(g: Gfx, x: Float, y: Float, r: Float, shadow: Boolean = true) {
        val l = if (lightFlip) -1f else 1f
        if (shadow) {
            g.color = alpha(0xFF000000.toInt(), 0.24f)
            g.circle(x + r * 0.08f * l, y + r * 0.15f * l, r * 1.04f)
        }
        g.radial(x, y, r, SEAL_LIGHT, SEAL_DEEP, x - r * 0.35f * l, y - r * 0.4f * l, r * 1.5f)
        g.color = alpha(0xFF000000.toInt(), 0.28f); g.stroke = maxOf(1.5f, r * 0.06f)
        g.ring(x, y, r - g.stroke / 2)
    }

    /** A rounded button drawn in a player's own frame; filled with [fg] when [solid]. */
    fun pill(g: Gfx, cx: Float, cy: Float, w: Float, h: Float, label: String, fgc: Int, bgc: Int, solid: Boolean,
             size: Float = h * 0.40f, face: Face = Face.BOLD) {
        if (solid) {
            g.color = fgc; g.round(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2, h / 2)
            g.color = bgc
        } else {
            g.color = fgc; g.stroke = 4f
            g.roundOutline(cx - w / 2 + 2, cy - h / 2 + 2, cx + w / 2 - 2, cy + h / 2 - 2, h / 2)
        }
        g.text(label, cx, cy, size, face)
    }

    fun inRect(x: Float, y: Float, cx: Float, cy: Float, w: Float, h: Float) =
        x >= cx - w / 2 && x <= cx + w / 2 && y >= cy - h / 2 && y <= cy + h / 2
}
