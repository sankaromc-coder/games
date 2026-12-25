package com.umasankar.tonic.core

/** Sounds and moments the game reports; the app turns them into sound, buzz and two-player messages. */
enum class Ev { MOVE, ROTATE, BUMP, LAND, CLEAR, GERM, CHAIN, WIN, LOSE, GARBAGE_IN, SPEEDUP }

/** One player's game: the bottle, the falling capsule, timing, score and the flow from capsule to capsule. */
class Player(val level: Int, val speed: Int, seed: Long) {
    companion object {
        const val SLOW = 0; const val MED = 1; const val FAST = 2
        val SPEED_NAMES = arrayOf("SLOW", "MEDIUM", "FAST")
        private val BASE_MS = intArrayOf(1000, 700, 460)
        private val SCORE = intArrayOf(100, 200, 300)
        const val CLEAR_MS = 340
        const val FALL_MS = 85
        const val SPAWN_MS = 220
    }

    enum class St { SPAWN, FALLING, CLEARING, SETTLING, WON, LOST }

    val board = Board()
    /** Capsule colours: the same seed gives both players the same capsules. */
    val rng = Rng(seed)
    private val germRng = Rng(seed * 31 + level * 7919L + 17)
    var st = St.SPAWN
    var timer = 0
    var score = 0
    var capsules = 0

    // The falling capsule: half A at (x, y); o = 0 means B is to the right, o = 1 means B is above A.
    var x = 3; var y = 0; var o = 0
    var ca = 0; var cb = 0
    var nextA = 0; var nextB = 0

    var hit: BooleanArray? = null
    var chain = 0
    private var turnGermIndex = 0
    private val turnLines = ArrayList<Int>()
    val events = ArrayList<Ev>()
    /** Colours of lines cleared in the last finished turn, to send to the other player. */
    var attack: List<Int> = emptyList()
    private val garbageIn = ArrayList<Int>()
    var lastClearGerms = 0

    // input
    var downHeld = false
    private var leftHeld = false; private var rightHeld = false
    private var repeatT = 0
    private var gravT = 0

    var germsAtStart = 0

    init {
        board.placeGerms(level, germRng)
        germsAtStart = board.germsLeft()
        rollNext()
    }

    private fun rollNext() { nextA = rng.below(3); nextB = rng.below(3) }

    fun interval(): Int {
        val steps = capsules / 10
        var ms = BASE_MS[speed].toDouble()
        repeat(steps) { ms *= 0.93 }
        return maxOf(ms.toInt(), 110)
    }

    fun danger() = board.stackTop() <= 3
    fun germs() = board.germsLeft()

    fun cellsOf(): IntArray = if (o == 0) intArrayOf(x, y, x + 1, y) else intArrayOf(x, y, x, y - 1)

    private fun fits(nx: Int, ny: Int, no: Int): Boolean =
        if (no == 0) board.free(nx, ny) && board.free(nx + 1, ny) else board.free(nx, ny) && board.free(nx, ny - 1)

    // ---- input ----
    fun press(b: Int) { // 0 left 1 right 2 rotate 3 down
        if (st != St.FALLING) { if (b == 3) downHeld = true; if (b == 0) leftHeld = true; if (b == 1) rightHeld = true; return }
        when (b) {
            0 -> { leftHeld = true; repeatT = -170; shift(-1) }
            1 -> { rightHeld = true; repeatT = -170; shift(1) }
            2 -> rotate()
            3 -> { downHeld = true; gravT = interval() }
        }
    }

    fun release(b: Int) {
        when (b) { 0 -> leftHeld = false; 1 -> rightHeld = false; 3 -> downHeld = false }
    }

    private fun shift(d: Int) {
        if (fits(x + d, y, o)) { x += d; events.add(Ev.MOVE) } else events.add(Ev.BUMP)
    }

    fun rotate() {
        if (st != St.FALLING) return
        if (o == 0) {
            // [A B] turns upright: A on top, B below, in A's column.
            if (fits(x, y, 1)) { val t = ca; ca = cb; cb = t; o = 1; events.add(Ev.ROTATE) }
            else events.add(Ev.BUMP)
        } else {
            // Upright turns flat: the top half goes to the right.
            when {
                fits(x, y, 0) -> { o = 0; events.add(Ev.ROTATE) }
                fits(x - 1, y, 0) -> { x -= 1; o = 0; events.add(Ev.ROTATE) }
                else -> events.add(Ev.BUMP)
            }
        }
    }

