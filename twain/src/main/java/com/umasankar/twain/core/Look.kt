package com.umasankar.twain.core

import kotlin.math.PI
import kotlin.math.sin

/**
 * Everything about how Twain looks, in one place. Each player owns one half of the table and one colour; the thing
 * both players chase (puck, ball, knot) has a colour of its own. Lines on the table are drawn in the colour that
 * reads on whichever half they cross. A [Theme] fills in the colours, the pieces' finish and the fonts.
 */
class Theme(
    val name: String,
    /** Each half's ground, and the colour that reads on it. */
    val ground: IntArray,
    val ink: IntArray,
    /** Each player's pieces: body, its darker edge, and a lighter top. */
    val piece: IntArray,
    val pieceDeep: IntArray,
    val pieceLight: IntArray,
    val token: Int, val tokenLight: Int, val tokenDeep: Int, val onToken: Int,
    val dark: Int, val light: Int, val light2: Int, val dim: Int,
    /** Pieces as stickers: a hard outline in [dark] and a solid offset shadow; otherwise soft glossy stones. */
    val sticker: Boolean,
    /** Printed look: a fine speckle over the table and slightly off-register shadows. */
    val grain: Boolean,
    /** Menu colours: the band at the top, its words, and the tiles' grounds and words in turn. */
    val band: Int, val onBand: Int,
    val tiles: IntArray, val onTiles: IntArray,
    /** Display, text and bold font files in assets/fonts. */
    val fonts: Array<String>,
    /** Lines a player draws (light trails) in that player's own colour, instead of the colour of the ground. */
    val teamLines: Boolean = false,
    /** Faces on the round characters (the sumo stones). */
    val faces: Boolean = false,
)

/**
 * One game's playing area: the court's own colours, the colour around it on the screen, and the colour of its
 * lines and words. A court is drawn as a board with a dark edge, so it always stands apart from the screen.
 */
class Court(val court: Int, val surround: Int, val ink: Int, val token: Int? = null)

object Themes {
    private fun c(v: Long) = v.toInt()

    /** The first look: ink and paper, one seal red. */
    val CLASSIC = Theme(
        "Ink", ground = intArrayOf(c(0xFFF1ECE2), c(0xFF121214)), ink = intArrayOf(c(0xFF121214), c(0xFFF1ECE2)),
        piece = intArrayOf(c(0xFF1A1A1D), c(0xFFE9E3D7)), pieceDeep = intArrayOf(c(0xFF0D0D0F), c(0xFFCBC4B6)), pieceLight = intArrayOf(c(0xFF5B5B61), c(0xFFFFFFFF)),
        token = c(0xFFC4422C), tokenLight = c(0xFFE2694F), tokenDeep = c(0xFF9A2F1C), onToken = c(0xFFF1ECE2),
        dark = c(0xFF121214), light = c(0xFFF1ECE2), light2 = c(0xFFE3DCCF), dim = c(0xFF8C877E),
        sticker = false, grain = false,
        band = c(0xFF121214), onBand = c(0xFFF1ECE2),
        tiles = intArrayOf(c(0xFF121214), c(0xFFE3DCCF)), onTiles = intArrayOf(c(0xFFF1ECE2), c(0xFF121214)),
        fonts = arrayOf("newsreader_display.ttf", "atkinson_medium.ttf", "atkinson_bold.ttf"),
    )

    /** Pop: a coral half and a cobalt half, sticker pieces with a plum outline, a sunflower ball. */
    val POP = Theme(
        "Pop", ground = intArrayOf(c(0xFFFF7452), c(0xFF3D5BF5)), ink = intArrayOf(c(0xFFFFF3E0), c(0xFFFFF3E0)),
        piece = intArrayOf(c(0xFFFF4F2E), c(0xFF2440D8)), pieceDeep = intArrayOf(c(0xFFD9381C), c(0xFF1A2FB0)), pieceLight = intArrayOf(c(0xFFFFA48C), c(0xFF8EA2FF)),
        token = c(0xFFFFCF2E), tokenLight = c(0xFFFFE57A), tokenDeep = c(0xFFE8A800), onToken = c(0xFF22183F),
        dark = c(0xFF22183F), light = c(0xFFFFF3E0), light2 = c(0xFFFFE7C2), dim = c(0xFFB9B2D9),
        sticker = true, grain = false,
        band = c(0xFF3D5BF5), onBand = c(0xFFFFF3E0),
        tiles = intArrayOf(c(0xFFFF7452), c(0xFF3D5BF5), c(0xFFFFCF2E), c(0xFF22183F)),
        onTiles = intArrayOf(c(0xFFFFF3E0), c(0xFFFFF3E0), c(0xFF22183F), c(0xFFFFF3E0)),
        fonts = arrayOf("bricolage_display.ttf", "bricolage_text.ttf", "bricolage_bold.ttf"),
    )

