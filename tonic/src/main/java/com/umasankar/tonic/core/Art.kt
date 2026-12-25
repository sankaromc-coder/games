package com.umasankar.tonic.core

/** Tonic's palette and pixel art. Everything is drawn here by hand, pixel by pixel; nothing is borrowed. */
object Art {
    const val INK = 0xFF0C0C0E.toInt()
    const val INK2 = 0xFF17171B.toInt()
    const val INK3 = 0xFF222228.toInt()
    const val INK4 = 0xFF34343C.toInt()
    const val PAPER = 0xFFF3EFE6.toInt()
    const val PAPER2 = 0xFFD8D2C4.toInt()
    const val PAPER3 = 0xFFB4AE9F.toInt()
    const val GREY = 0xFF77736B.toInt()
    const val GLASS = 0xFF101418.toInt()

    // Three colours, each dark / mid / light / shade. Red, yellow and blue also differ in lightness and every piece
    // carries a shape (round, pointy, square), so they can be told apart without colour.
    val DARK = intArrayOf(0xFF6E101E.toInt(), 0xFF7E4A00.toInt(), 0xFF10266E.toInt())
    val SHADE = intArrayOf(0xFFB5222E.toInt(), 0xFFDA8E00.toInt(), 0xFF1E4CC8.toInt())
    val MID = intArrayOf(0xFFE83A3E.toInt(), 0xFFFFBE10.toInt(), 0xFF306EFF.toInt())
    val LIGHT = intArrayOf(0xFFFF7A6E.toInt(), 0xFFFFDD55.toInt(), 0xFF6E9EFF.toInt())
    val HIGH = intArrayOf(0xFFFFB8A8.toInt(), 0xFFFFF3B0.toInt(), 0xFFB4CEFF.toInt())
    val TONGUE = intArrayOf(0xFFFF7A6E.toInt(), 0xFFDA8E00.toInt(), 0xFFFF7A9E.toInt())
    val NAMES = arrayOf("RED", "YELLOW", "BLUE")

    fun pal(c: Int): Map<Char, Int> = pals[c]
    private val pals = (0..2).map { c ->
        mapOf('o' to DARK[c], 'c' to MID[c], 'l' to LIGHT[c], 'd' to SHADE[c], 'h' to HIGH[c], 'm' to DARK[c], 'r' to TONGUE[c],
            'w' to PAPER, 'k' to INK, 'p' to PAPER, 'x' to INK)
    }
    val MONO = mapOf('o' to INK, 'c' to PAPER, 'l' to PAPER, 'h' to 0xFFFFFFFF.toInt(), 'd' to PAPER2, 'm' to INK, 'r' to PAPER2, 'w' to 0xFFFFFFFF.toInt(), 'k' to INK, 'p' to PAPER, 'x' to INK)
    val MONO_INV = mapOf('o' to PAPER, 'c' to INK, 'l' to INK3, 'h' to INK4, 'd' to INK2, 'm' to PAPER, 'r' to INK3, 'w' to INK4, 'k' to INK, 'p' to PAPER, 'x' to PAPER)
    val DIM = mapOf('o' to INK4, 'c' to INK3, 'l' to INK4, 'd' to INK3, 'w' to GREY, 'k' to INK, 'p' to GREY, 'x' to GREY)

    // ---- capsule halves (9 x 9 cells) ----
    val HALF_L = Sprite(
        ".........",
        "..ooooooo",
        ".ollccccc",
        "olccccccc",
        "occcccccc",
        "occcccccc",
        ".oddddddd",
        "..ooooooo",
        ".........",
    )
    val HALF_R = Sprite(
        ".........",
        "ooooooo..",
        "occcccco.",
        "occccccco",
        "occccccco",
        "occccccco",
        "oddddddo.",
        "ooooooo..",
        ".........",
    )
    // Upright: the top half is the left half turned, the bottom is the right half turned.
    val HALF_T = HALF_L.turned().mirrored()
    val HALF_B = HALF_R.turned().mirrored()
    val SINGLE = Sprite(
        ".........",
        "..ooooo..",
        ".ollccco.",
        ".olcccco.",
        ".occccco.",
        ".occccco.",
        ".odddddo.",
        "..ooooo..",
        ".........",
    )

    // Shape marks, in each colour's dark tone: red round, yellow pointy, blue square.
    val MARK = arrayOf(
        Sprite(".oo.", "oooo", "oooo", ".oo."),
        Sprite("..o..", ".ooo.", "ooooo"),
        Sprite("ooo", "ooo", "ooo"),
    )