    // ---- time ----
    fun tick(ms: Int) {
        when (st) {
            St.SPAWN -> { timer += ms; if (timer >= SPAWN_MS) spawn() }
            St.FALLING -> {
                if (leftHeld || rightHeld) {
                    repeatT += ms
                    while (repeatT >= 80) { repeatT -= 80; shift(if (leftHeld) -1 else 1) }
                }
                gravT += ms
                val iv = if (downHeld) minOf(45, interval()) else interval()
                while (gravT >= iv && st == St.FALLING) { gravT -= iv; gravity() }
            }
            St.CLEARING -> { timer += ms; if (timer >= CLEAR_MS) afterClear() }
            St.SETTLING -> {
                timer += ms
                while (timer >= FALL_MS && st == St.SETTLING) { timer -= FALL_MS; if (!board.fallStep()) resolve() }
            }
            else -> {}
        }
    }

    private fun spawn() {
        ca = nextA; cb = nextB; rollNext()
        x = 3; y = 0; o = 0
        gravT = 0
        if (!fits(x, y, o)) { st = St.LOST; events.add(Ev.LOSE); return }
        st = St.FALLING
        turnGermIndex = 0; chain = 0; turnLines.clear()
    }

    private fun gravity() {
        if (fits(x, y + 1, o)) { y++; return }
        lock()
    }

    private fun lock() {
        val c = cellsOf()
        if (c[1] < 0 || c[3] < 0) { st = St.LOST; events.add(Ev.LOSE); return }
        if (o == 0) { board.put(x, y, Board.HALF, ca, Board.RIGHT); board.put(x + 1, y, Board.HALF, cb, Board.LEFT) }
        else { board.put(x, y, Board.HALF, ca, Board.UP); board.put(x, y - 1, Board.HALF, cb, Board.DOWN) }
        capsules++
        if (capsules % 10 == 0 && interval() > 110) events.add(Ev.SPEEDUP)
        events.add(Ev.LAND)
        resolve()
    }

    /** Checks for lines; clears them, or, when the bottle is still, finishes the turn. */
    private fun resolve() {
        val h = board.findMatches()
        if (h.any { it }) {
            hit = h
            chain++
            turnLines.addAll(board.lineColours(h))
            var germs = 0
            for (j in h.indices) if (h[j] && board.kind[j] == Board.GERM) germs++
            lastClearGerms = germs
            events.add(if (chain > 1) Ev.CHAIN else Ev.CLEAR)
            if (germs > 0) events.add(Ev.GERM)
            st = St.CLEARING; timer = 0
            return
        }
        // Still: let any incoming pieces drop before the next capsule.
        if (garbageIn.isNotEmpty()) {
            dropGarbage(); st = St.SETTLING; timer = 0; return
        }
        attack = if (turnLines.size >= 2) turnLines.take(4) else emptyList()
        turnLines.clear()
        if (board.germsLeft() == 0) { st = St.WON; events.add(Ev.WIN); return }
        st = St.SPAWN; timer = 0
    }

    private fun afterClear() {
        val h = hit ?: return
        val germs = board.removeMatches(h)
        val n = germs.sum()
        repeat(n) {
            score += SCORE[speed] * (1 shl minOf(turnGermIndex, 5))
            turnGermIndex++
        }
        hit = null
        st = St.SETTLING; timer = 0
    }

    fun receive(colours: List<Int>) { garbageIn.addAll(colours); events.add(Ev.GARBAGE_IN) }

    private fun dropGarbage() {
        val cols = (0 until Board.COLS).toMutableList()
        for (c in garbageIn.take(4)) {
            if (cols.isEmpty()) break
            val col = cols.removeAt(rng.below(cols.size))
            if (board.empty(col, 0)) board.put(col, 0, Board.HALF, c, Board.NONE)
        }
        garbageIn.clear()
    }

    fun pendingGarbage() = garbageIn.size

    // ---- saving (only between capsules) ----
    fun canSave() = st == St.SPAWN || st == St.FALLING

    fun encode(): String = listOf(level, speed, score, capsules, rng.state, if (st == St.FALLING) ca else nextA,
        if (st == St.FALLING) cb else nextB, if (st == St.FALLING) nextA else -1, if (st == St.FALLING) nextB else -1,
        germsAtStart, board.encode()).joinToString(";")

    fun restore(s: String): Boolean {
        val p = s.split(";")
        if (p.size != 11) return false
        return try {
            score = p[2].toInt(); capsules = p[3].toInt(); rng.state = p[4].toLong()
            germsAtStart = p[9].toInt()
            if (!board.decode(p[10])) return false
            // The capsule that was falling (or about to) comes again first.
            nextA = p[5].toInt(); nextB = p[6].toInt()
            st = St.SPAWN; timer = 0
            true
        } catch (e: NumberFormatException) { false }
    }
}