    /**
     * Court: a clean, flat playing field in one fresh green with white lines; tomato and blue players as
     * flat pieces with a navy outline and a solid shadow; a sunny ball. The menu stays Pop.
     */
    val COURT = Theme(
        "Court", ground = intArrayOf(c(0xFF4DBE7A), c(0xFF4DBE7A)), ink = intArrayOf(c(0xFFFFFFFF), c(0xFFFFFFFF)),
        piece = intArrayOf(c(0xFFFF5C4D), c(0xFF3D8BFF)), pieceDeep = intArrayOf(c(0xFFD9402F), c(0xFF2A6AD9)), pieceLight = intArrayOf(c(0xFFFFA59A), c(0xFF9CC4FF)),
        token = c(0xFFFFCB2F), tokenLight = c(0xFFFFE27D), tokenDeep = c(0xFFE5A400), onToken = c(0xFF1E2544),
        dark = c(0xFF1E2544), light = c(0xFFFFFFFF), light2 = c(0xFFE9F7EE), dim = c(0xFF9FD8B4),
        sticker = true, grain = false,
        band = c(0xFF3D5BF5), onBand = c(0xFFFFF3E0),
        tiles = intArrayOf(c(0xFFFF7452), c(0xFF3D5BF5), c(0xFFFFCF2E), c(0xFF22183F)),
        onTiles = intArrayOf(c(0xFFFFF3E0), c(0xFFFFF3E0), c(0xFF22183F), c(0xFFFFF3E0)),
        fonts = arrayOf("bricolage_display.ttf", "bricolage_text.ttf", "bricolage_bold.ttf"),
        teamLines = true, faces = true,
    )

    /** Each game's own court, picked for that game, in menu order. */
    val COURTS: Array<Court> = arrayOf(
        Court(c(0xFFEAF5FF), c(0xFF1F3B70), c(0xFF3A6CB0)),                    // Glide: an ice table
        Court(c(0xFF2C9C8E), c(0xFFFFB04A), c(0xFFFFFFFF)),                    // Rally: a teal table
        Court(c(0xFFF6D48C), c(0xFF5B3A8C), c(0xFF7A4A1E), token = c(0xFFE8432E)), // Draw: sand at dusk
        Court(c(0xFF79C966), c(0xFF8CD3FF), c(0xFFFFFFFF)),                    // Tug: a meadow under sky
        Court(c(0xFFEDC48A), c(0xFF3B2A5C), c(0xFF6B3B17)),                    // Sumo: a clay ring
        Court(c(0xFFCFCB8E), c(0xFF34402A), c(0xFF555227)),                    // Tanks: dry ground
        Court(c(0xFFEAF7F1), c(0xFF1F7A7A), c(0xFF2E7D6B)),                    // Trails: a pale grid
        Court(c(0xFF4DBE7A), c(0xFF1E5E3B), c(0xFFFFFFFF)),                    // Flick: a pitch
        Court(c(0xFFB3A3F5), c(0xFF2B2560), c(0xFFFFFFFF)),                    // Laps: a lavender infield
        Court(c(0xFF7B61FF), c(0xFFFFD84D), c(0xFFFFFFFF)),                    // Sharp: a violet board
    )

    /** Riso: two inks on cream paper, fluorescent pink against blue, a yellow ball, printed speckle. */
    val RISO = Theme(
        "Riso", ground = intArrayOf(c(0xFFFBDDE9), c(0xFFD9E8F7)), ink = intArrayOf(c(0xFFD81B7A), c(0xFF0A5CA8)),
        piece = intArrayOf(c(0xFFFF48A8), c(0xFF0078C8)), pieceDeep = intArrayOf(c(0xFFD81B7A), c(0xFF0A5CA8)), pieceLight = intArrayOf(c(0xFFFF8DC8), c(0xFF4FA3E0)),
        token = c(0xFFFFDD00), tokenLight = c(0xFFFFEB5C), tokenDeep = c(0xFFE0B800), onToken = c(0xFF23215E),
        dark = c(0xFF23215E), light = c(0xFFF6EFE4), light2 = c(0xFFEFE4D2), dim = c(0xFFB7AFC9),
        sticker = false, grain = true,
        band = c(0xFFFF48A8), onBand = c(0xFFF6EFE4),
        tiles = intArrayOf(c(0xFFFFD4E8), c(0xFFD3E6F8), c(0xFFFFF1A6), c(0xFF23215E)),
        onTiles = intArrayOf(c(0xFFD81B7A), c(0xFF0A5CA8), c(0xFF23215E), c(0xFFF6EFE4)),
        fonts = arrayOf("bricolage_display.ttf", "bricolage_text.ttf", "bricolage_bold.ttf"),
    )
}

