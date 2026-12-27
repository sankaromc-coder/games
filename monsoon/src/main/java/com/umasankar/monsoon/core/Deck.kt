package com.umasankar.monsoon.core

/**
 * The touch controls, drawn in game pixels like everything else: a quiet black deck with white outlined
 * buttons that fill in white while pressed. Over the playfield (no room for a deck) they are see-through.
 */
object Deck {
    private val RIM = Pix.rgb(236, 234, 228)
    private val FACE = Pix.rgb(38, 38, 42)
    private val FACE_LO = Pix.rgb(28, 28, 31)
    private val LABEL = Pix.rgb(150, 148, 144)
    private val EDGE = Pix.rgb(52, 52, 58)
    private val SEED_DARK = Pix.rgb(96, 168, 40)
    private val SEED_MID = Pix.rgb(184, 240, 72)
    private val SEED_LIGHT = Pix.rgb(232, 255, 168)

    fun draw(p: Pix, l: Layout, input: Input, playing: Boolean) {
        p.reset()
        when (l.mode) {
            Layout.Mode.BOTTOM -> {
                val top = l.py + l.ph
                p.rect(0, top, l.lw, 1, EDGE)
                texture(p, 0, top + 1, l.lw, l.lh - top - 1)
                if (l.py > 0) texture(p, 0, 0, l.lw, l.py)
            }
            Layout.Mode.SIDES -> {
                texture(p, 0, 0, l.px, l.lh)
                texture(p, l.px + l.pw, 0, l.lw - l.px - l.pw, l.lh)
                p.rect(l.px - 1, 0, 1, l.lh, EDGE)
                p.rect(l.px + l.pw, 0, 1, l.lh, EDGE)
            }
            Layout.Mode.OVERLAY -> {
                if (l.py > 0) texture(p, 0, 0, l.lw, l.py)
                val b = l.py + l.ph
                if (b < l.lh) texture(p, 0, b, l.lw, l.lh - b)
            }
        }
        val see = l.mode == Layout.Mode.OVERLAY
        for (btn in l.buttons.values) button(p, btn, input.isDown(btn.b), see, l.mode != Layout.Mode.SIDES || btn.b == Btn.PAUSE)
        if (l.mode == Layout.Mode.BOTTOM && l.lh - (l.py + l.ph) > 84) {
            val j = l.buttons[Btn.JUMP]!!
            val t = l.buttons[Btn.THROW]!!
            Font.center(p, "JUMP", j.cx, j.cy + j.r + 4, LABEL)
            Font.center(p, "THROW", t.cx, t.cy + t.r + 4, LABEL)
        }
    }

    /** A faint woven pattern so the black reads as a surface, not a hole. */
    private fun texture(p: Pix, x: Int, y: Int, w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        p.rect(x, y, w, h, Game.DECK)
        for (yy in y until y + h step 3) for (xx in x + ((yy / 3) % 2) * 3 until x + w step 6) p.dot(xx, yy, FACE_LO)
    }

    private fun button(p: Pix, b: Button, down: Boolean, see: Boolean, @Suppress("UNUSED_PARAMETER") wide: Boolean) {
        val r = b.r
        if (see) {
            if (down) p.disc(b.cx, b.cy, r, RIM) else for (dy in -r..r) for (dx in -r..r) {
                if (dx * dx + dy * dy <= r * r && ((dx + dy) and 1) == 0) p.dot(b.cx + dx, b.cy + dy, INK)
            }
            p.ring(b.cx, b.cy, r, 1, RIM)
        } else {
            p.disc(b.cx, b.cy + 1, r, Pix.rgb(8, 8, 9))
            p.disc(b.cx, b.cy, r, if (down) RIM else FACE)
            p.ring(b.cx, b.cy, r, if (r > 12) 2 else 1, RIM)
        }
        val ic = if (down) INK else RIM
        val s = maxOf(4, r / 3)
        when (b.b) {
            Btn.LEFT -> tri(p, b.cx + s / 2, b.cy, s, -1, ic)
            Btn.RIGHT -> tri(p, b.cx - s / 2, b.cy, s, 1, ic)
            Btn.JUMP -> { chevron(p, b.cx, b.cy - s / 3, s, ic); chevron(p, b.cx, b.cy + s / 2, s, ic) }
            Btn.THROW -> {
                // the sling seed, glowing, with its trail
                val rr = maxOf(3, s / 2 + 1)
                val cx = b.cx + rr / 2
                p.disc(cx, b.cy, rr + 1, if (down) INK else SEED_DARK)
                p.disc(cx, b.cy, rr, SEED_MID)
                p.disc(cx, b.cy, maxOf(1, rr / 2), SEED_LIGHT)
                p.dot(cx, b.cy, WHITE)
                for (k in 0..2) p.rect(cx - rr - 4 - k * 4, b.cy - 1 + (k % 2) * 2, 2, 1, ic)
            }
            Btn.PAUSE -> { p.rect(b.cx - 3, b.cy - 3, 2, 7, ic); p.rect(b.cx + 1, b.cy - 3, 2, 7, ic) }
        }
    }

    /** A solid triangle pointing left (-1) or right (1), its tip at x0 + s * dir. */
    private fun tri(p: Pix, x0: Int, cy: Int, s: Int, dir: Int, c: Int) {
        for (i in 0..s) {
            val h = s - i
            p.rect(x0 + i * dir - if (dir < 0) 0 else 0, cy - h, 1, h * 2 + 1, c)
        }
    }

    private fun chevron(p: Pix, cx: Int, cy: Int, s: Int, c: Int) {
        for (i in 0..s) {
            p.rect(cx - i, cy + i, 2, 2, c)
            p.rect(cx + i - 1, cy + i, 2, 2, c)
        }
    }
}
