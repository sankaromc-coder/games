import com.umasankar.duo.Duo
import com.umasankar.duo.Peer
import com.umasankar.tonic.core.*

class FakeDuo : Duo {
    override var state = Duo.State.IDLE
    override val found = listOf(Peer("AMMA'S PHONE", "", 0))
    override val otherName = "NANNA'S PHONE"
    override val problem = ""
    override fun host() {}
    override fun browse() {}
    override fun join(p: Peer) {}
    override fun send(line: String) {}
    override fun poll(): String? = null
    override fun stop() {}
}

class FakePf(val saved: String? = null) : Platform {
    val store = HashMap<String, String>()
    override fun load(key: String) = if (key == "game") saved else store[key]
    override fun save(key: String, value: String?) { if (value == null) store.remove(key) else store[key] = value }
    override fun buzz(ms: Int) {}
    override fun keepAwake(on: Boolean) {}
    override fun quit() {}
    override val duo: Duo = FakeDuo()
    override val phoneName = "Pixel 7"
}

/** Rotations r (0..3) of capsule [a b]: (upright, left/bottom colour, right/top colour). */
fun shape(r: Int, a: Int, b: Int) = when (r) { 0 -> Triple(false, a, b); 1 -> Triple(true, b, a); 2 -> Triple(false, b, a); else -> Triple(true, a, b) }

/** A simple player: tries every place, prefers clearing germs, matching colours and staying low. */
fun bestMove(p: Player, rnd: java.util.Random): Pair<Int, Int> {
    var best = 0 to 3; var bs = Double.NEGATIVE_INFINITY
    for (r in 0..3) for (x in 0 until Board.COLS) {
        val (up, c1, c2) = shape(r, p.ca, p.cb)
        if (!up && x > 6) continue
        val b = Board(); b.decode(p.board.encode())
        fun fits(yy: Int) = if (up) b.free(x, yy) && b.free(x, yy - 1) else b.free(x, yy) && b.free(x + 1, yy)
        if (!fits(0)) continue
        var y = 0; while (fits(y + 1)) y++
        if (y - (if (up) 1 else 0) < 0) continue
        if (up) { b.put(x, y, Board.HALF, c1, Board.UP); b.put(x, y - 1, Board.HALF, c2, Board.DOWN) }
        else { b.put(x, y, Board.HALF, c1, Board.RIGHT); b.put(x + 1, y, Board.HALF, c2, Board.LEFT) }
        var germs = 0; var lines = 0
        while (true) { val h = b.findMatches(); if (!h.any { it }) break; lines++; germs += b.removeMatches(h).sum(); while (b.fallStep()) {} }
        var adj = 0
        val cells = if (up) listOf(Triple(x, y, c1), Triple(x, y - 1, c2)) else listOf(Triple(x, y, c1), Triple(x + 1, y, c2))
        for ((cx, cy, cc) in cells) for ((dx, dy) in listOf(0 to 1, 1 to 0, -1 to 0, 0 to -1)) {
            val nx = cx + dx; val ny = cy + dy
            if (b.inside(nx, ny) && b.kind[b.i(nx, ny)] != Board.EMPTY && b.color[b.i(nx, ny)] == cc) adj++
            else if (b.inside(nx, ny) && b.kind[b.i(nx, ny)] != Board.EMPTY) adj -= 1
        }
        val sc = germs * 60.0 + lines * 25 + adj * 6 + y * 1.5 - (if (b.stackTop() < 4) 80 else 0) + rnd.nextDouble() * 4
        if (sc > bs) { bs = sc; best = r to x }
    }
    return best
}

fun played(level: Int, caps: Int, seed: Long = 7): Player {
    val p = Player(level, Player.MED, seed)
    val rnd = java.util.Random(seed)
    var guard = 0
    var planned = -1
    while (p.capsules < caps && guard++ < 400000) {
        if (p.st == Player.St.FALLING && planned != p.capsules) {
            planned = p.capsules
            val (r, x) = bestMove(p, rnd)
            repeat(r) { p.rotate() }
            while (p.x > x) { p.press(0); p.release(0) }
            while (p.x < x) { val before = p.x; p.press(1); p.release(1); if (p.x == before) break }
            p.press(3)
        }
        if (p.st == Player.St.SPAWN) p.release(3)
        p.tick(16)
        p.events.clear()
        if (p.st == Player.St.LOST || p.st == Player.St.WON) break
    }
    p.release(3)
    var g2 = 0
    while (p.st != Player.St.FALLING && p.st != Player.St.LOST && p.st != Player.St.WON && g2++ < 10000) { p.tick(16); p.events.clear() }
    if (p.st == Player.St.FALLING) repeat(5) { p.tick(p.interval()) }
    p.events.clear()
    return p
}

fun shots(out: String, w: Int, h: Int, scale: Int, tag: String) {
    fun app(saved: String? = null) = Tonic(FakePf(saved), Mixer()).also { it.resize(w, h) }
    val t = app(Player(7, 1, 3).encode()); t.debugClock(1200)
    save(t.draw(), scale, "$out/$tag-1-title.png")
    t.debugScene(Tonic.Scene.SETUP); t.level = 7
    save(t.draw(), scale, "$out/$tag-2-setup.png")
    val g = played(7, 14)
    t.debugScene(Tonic.Scene.PLAY, Tonic.Over.NONE, g)
    save(t.draw(), scale, "$out/$tag-3-play.png")
    t.debugScene(Tonic.Scene.PLAY, Tonic.Over.PAUSE, g)
    save(t.draw(), scale, "$out/$tag-4-pause.png")
    t.debugScene(Tonic.Scene.PLAY, Tonic.Over.WON, g)
    save(t.draw(), scale, "$out/$tag-5-clear.png")
    t.debugScene(Tonic.Scene.PLAY, Tonic.Over.LOST, g)
    save(t.draw(), scale, "$out/$tag-5b-over.png")
    t.debugScene(Tonic.Scene.HELP); save(t.draw(), scale, "$out/$tag-6-help.png")
    t.helpPage = 1; save(t.draw(), scale, "$out/$tag-6b-help.png")
    t.helpPage = 2; save(t.draw(), scale, "$out/$tag-6c-help.png"); t.helpPage = 0
    t.debugScene(Tonic.Scene.SETTINGS); save(t.draw(), scale, "$out/$tag-7-settings.png")
    t.debugScene(Tonic.Scene.LOBBY); save(t.draw(), scale, "$out/$tag-8-lobby.png")
    val g2 = played(5, 10, 11)
    t.debugVs(1, 1, played(6, 12, 5).board, 17)
    t.debugScene(Tonic.Scene.VS_PLAY, Tonic.Over.NONE, g2); save(t.draw(), scale, "$out/$tag-9-twophones.png")
    t.debugScene(Tonic.Scene.VS_SETUP); save(t.draw(), scale, "$out/$tag-9b-twophones-setup.png")
    t.debugScene(Tonic.Scene.VS_PLAY, Tonic.Over.VS_ROUND, g2); save(t.draw(), scale, "$out/$tag-9c-round.png")
}