object Look {
    /** The look in use. Set once, before anything is drawn. */
    var theme: Theme = Themes.COURT
    /** The look of the menus around the games. */
    var menuTheme: Theme = Themes.POP

    /** Runs [block] with the menu's look in place. */
    inline fun <T> menu(block: () -> T): T { val keep = theme; val kc = court; theme = menuTheme; court = null; try { return block() } finally { theme = keep; court = kc } }

    // older names, kept so drawing code reads plainly: the darkest and lightest neutrals and the shared token
    val PAPER get() = theme.light
    val PAPER_DEEP get() = theme.light2
    val INK get() = theme.dark
    val SEAL get() = token
    val SEAL_LIGHT get() = theme.tokenLight
    val SEAL_DEEP get() = theme.tokenDeep
    val STONE get() = theme.dim
    val ON_SEAL get() = theme.onToken

    /** The accent in menu emblems; set per tile so it never vanishes into the tile. */
    var iconAccent: Int = 0

    /** The court of the game being drawn, when the theme gives each game its own. */
    var court: Court? = null
    fun useCourt(id: Int) { court = if (theme.teamLines) Themes.COURTS.getOrNull(id) else null }

    /** The ground colour on player [p]'s side, and the colour that reads on it. */
    fun bg(p: Int) = court?.court ?: theme.ground[p]
    fun fg(p: Int) = court?.ink ?: theme.ink[p]
    /** The shared token's colour in this game. */
    val token: Int get() = court?.token ?: theme.token

    /** The board's edge, a little inside the table so the screen shows round it. */
    const val BOARD = 12f
    fun inBoard(g: Gfx) { if (court != null) g.clipRect(BOARD, BOARD, Game.W - BOARD, Game.H - BOARD) }
    fun piece(p: Int) = theme.piece[p]
    fun pieceDeep(p: Int) = theme.pieceDeep[p]
    fun pieceLight(p: Int) = theme.pieceLight[p]
    /** The edge drawn round a player's piece so it reads on either half. */
    fun pieceRim(p: Int) = if (theme.sticker) theme.dark else if (theme.grain) alpha(theme.dark, 0.25f) else if (p == 0) alpha(theme.light, 0.42f) else alpha(theme.dark, 0.30f)

    /** [c] made lighter (k > 0) or darker (k < 0). */
    fun shade(c: Int, k: Float): Int {
        fun ch(v: Int) = (if (k >= 0) v + (255 - v) * k else v * (1 + k)).toInt().coerceIn(0, 255)
        return (c and 0xFF000000.toInt()) or (ch((c shr 16) and 0xFF) shl 16) or (ch((c shr 8) and 0xFF) shl 8) or ch(c and 0xFF)
    }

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

    /** Paints the table ground: player 0's half below the seam, player 1's above it, past the table's edges. */
    fun field(g: Gfx) {
        val ct = court
        if (ct != null) { board(g, ct); return }
        g.color = bg(0)
        g.rect(-FAR, -FAR, Game.W + FAR, Game.H + FAR)
        if (bg(1) != bg(0)) { g.color = bg(1); g.poly(inkXs, inkYs, polyN, fill = true) }
        else {
            // one court: wide mown bands, the faintest change of shade
            g.color = alpha(0xFF000000.toInt(), 0.035f)
            var y = -FAR; var k = 0
            while (y < Game.H + FAR) { if (k % 2 == 0) g.rect(-FAR, y, Game.W + FAR, y + 250f); y += 250f; k++ }
        }
        if (theme.grain) speckle(g)
    }

    /** A game's own court: the screen round it, then the board with a soft tint for each player's half. */
    private fun board(g: Gfx, ct: Court) {
        val b = BOARD
        g.color = ct.court; g.round(b, b, Game.W - b, Game.H - b, 46f)
        g.save(); g.clipRect(b, b, Game.W - b, Game.H - b)
        for (p in 0..1) {
            g.save(); g.clipPoly(if (p == 0) paperXs else inkXs, if (p == 0) paperYs else inkYs, polyN)
            g.color = alpha(theme.piece[p], 0.07f); g.rect(-FAR, -FAR, Game.W + FAR, Game.H + FAR)
            g.restore()
        }
        // the soft S between the two halves, as a dashed line
        g.color = alpha(ct.ink, 0.35f); g.stroke = 5f
        var px = b; var py = seamY(b); var k = 0
        val n = 60
        for (s in 1..n) { val x = b + (Game.W - 2 * b) * s / n; val y = seamY(x); if (k % 2 == 0) g.line(px, py, x, y); px = x; py = y; k++ }
        g.restore()
    }