    // ---- germs, two frames each ----
    val GERM = arrayOf(
        // Red "Fizz": round, a crown of sparks
        arrayOf(
            Sprite("..o.o.o..", "..ooooo..", ".olcccco.", "occccccco", "ocwkcwkco", "occccccco", ".occkcco.", "..ooooo..", ".o.....o."),
            Sprite(".o..o..o.", "..ooooo..", ".olcccco.", "occccccco", "ocwkcwkco", "occccccco", ".occkcco.", "..ooooo..", "o.......o"),
        ),
        // Yellow "Zing": pointy, one big eye
        arrayOf(
            Sprite("....o....", "...olo...", "..olcco..", "..owkwo..", ".occccco.", ".occkcco.", "occccccco", "ooooooooo", ".o.....o."),
            Sprite("....o....", "...olo...", "..olcco..", "..owwko..", ".occccco.", ".occkcco.", "occccccco", "ooooooooo", "o.......o"),
        ),
        // Blue "Blok": square, two feelers
        arrayOf(
            Sprite(".o.....o.", "..o...o..", "ooooooooo", "olcccccco", "ocwkcwkco", "occccccco", "occkkkcco", "ooooooooo", ".o.....o."),
            Sprite("o.......o", ".o.....o.", "ooooooooo", "olcccccco", "ocwkcwkco", "occccccco", "occckccco", "ooooooooo", "o.......o"),
        ),
    )
    /** A germ whose whole colour is cleared: eyes shut. */
    val GERM_DONE = arrayOf(
        Sprite("..o.o.o..", "..ooooo..", ".olcccco.", "occccccco", "ocxcccxco", "occccccco", ".occccco.", "..ooooo..", ".o.....o."),
        Sprite("....o....", "...olo...", "..olcco..", "..oxxxo..", ".occccco.", ".occccco.", "occccccco", "ooooooooo", ".o.....o."),
        Sprite(".o.....o.", "..o...o..", "ooooooooo", "olcccccco", "ocxcccxco", "occccccco", "occccccco", "ooooooooo", ".o.....o."),
    )

    val POP = arrayOf(
        Sprite(".........", ".........", "...l.l...", "....l....", "..lllll..", "....l....", "...l.l...", ".........", "........."),
        Sprite(".l..l..l.", "..l...l..", ".........", "l.......l", "....w....", "l.......l", ".........", "..l...l..", ".l..l..l."),
    )

    // ---- icons for the buttons (11 x 11) ----
    val ICON_LEFT = Sprite(
        "....kk.....",
        "...kkk.....",
        "..kkkk.....",
        ".kkkkkkkkkk",
        "kkkkkkkkkkk",
        "kkkkkkkkkkk",
        ".kkkkkkkkkk",
        "..kkkk.....",
        "...kkk.....",
        "....kk.....",
        "...........",
    )
    val ICON_RIGHT = ICON_LEFT.mirrored()
    val ICON_DOWN = Sprite(
        "...kkkk....",
        "...kkkk....",
        "...kkkk....",
        "...kkkk....",
        "...kkkk....",
        "kkkkkkkkkk.",
        ".kkkkkkkk..",
        "..kkkkkk...",
        "...kkkk....",
        "....kk.....",
        "...........",
    )
    val ICON_TURN = Sprite(
        "...kkkkk...",
        ".kkkkkkkk..",
        ".kk....kkk.",
        "kk......kk.",
        "kk....kkkkk",
        "kk.....kkk.",
        "kk......k..",
        "kk.........",
        ".kk.....kk.",
        ".kkkkkkkkk.",
        "...kkkkk...",
    )
    val ICON_PAUSE = Sprite(
        "kkk..kkk",
        "kkk..kkk",
        "kkk..kkk",
        "kkk..kkk",
        "kkk..kkk",
        "kkk..kkk",
        "kkk..kkk",
    )
    val NOTE = Sprite(
        "...kkkk",
        "...k..k",
        "...k..k",
        "...k..k",
        ".kkk.kk",
        "kkkkkkk",
        ".kk.kk.",
    )


    fun ink(c: Int) = mapOf('k' to c)

    private val smoothCache = HashMap<Sprite, Sprite>()
    /** The icon doubled and smoothed, for the fine (two pixels per unit) screen. */
    fun smooth(s: Sprite): Sprite = smoothCache.getOrPut(s) { s.smooth() }
}