    /** The screen round a game's board, with the board's shadow on it. Nothing when the game has no court. */
    fun surround(g: Gfx) {
        val ct = court ?: return
        val b = BOARD
        g.color = ct.surround; g.rect(-FAR, -FAR, Game.W + FAR, Game.H + FAR)
        val l = if (lightFlip) -1f else 1f
        g.color = alpha(theme.dark, 0.35f); g.round(b + 8 * l, b + 14 * l, Game.W - b + 8 * l, Game.H - b + 14 * l, 46f)
        g.color = ct.court; g.round(b, b, Game.W - b, Game.H - b, 46f)
    }

    /** The board's bold edge, drawn last so nothing in play crosses it. */
    fun boardEdge(g: Gfx) {
        if (court == null) return
        g.color = theme.dark; g.stroke = 9f; g.roundOutline(BOARD, BOARD, Game.W - BOARD, Game.H - BOARD, 46f)
    }

    /** A printed speckle: tiny dots of each half's ink, laid out the same way every time. */
    private fun speckle(g: Gfx) {
        val r = kotlin.random.Random(41)
        for (p in 0..1) {
            g.save(); g.clipPoly(if (p == 0) paperXs else inkXs, if (p == 0) paperYs else inkYs, polyN)
            g.color = alpha(fg(p), 0.07f)
            repeat(2600) { g.circle(r.nextFloat() * (Game.W + 200) - 100, r.nextFloat() * (Game.H + 400) - 200, 1.2f + r.nextFloat() * 1.8f) }
            g.restore()
        }
    }

    /** Draws [block] twice: in each half's own reading colour, clipped to that half. */
    inline fun inverse(g: Gfx, block: (fg: Int, bg: Int) -> Unit) {
        g.save(); g.clipPoly(paperXs, paperYs, polyN); block(fg(0), bg(0)); g.restore()
        g.save(); g.clipPoly(inkXs, inkYs, polyN); block(fg(1), bg(1)); g.restore()
    }

    // ------------------------------------------------------------------ pieces
    /** A player's round piece: a glossy stone, a sticker or a printed disc, as the theme says. */
    fun stone(g: Gfx, x: Float, y: Float, r: Float, p: Int, shadow: Boolean = true, lift: Float = 1f) =
        disc(g, x, y, r, piece(p), pieceLight(p), pieceDeep(p), pieceRim(p), shadow, lift, p)

    /** The token both players chase: a puck, a ball, a knot. */
    fun seal(g: Gfx, x: Float, y: Float, r: Float, shadow: Boolean = true) =
        disc(g, x, y, r, token, court?.token?.let { shade(it, 0.25f) } ?: theme.tokenLight, court?.token?.let { shade(it, -0.3f) } ?: theme.tokenDeep, if (theme.sticker) theme.dark else alpha(0xFF000000.toInt(), 0.28f), shadow, 1f, -1)

    private fun disc(g: Gfx, x: Float, y: Float, r: Float, body: Int, hi: Int, deep: Int, rim: Int, shadow: Boolean, lift: Float, p: Int) {
        val l = if (lightFlip) -1f else 1f
        val t = theme
        when {
            t.sticker -> {
                // a sticker: solid offset shadow, flat body with a lighter cap, plum outline, a glint
                val ow = maxOf(1.2f, r * 0.11f)
                if (shadow) { g.color = alpha(t.dark, 0.38f * lift); g.circle(x + r * 0.10f * l, y + r * 0.16f * l, r) }
                g.color = deep; g.circle(x, y, r)
                g.color = body; g.circle(x - r * 0.04f * l, y - r * 0.07f * l, r * 0.9f)
                g.color = alpha(hi, 0.9f); g.stroke = r * 0.13f; g.arc(x, y, r * 0.62f, if (l > 0) 200f else 20f, 70f)
                g.color = rim; g.stroke = ow; g.ring(x, y, r - ow / 2)
            }
            t.grain -> {
                // printed: flat ink, a second pass a little off register, paper showing through the middle
                if (shadow) { g.color = alpha(if (p == 1) t.piece[0] else t.piece[1], 0.45f * lift); g.circle(x + r * 0.09f * l, y + r * 0.11f * l, r) }
                g.color = body; g.circle(x, y, r)
                g.color = alpha(deep, 0.55f); g.stroke = maxOf(1f, r * 0.09f); g.ring(x, y, r * 0.95f)
                g.color = alpha(t.light, 0.35f); g.circle(x - r * 0.3f * l, y - r * 0.34f * l, r * 0.22f)
            }
            else -> {
                if (shadow) {
                    g.color = alpha(0xFF000000.toInt(), 0.20f * lift); g.circle(x + r * 0.07f * l, y + r * 0.13f * l, r * 1.03f)
                    g.color = alpha(0xFF000000.toInt(), 0.10f * lift); g.circle(x + r * 0.12f * l, y + r * 0.22f * l, r * 1.06f)
                }
                val fx = x - r * 0.36f * l; val fy = y - r * 0.42f * l
                g.radial(x, y, r, hi, deep, fx, fy, r * 1.45f)
                if (p == 0) g.radial(x, y, r * 0.98f, alpha(0xFFFFFFFF.toInt(), 0.20f), 0x00FFFFFF, fx, fy, r * 0.55f)
                g.color = rim; g.stroke = maxOf(0.5f, r * 0.05f); g.ring(x, y, r - g.stroke / 2)
            }
        }
    }

    /** A small face on a round character, looking along (dx, dy); [mood] 0 calm, 1 pushing, 2 dizzy. */
    fun face(g: Gfx, x: Float, y: Float, r: Float, dx: Float, dy: Float, mood: Int) {
        if (!theme.faces) return
        val ex = x + dx * r * 0.22f; val ey = y + dy * r * 0.22f
        val d = theme.dark
        g.color = d
        if (mood == 2) {
            g.stroke = r * 0.07f
            for (s in listOf(-1f, 1f)) { val cx = ex + s * r * 0.26f; val cy = ey - r * 0.1f; g.line(cx - r * 0.08f, cy - r * 0.08f, cx + r * 0.08f, cy + r * 0.08f); g.line(cx - r * 0.08f, cy + r * 0.08f, cx + r * 0.08f, cy - r * 0.08f) }
        } else {
            g.circle(ex - r * 0.26f, ey - r * 0.1f, r * 0.09f); g.circle(ex + r * 0.26f, ey - r * 0.1f, r * 0.09f)
            if (mood == 1) { g.stroke = r * 0.07f; g.line(ex - r * 0.4f, ey - r * 0.3f, ex - r * 0.14f, ey - r * 0.22f); g.line(ex + r * 0.4f, ey - r * 0.3f, ex + r * 0.14f, ey - r * 0.22f) }
        }
        g.stroke = r * 0.07f
        if (mood == 1) g.line(ex - r * 0.12f, ey + r * 0.22f, ex + r * 0.12f, ey + r * 0.22f)
        else g.arc(ex, ey + r * 0.08f, r * 0.16f, 20f, 140f)
    }

    /** The colour of a cast shadow: soft black, or a solid plum for stickers. */
    fun shadow(a: Float = 0.22f) = if (theme.sticker) alpha(theme.dark, a * 1.6f) else alpha(0xFF000000.toInt(), a)

    /** A player's long piece (a paddle, a tank's hull, a car), in the theme's finish. Drawn in the current frame. */
    fun bar(g: Gfx, l: Float, t: Float, r: Float, b: Float, rad: Float, p: Int, shadowDx: Float = 4f, shadowDy: Float = 7f) {
        val k = if (lightFlip) -1f else 1f
        g.color = shadow(0.22f); g.round(l + shadowDx * k, t + shadowDy * k, r + shadowDx * k, b + shadowDy * k, rad)
        if (theme.sticker) { g.color = pieceDeep(p); g.round(l, t, r, b, rad); g.color = piece(p); g.round(l, t, r, b - (b - t) * 0.16f, rad) }
        else { g.color = piece(p); g.round(l, t, r, b, rad) }
        g.color = alpha(pieceLight(p), if (theme.sticker) 0.85f else 0.45f)
        val h = (b - t)
        g.round(l + minOf(14f, (r - l) * 0.12f), t + h * 0.14f, r - minOf(14f, (r - l) * 0.12f), t + h * 0.38f, h * 0.12f)
        val w = if (theme.sticker) maxOf(2.5f, h * 0.12f) else 2.5f
        g.color = pieceRim(p); g.stroke = w; g.roundOutline(l + w / 2, t + w / 2, r - w / 2, b - w / 2, rad)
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
