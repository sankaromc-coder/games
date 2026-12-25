package com.umasankar.tonic.core

import com.umasankar.duo.Duo
import com.umasankar.duo.DuoHello
import com.umasankar.duo.Peer

/** What the phone does for the game: saving, buzzing, keeping the screen on, and the Wi-Fi link. */
interface Platform {
    fun load(key: String): String?
    fun save(key: String, value: String?)
    fun buzz(ms: Int)
    fun keepAwake(on: Boolean)
    fun quit()
    val duo: Duo?
    val phoneName: String
}

/**
 * The whole game: menus, play, two-phone play, drawn into a small pixel frame. The platform calls [tick] every
 * frame, [draw] to get pixels, and the touch functions with positions in frame pixels.
 */
class Tonic(private val pf: Platform, val mixer: Mixer) {
    var W = 120; private set
    var H = 266; private set
    /** Two art pixels per layout unit: the fine pixel look. */
    val U = 2
    var frame = Frame(W * U, H * U, U); private set

    /** [w] x [h] in art pixels; the layout works in units of [U] pixels. */
    fun resize(w: Int, h: Int) { val lw = w / U; val lh = h / U; if (lw != W || lh != H) { W = lw; H = lh; frame = Frame(lw * U, lh * U, U) } }

    enum class Scene { TITLE, SETUP, PLAY, SETTINGS, HELP, LOBBY, VS_SETUP, VS_PLAY }
    enum class Over { NONE, PAUSE, WON, LOST, QUIT_ASK, VS_ROUND, VS_PAUSED_BY_THEM, VS_GONE }

    var scene = Scene.TITLE; private set
    var over = Over.NONE; private set
    private var settingsFrom = Scene.TITLE
    private var clock = 0L

    // ---- settings, kept between runs ----
    var level = 1
    var speed = Player.MED
    var track = 0           // 0 SUNNY, 1 BREEZE, 2 OFF
    var buzzOn = true
    var leftHanded = false
    var topScore = 0
    var bestLevel = 1
    var helpPage = 0

    var game: Player? = null; private set
    private var savedGame: String? = null
    private var lastSavedCaps = -1

    // ---- two phones ----
    private enum class Lobby { CHOOSE, HOSTING, BROWSING, CONNECTING }
    private var lobby = Lobby.CHOOSE
    private var myReady = false
    private var themReady = false
    private var themLevel = 1
    private var themSpeed = Player.MED
    private var myWins = 0
    private var themWins = 0
    private var roundWon = false
    private val themBoard = Board()
    private var themGerms = 0
    private var sentAt = 0L
    private var vsTrack = 0
    private var isHost = false

    init {
        pf.load("settings")?.split(";")?.let { p ->
            fun i(k: Int, d: Int) = p.getOrNull(k)?.toIntOrNull() ?: d
            level = i(0, 1).coerceIn(1, 20); speed = i(1, 1).coerceIn(0, 2); track = i(2, 0).coerceIn(0, 2)
            mixer.musicVol = i(3, 6).coerceIn(0, 10); mixer.soundVol = i(4, 8).coerceIn(0, 10)
            buzzOn = i(5, 1) == 1; leftHanded = i(6, 0) == 1; topScore = i(7, 0); bestLevel = i(8, 1)
        } ?: run { mixer.musicVol = 6; mixer.soundVol = 8 }
        savedGame = pf.load("game")
        menuMusic()
    }

    private fun saveSettings() = pf.save("settings", listOf(level, speed, track, mixer.musicVol, mixer.soundVol,
        if (buzzOn) 1 else 0, if (leftHanded) 1 else 0, topScore, bestLevel).joinToString(";"))

    // =================================================================== time
    fun tick(ms: Int) {
        val dt = ms.coerceIn(0, 100)
        clock += dt
        pollDuo()
        val g = game
        if (g != null && (scene == Scene.PLAY || scene == Scene.VS_PLAY) && over == Over.NONE) {
            g.tick(dt)
            handleEvents(g)
            mixer.tempo = if (g.danger() && g.st == Player.St.FALLING) 1.12 else 1.0
            if (scene == Scene.PLAY && g.canSave() && g.capsules != lastSavedCaps) {
                lastSavedCaps = g.capsules; savedGame = g.encode(); pf.save("game", savedGame)
            }
            if (scene == Scene.VS_PLAY && clock - sentAt > 400) {
                sentAt = clock; send("ST ${g.germs()} ${g.board.encode()}")
            }
        }
        if (mixer.songDone && (over == Over.WON || over == Over.LOST || over == Over.VS_ROUND)) mixer.songDone = false
    }

    private fun handleEvents(g: Player) {
        for (e in g.events) when (e) {
            Ev.MOVE -> mixer.sfx(Sfx.MOVE)
            Ev.ROTATE -> mixer.sfx(Sfx.ROTATE)
            Ev.BUMP -> mixer.sfx(Sfx.BUMP)
            Ev.LAND -> { mixer.sfx(Sfx.LAND); buzz(12) }
            Ev.CLEAR -> { mixer.sfx(Sfx.CLEAR); buzz(25) }
            Ev.CHAIN -> { mixer.sfx(Sfx.CHAIN); buzz(35) }
            Ev.GERM -> mixer.sfx(Sfx.GERM)
            Ev.SPEEDUP -> mixer.sfx(Sfx.SPEEDUP)
            Ev.GARBAGE_IN -> { mixer.sfx(Sfx.GARBAGE); buzz(60) }
            Ev.WIN -> onWin(g)
            Ev.LOSE -> onLose(g)
        }
        g.events.clear()
        if (scene == Scene.VS_PLAY && g.attack.isNotEmpty()) { send("AT " + g.attack.joinToString(",")); g.attack = emptyList() }
    }

    private fun buzz(ms: Int) { if (buzzOn) pf.buzz(ms) }

    private fun onWin(g: Player) {
        if (scene == Scene.VS_PLAY) { send("WIN"); endRound(true); return }
        if (g.score > topScore) topScore = g.score
        val next = g.level + 1
        if (next > bestLevel) bestLevel = next
        saveSettings()
        // Next time, Continue starts the next level with the score carried over.
        val ng = Player(next, g.speed, newSeed()); ng.score = g.score
        savedGame = ng.encode(); pf.save("game", savedGame)
        over = Over.WON
        mixer.play(Songs.CLEAR, false)
        pf.keepAwake(false)
    }

    private fun onLose(g: Player) {
        if (scene == Scene.VS_PLAY) { send("LOSE"); endRound(false); return }
        if (g.score > topScore) { topScore = g.score; saveSettings() }
        savedGame = null; pf.save("game", null)
        over = Over.LOST
        mixer.play(Songs.OVER, false)
        buzz(200)
        pf.keepAwake(false)
    }

    private fun newSeed() = System.nanoTime() xor (clock * 2654435761L)

    // =================================================================== music
    private fun menuMusic() { if (mixer.currentSong != Songs.BREEZE.id) mixer.play(Songs.BREEZE) }
    private fun gameMusic(t: Int) { mixer.tempo = 1.0; if (t >= 2) mixer.play(null) else mixer.play(Songs.TRACKS[t]) }

    // =================================================================== starting and leaving
    private fun startGame(p: Player) {
        game = p; lastSavedCaps = -1
        scene = Scene.PLAY; over = Over.NONE
        mixer.sfx(Sfx.START)
        gameMusic(track)
        pf.keepAwake(true)
    }

    fun newGame() { savedGame = null; pf.save("game", null); startGame(Player(level, speed, newSeed())) }

    fun continueGame() {
        val s = savedGame ?: return
        val p = s.split(";")
        val lv = p.getOrNull(0)?.toIntOrNull() ?: 1
        val sp = p.getOrNull(1)?.toIntOrNull() ?: 1
        val pl = Player(lv, sp, newSeed())
        if (!pl.restore(s)) { savedGame = null; pf.save("game", null); return }
        startGame(pl)
    }

    private fun toTitle() {
        scene = Scene.TITLE; over = Over.NONE; game = null
        pf.keepAwake(false)
        mixer.tempo = 1.0
        menuMusic()
    }

    fun pause() {
        if ((scene == Scene.PLAY || scene == Scene.VS_PLAY) && over == Over.NONE) {
            over = Over.PAUSE; mixer.sfx(Sfx.PAUSE); game?.let { it.release(0); it.release(1); it.release(3) }
            if (scene == Scene.VS_PLAY) send("PAUSE")
        }
    }

    /** Android back: returns false when the app should close. */
    fun back(): Boolean {
        mixer.sfx(Sfx.BACK)
        when {
            over == Over.PAUSE -> resume()
            over == Over.QUIT_ASK -> over = Over.PAUSE
            over != Over.NONE && scene == Scene.VS_PLAY -> leaveVersus()
            over == Over.WON || over == Over.LOST -> toTitle()
            scene == Scene.PLAY || scene == Scene.VS_PLAY -> pause()
            scene == Scene.SETTINGS -> scene = settingsFrom.also { if (it == Scene.PLAY || it == Scene.VS_PLAY) over = Over.PAUSE }
            scene == Scene.LOBBY || scene == Scene.VS_SETUP -> leaveVersus()
            scene != Scene.TITLE -> toTitle()
            else -> return false
        }
        return true
    }

    private fun resume() {
        over = Over.NONE; mixer.sfx(Sfx.SELECT)
        if (scene == Scene.VS_PLAY) send("RESUME")
    }

    // =================================================================== two phones
    private fun send(s: String) { pf.duo?.send(s) }

    private fun openLobby() {
        scene = Scene.LOBBY; lobby = Lobby.CHOOSE; myWins = 0; themWins = 0
    }

    private fun leaveVersus() {
        send("BYE"); pf.duo?.stop()
        toTitle()
    }

    private fun pollDuo() {
        val d = pf.duo ?: return
        if (scene == Scene.LOBBY && d.state == Duo.State.CONNECTED) {
            scene = Scene.VS_SETUP; myReady = false; themReady = false; themLevel = 1; themSpeed = 1
            mixer.sfx(Sfx.START)
            sendSetup()
        }
        if ((scene == Scene.VS_SETUP || scene == Scene.VS_PLAY) && (d.state == Duo.State.LOST || d.state == Duo.State.FAILED)) {
            if (over != Over.VS_GONE) { over = Over.VS_GONE; mixer.sfx(Sfx.BACK); pf.keepAwake(false) }
            return
        }
        while (true) {
            val line = d.poll() ?: break
            val p = line.split(" ")
            when (p[0]) {
                "SET" -> { themLevel = p.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 20) ?: 1; themSpeed = p.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 2) ?: 1; themReady = p.getOrNull(3) == "1"; maybeGo() }
                "GO" -> if (!isHost) startVersus(p.getOrNull(1)?.toLongOrNull() ?: 1L, p.getOrNull(2)?.toIntOrNull() ?: 0)
                "ST" -> { themGerms = p.getOrNull(1)?.toIntOrNull() ?: 0; p.getOrNull(2)?.let { themBoard.decode(it) } }
                "AT" -> game?.receive(p.getOrNull(1)?.split(",")?.mapNotNull { it.toIntOrNull()?.coerceIn(0, 2) } ?: emptyList())
                "WIN" -> if (scene == Scene.VS_PLAY && over != Over.VS_ROUND) endRound(false)
                "LOSE" -> if (scene == Scene.VS_PLAY && over != Over.VS_ROUND) endRound(true)
                "PAUSE" -> if (scene == Scene.VS_PLAY && over == Over.NONE) over = Over.VS_PAUSED_BY_THEM
                "RESUME" -> if (over == Over.VS_PAUSED_BY_THEM) over = Over.NONE
                "BYE" -> { over = Over.VS_GONE }
            }
        }
    }

    private fun sendSetup() = send("SET $level $speed ${if (myReady) 1 else 0}")

    private fun maybeGo() {
        if (isHost && myReady && themReady && scene == Scene.VS_SETUP) {
            val seed = newSeed()
            send("GO $seed $track")
            startVersus(seed, track)
        }
    }

    private fun startVersus(seed: Long, t: Int) {
        vsTrack = t
        game = Player(level, speed, seed)
        themBoard.clearAll(); themGerms = Board.germCount(themLevel)
        scene = Scene.VS_PLAY; over = Over.NONE; myReady = false; themReady = false
        mixer.sfx(Sfx.START); gameMusic(t); pf.keepAwake(true)
    }

    private fun endRound(won: Boolean) {
        roundWon = won
        if (won) myWins++ else themWins++
        over = Over.VS_ROUND
        mixer.play(if (won) Songs.CLEAR else Songs.OVER, false)
        pf.keepAwake(false)
    }

    private fun nextRound() {
        if (myWins >= 3 || themWins >= 3) { myWins = 0; themWins = 0 }
        scene = Scene.VS_SETUP; over = Over.NONE; myReady = false; sendSetup()
        menuMusic()
    }

    // =================================================================== touch
    private class Hot(val id: String, val x: Int, val y: Int, val w: Int, val h: Int, val hold: Boolean)
    private val hots = ArrayList<Hot>()
    private val pointers = HashMap<Int, String>()
    private val pressed = HashSet<String>()

    private fun hot(id: String, x: Int, y: Int, w: Int, h: Int, hold: Boolean = false) { hots.add(Hot(id, x, y, w, h, hold)) }
    private fun find(x: Int, y: Int): Hot? {
        // A little slack around buttons, generous for older fingers; nearest wins.
        var best: Hot? = null; var bd = Int.MAX_VALUE
        for (h in hots) {
            val dx = if (x < h.x) h.x - x else if (x >= h.x + h.w) x - (h.x + h.w - 1) else 0
            val dy = if (y < h.y) h.y - y else if (y >= h.y + h.h) y - (h.y + h.h - 1) else 0
            val d = dx * dx + dy * dy
            if (d <= 9 && d < bd) { bd = d; best = h }
        }
        return best
    }

    fun down(id: Int, x: Int, y: Int) {
        val h = find(x, y) ?: return
        pointers[id] = h.id; pressed.add(h.id)
        if (h.hold) pad(h.id, true)
    }

    fun move(id: Int, x: Int, y: Int) {
        val cur = pointers[id] ?: return
        val h = find(x, y)
        if (h?.id != cur) {
            // Sliding a finger between the left and right buttons works like pressing the new one.
            pressed.remove(cur)
            if (cur.startsWith("pad")) pad(cur, false)
            if (h != null && h.hold && cur.startsWith("pad")) { pointers[id] = h.id; pressed.add(h.id); pad(h.id, true) }
            else pointers[id] = "-"
        }
    }

    fun up(id: Int, x: Int, y: Int) {
        val cur = pointers.remove(id) ?: return
        pressed.remove(cur)
        if (cur.startsWith("pad")) { pad(cur, false); return }
        val h = find(x, y)
        if (h != null && h.id == cur) action(cur)
    }

    fun cancelTouches() {
        for (c in pointers.values) if (c.startsWith("pad")) pad(c, false)
        pointers.clear(); pressed.clear()
    }

    private fun pad(id: String, down: Boolean) {
        val g = game ?: return
        if (over != Over.NONE) return
        val b = id.removePrefix("pad").toIntOrNull() ?: return
        if (down) g.press(b) else g.release(b)
    }

    private fun action(id: String) {
        val click = { mixer.sfx(Sfx.SELECT) }
        val tick = { mixer.sfx(Sfx.TICK) }
        when (id) {
            "continue" -> { continueGame() }
            "new" -> { click(); scene = Scene.SETUP; if (track < 2) mixer.play(Songs.TRACKS[track]) else mixer.play(null) }
            "two" -> { click(); openLobby() }
            "settings" -> { click(); settingsFrom = scene; scene = Scene.SETTINGS; over = Over.NONE }
            "help" -> { click(); helpPage = 0; scene = Scene.HELP }
            "title" -> { mixer.sfx(Sfx.BACK); if (scene == Scene.VS_PLAY || scene == Scene.VS_SETUP || scene == Scene.LOBBY) leaveVersus() else toTitle() }
            "lv-" -> { tick(); level = if (level <= 1) 20 else level - 1; saveSettings(); if (scene == Scene.VS_SETUP) sendSetup() }
            "lv+" -> { tick(); level = if (level >= 20) 1 else level + 1; saveSettings(); if (scene == Scene.VS_SETUP) sendSetup() }
            "sp-" -> { tick(); speed = (speed + 2) % 3; saveSettings(); if (scene == Scene.VS_SETUP) sendSetup() }
            "sp+" -> { tick(); speed = (speed + 1) % 3; saveSettings(); if (scene == Scene.VS_SETUP) sendSetup() }
            "mu-" -> { tick(); track = (track + 2) % 3; saveSettings(); if (track < 2) mixer.play(Songs.TRACKS[track]) else mixer.play(null) }
            "mu+" -> { tick(); track = (track + 1) % 3; saveSettings(); if (track < 2) mixer.play(Songs.TRACKS[track]) else mixer.play(null) }
            "start" -> newGame()
            "mv-" -> { mixer.musicVol = (mixer.musicVol - 1).coerceAtLeast(0); tick(); saveSettings() }
            "mv+" -> { mixer.musicVol = (mixer.musicVol + 1).coerceAtMost(10); tick(); saveSettings() }
            "sv-" -> { mixer.soundVol = (mixer.soundVol - 1).coerceAtLeast(0); tick(); saveSettings() }
            "sv+" -> { mixer.soundVol = (mixer.soundVol + 1).coerceAtMost(10); tick(); saveSettings() }
            "buzz" -> { buzzOn = !buzzOn; tick(); saveSettings(); if (buzzOn) pf.buzz(40) }
            "hand" -> { leftHanded = !leftHanded; tick(); saveSettings() }
            "settings-done" -> { click(); scene = settingsFrom; if (scene == Scene.PLAY || scene == Scene.VS_PLAY) over = Over.PAUSE }
            "pause" -> pause()
            "resume" -> resume()
            "restart" -> { click(); game?.let { startGame(Player(it.level, it.speed, newSeed()).also { p -> p.score = 0 }) } }
            "quit" -> { click(); over = Over.QUIT_ASK }
            "quit-yes" -> { click(); if (scene == Scene.VS_PLAY) leaveVersus() else toTitle() }
            "quit-no" -> { click(); over = Over.PAUSE }
            "next" -> { click(); continueGame() }
            "again" -> { click(); game?.let { startGame(Player(it.level, it.speed, newSeed())) } }
            "help-next" -> { click(); if (helpPage < 2) helpPage++ else toTitle() }
            "help-back" -> { mixer.sfx(Sfx.BACK); if (helpPage > 0) helpPage-- else toTitle() }
            "host" -> { click(); isHost = true; lobby = Lobby.HOSTING; pf.duo?.host() }
            "join" -> { click(); isHost = false; lobby = Lobby.BROWSING; pf.duo?.browse() }
            "lobby-back" -> { mixer.sfx(Sfx.BACK); pf.duo?.stop(); lobby = Lobby.CHOOSE }
            "ready" -> { click(); myReady = !myReady; sendSetup(); maybeGo() }
            "round-next" -> { click(); nextRound() }
            "gone-ok" -> { click(); pf.duo?.stop(); toTitle() }
            else -> if (id.startsWith("peer:")) {
                val d = pf.duo ?: return
                val k = id.removePrefix("peer:").toIntOrNull() ?: return
                d.found.getOrNull(k)?.let { click(); lobby = Lobby.CONNECTING; d.join(it) }
            }
        }
    }

    // =================================================================== drawing
    fun draw(): Frame {
        val f = frame
        f.reset()
        hots.clear()
        when (scene) {
            Scene.TITLE -> drawTitle(f)
            Scene.SETUP -> drawSetup(f)
            Scene.PLAY, Scene.VS_PLAY -> drawPlay(f)
            Scene.SETTINGS -> drawSettings(f)
            Scene.HELP -> drawHelp(f)
            Scene.LOBBY -> drawLobby(f)
            Scene.VS_SETUP -> drawVsSetup(f)
        }
        return f
    }

    private val cell = 9
    private val STAR = Sprite("..k..", ".kkk.", "kkkkk", ".kkk.", ".k.k.")
    private val MINUS = Sprite("kkkkkkk", "kkkkkkk")
    private val PLUS = Sprite("..kkk..", "..kkk..", "kkkkkkk", "kkkkkkk", "..kkk..", "..kkk..")
    private fun beat(): Int = ((clock / 300) % 2).toInt()

    /** The dark checker the game sits on. */
    private fun checker(f: Frame) {
        f.clear(Art.INK2)
        val s = 9
        val ox = (W % s) / 2; val oy = 0
        var y = oy; var r = 0
        while (y < H) { var x = ox - s; var c = r % 2; while (x < W) { if (c == 1) f.fill(x, y, s, s, Art.INK3); x += s; c = 1 - c }; y += s; r++ }
    }

    /** A paper panel with a chunky ink border and a soft drop shadow. */
    private fun panel(f: Frame, x: Int, y: Int, w: Int, h: Int, invert: Boolean = false) {
        f.round(x + 1, y + 2, w, h, 0x66000000)
        f.round(x, y, w, h, if (invert) Art.PAPER else Art.INK)
        f.round(x + 1, y + 1, w - 2, h - 2, if (invert) Art.INK else Art.PAPER)
        f.hline(x + 2, y + h - 2, w - 4, if (invert) Art.INK2 else Art.PAPER2)
    }

    /** A big menu button: paper face, ink letters, a ledge underneath; it sinks while pressed. */
    private fun button(f: Frame, id: String, label: String, x: Int, y: Int, w: Int, h: Int, dark: Boolean = false, enabled: Boolean = true) {
        val down = pressed.contains(id)
        val face = if (!enabled) Art.INK4 else if (dark) Art.INK else Art.PAPER
        val ink = if (!enabled) Art.INK3 else if (dark) Art.PAPER else Art.INK
        val ledge = if (dark) Art.INK4 else Art.PAPER3
        val dy = if (down) 2 else 0
        f.round(x, y + 2, w, h, Art.INK)
        if (!down) f.round(x + 1, y + 2, w - 2, h - 1, ledge)
        f.round(x, y + dy, w, h, Art.INK)
        f.round(x + 1, y + 1 + dy, w - 2, h - 2, face)
        f.textCentered(label, x + w / 2, y + dy + (h - 7) / 2, ink)
        if (enabled) hot(id, x, y, w, h + 2)
    }

    private fun iconButton(f: Frame, id: String, icon: Sprite, x: Int, y: Int, w: Int, h: Int, hold: Boolean, dark: Boolean = false) {
        val down = pressed.contains(id)
        val dy = if (down) 3 else 0
        val face = if (dark) Art.INK else Art.PAPER
        val ink = if (dark) Art.PAPER else Art.INK
        f.round(x, y + 3, w, h, Art.INK)
        if (!down) f.round(x + 1, y + 3, w - 2, h - 2, if (dark) Art.INK4 else Art.PAPER3)
        f.round(x, y + dy, w, h, if (dark) Art.PAPER else Art.INK)
        f.round(x + 1, y + 1 + dy, w - 2, h - 2, face)
        if (!down) f.hline(x + 2, y + 1 + dy, w - 4, if (dark) Art.INK3 else 0xFFFFFFFF.toInt())
        val ic = Art.smooth(icon)
        f.spriteHD(ic, x, y + dy, Art.ink(ink), 1, (w * U - ic.w) / 2, (h * U - ic.h) / 2)
        hot(id, x, y, w, h + 3, hold)
    }

    private fun arrows(f: Frame, idL: String, idR: String, value: String, x: Int, y: Int, w: Int) {
        iconButton(f, idL, Art.ICON_LEFT, x, y, 19, 17, false)
        iconButton(f, idR, Art.ICON_RIGHT, x + w - 19, y, 19, 17, false)
        f.textCentered(value, x + w / 2, y + 5, Art.PAPER)
    }

    private val halfT by lazy { ArtHD.HALF_L.turned().mirrored() }
    private val halfB by lazy { ArtHD.HALF_R.turned().mirrored() }

    private fun pill(f: Frame, x: Int, y: Int, ca: Int, cb: Int, upright: Boolean = false) {
        if (!upright) {
            f.spriteHD(ArtHD.HALF_L, x, y, Art.pal(ca)); f.spriteHD(ArtHD.HALF_R, x + cell, y, Art.pal(cb))
            mark(f, x, y, ca, 0); mark(f, x + cell, y, cb, 1)
        } else {
            f.spriteHD(halfT, x, y, Art.pal(cb)); f.spriteHD(halfB, x, y + cell, Art.pal(ca))
            mark(f, x, y, cb, 2); mark(f, x, y + cell, ca, 3)
        }
    }

    /** The shape on each capsule half, placed in the middle of its body. pos: 0 left 1 right 2 top 3 bottom 4 single */
    private fun mark(f: Frame, x: Int, y: Int, c: Int, pos: Int) {
        val m = ArtHD.MARK[c]
        val cx = when (pos) { 0 -> 8; 1 -> 10; 4 -> 9; else -> 9 } - (m.w + 1) / 2 + if (pos == 4) 0 else 0
        val cy = when (pos) { 2 -> 10; 3 -> 8; 4 -> 9; else -> 9 } - (m.h + 1) / 2
        f.spriteHD(m, x, y, mapOf('m' to Art.DARK[c]), 1, cx, cy)
    }

    private fun germ(f: Frame, c: Int, frameN: Int, x: Int, y: Int, scale: Int = 1, done: Boolean = false) =
        f.spriteHD(if (done) ArtHD.GERM_DONE[c] else ArtHD.GERM[c][frameN], x, y, Art.pal(c), scale)

    // ------------------------------------------------------------------ title
    private fun drawTitle(f: Frame) {
        // Yin and yang: paper above, ink below, meeting on a soft S-curve; a capsule of each colour sits in the
        // other's field, like the two dots of the symbol.
        val mid = if (H < 256) 80 else 88
        f.clear(Art.PAPER)
        for (x in 0 until W * U) {
            val p = x.toDouble() / (W * U - 1)
            val yb = mid * U + Math.round(Math.sin(p * Math.PI * 2 + Math.PI) * 6.0 * U).toInt()
            f.fillPx(x, yb, 1, H * U - yb, Art.INK)
        }
        val word = "TONIC"; val sc = 3
        val ty = 20
        f.textCentered(word, W / 2 + 1, ty + 2, Art.PAPER2, sc)
        f.textCentered(word, W / 2, ty, Art.INK, sc)
        // the trio dances under the name
        val b = beat()
        for (c in 0..2) {
            val hop = if ((b + c) % 2 == 0) 0 else 2
            germ(f, c, (b + c) % 2, W / 2 - 29 + c * 20, 50 - hop, scale = 2)
        }
        // the two dots: an ink capsule on the paper, a paper capsule on the ink
        f.spriteHD(ArtHD.HALF_L, 6, mid - 22, Art.MONO_INV); f.spriteHD(ArtHD.HALF_R, 6 + cell, mid - 22, Art.MONO_INV)
        f.spriteHD(ArtHD.HALF_L, W - 24, mid + 7, Art.MONO); f.spriteHD(ArtHD.HALF_R, W - 24 + cell, mid + 7, Art.MONO)
        f.textCentered("CAPSULE PUZZLE", W / 2, mid + 22, Art.PAPER3)

        var y = mid + 36
        val count = 3 + (if (savedGame != null) 1 else 0) + (if (pf.duo != null) 1 else 0)
        val bx = 10; val bw = W - 20; val bh = 19
        val gap = minOf(25, (H - 6 - y - bh) / (count - 1))
        if (savedGame != null) {
            val lv = savedGame!!.substringBefore(";").toIntOrNull() ?: 1
            button(f, "continue", "CONTINUE  LV $lv", bx, y, bw, bh); y += gap
        }
        button(f, "new", "NEW GAME", bx, y, bw, bh); y += gap
        if (pf.duo != null) { button(f, "two", "TWO PHONES", bx, y, bw, bh); y += gap }
        button(f, "settings", "SETTINGS", bx, y, bw, bh); y += gap
        button(f, "help", "HOW TO PLAY", bx, y, bw, bh); y += gap
        if (topScore > 0 && y + 4 < H - 10) f.textCentered("BEST $topScore", W / 2, H - 11, Art.GREY)
    }

    // ------------------------------------------------------------------ setup
    private fun header(f: Frame, title: String) {
        f.fill(0, 0, W, 20, Art.PAPER)
        f.hline(0, 20, W, Art.PAPER3)
        f.textCentered(title, W / 2, 7, Art.INK)
    }

    private fun drawSetup(f: Frame) {
        checker(f)
        header(f, "NEW GAME")
        // spread the panels over whatever height the phone has
        val spare = (H - 240).coerceIn(0, 40)
        val gap = 6 + spare / 5
        var y = 26 + spare / 5
        val x = 6; val w = W - 12
        // Level
        panel(f, x, y, w, 66, invert = true)
        f.text("LEVEL", x + 6, y + 5, Art.PAPER3)
        f.textCentered(level.toString().padStart(2, '0'), x + w / 2, y + 17, Art.PAPER, 2)
        iconButton(f, "lv-", Art.ICON_LEFT, x + 5, y + 15, 22, 19, false)
        iconButton(f, "lv+", Art.ICON_RIGHT, x + w - 27, y + 15, 22, 19, false)
        // a row of 20 ticks
        val tx = x + 8; val tw = w - 16
        for (i in 1..20) {
            val px = tx + (i - 1) * tw / 20
            val on = i <= level
            f.fill(px, y + 41, tw / 20 - 1, 8, if (on) Art.MID[(i - 1) % 3] else Art.INK3)
            if (i == bestLevel && bestLevel > 1) f.fill(px, y + 50, tw / 20 - 1, 1, Art.PAPER3)
        }
        f.textCentered("${Board.germCount(level)} GERMS", x + w / 2, y + 54, Art.GREY)
        y += 66 + gap
        panel(f, x, y, w, 34, invert = true)
        f.text("SPEED", x + 6, y + 5, Art.PAPER3)
        arrows(f, "sp-", "sp+", Player.SPEED_NAMES[speed], x + 4, y + 14, w - 8)
        y += 34 + gap
        panel(f, x, y, w, 34, invert = true)
        f.text("MUSIC", x + 6, y + 5, Art.PAPER3)
        f.spriteHD(Art.smooth(Art.NOTE), x + w - 13, y + 4, Art.ink(if (track < 2) Art.PAPER else Art.INK4))
        arrows(f, "mu-", "mu+", if (track < 2) Songs.TRACKS[track].name else "OFF", x + 4, y + 14, w - 8)
        y += 34 + gap
        val bh = 22
        val by = minOf(y, H - bh - 17 - 5 - 4)
        button(f, "start", "START", x, by, w, bh)
        button(f, "title", "BACK", x, by + bh + 5, w, 17, dark = true)
    }

    // ------------------------------------------------------------------ play
    private fun drawPlay(f: Frame) {
        checker(f)
        val g = game ?: return
        val vs = scene == Scene.VS_PLAY
        // HUD across the top, as wide as the screen allows
        val hx = 2; val avail = W - 4; val pw = 19
        if (!vs) {
            val lw = 38; val sw = avail - pw - lw - 4
            panel(f, hx, 3, lw, 23)
            f.text("LEVEL", hx + 2, 6, Art.GREY)
            f.text(g.level.toString().padStart(2, '0'), hx + 2, 15, Art.INK)
            panel(f, hx + lw + 2, 3, sw, 23)
            f.text("SCORE", hx + lw + 4, 6, Art.GREY)
            val sc = g.score.coerceAtMost(999999).toString()
            f.text(sc, hx + lw + 2 + sw - 3 - f.textWidth(sc), 15, Art.INK)
        } else {
            val hw = (avail - pw - 4) / 2
            panel(f, hx, 3, hw, 23)
            f.text("YOU", hx + 3, 6, Art.GREY); stars(f, hx + 3, 16, myWins)
            panel(f, hx + hw + 2, 3, hw, 23, invert = true)
            f.text("THEM", hx + hw + 5, 6, Art.PAPER3); stars(f, hx + hw + 5, 16, themWins)
        }
        iconButton(f, "pause", Art.ICON_PAUSE, W - 2 - pw, 3, pw, 21, false)

        // Controls take the bottom; the jar sits centred in the space between.
        val ch = (H - 210).coerceIn(30, 60)
        val cy = H - 3 - ch - 3
        val bw = Board.COLS * cell; val bh = Board.ROWS * cell
        val jarBlock = 24 + bh + 5
        val jx = (W - bw) / 2
        val jy = 27 + maxOf(0, (cy - 27 - jarBlock - 3) / 2) + 24  // top of row 0
        jar(f, jx, jy, bw, bh, g.danger())
        // next capsule, waiting in the neck
        if (g.st != Player.St.LOST) pill(f, jx + 3 * cell, jy - 2 * cell - 4, g.nextA, g.nextB)

        drawBoard(f, g, jx, jy)

        // Left margin: the three germs with how many of each are left.
        val mx = (jx - 4) / 2
        val sideGap = ((bh - 3 * 26) / 4).coerceIn(4, 20)
        for (c in 0..2) {
            val left = g.board.germsLeft(c)
            val yy = jy + sideGap + c * (26 + sideGap / 2)
            germ(f, c, (beat() + c) % 2, mx - 4, yy, done = left == 0)
            f.textCentered(left.toString(), mx + 1, yy + 12, if (left == 0) Art.GREY else Art.PAPER)
        }
        val rx = (jx + bw + 4 + W) / 2
        if (!vs) {
            // Right margin: a gauge that fills as germs are cleared.
            val gh = bh - 2 * sideGap - 14
            val gx = rx - 3; val gy = jy + sideGap
            f.fill(gx - 1, gy - 1, 8, gh + 2, Art.INK)
            f.fill(gx, gy, 6, gh, Art.INK3)
            val done = if (g.germsAtStart > 0) (g.germsAtStart - g.germs()) * gh / g.germsAtStart else 0
            for (k in 0 until done) f.hline(gx, gy + gh - 1 - k, 6, Art.MID[(k / 6) % 3])
            val gt = "${g.germs()}"
            f.text(gt, minOf(rx + 1 - f.textWidth(gt) / 2, W - 1 - f.textWidth(gt)), gy + gh + 4, Art.PAPER)
        } else {
            // Right margin: the other phone's jar in miniature, three art pixels a cell.
            val cp = 2
            val mwp = Board.COLS * cp + 4; val mhp = Board.ROWS * cp + 4
            val oxp = rx * U - mwp / 2; val oyp = (jy + sideGap) * U
            f.fillPx(oxp, oyp, mwp, mhp, Art.PAPER3)
            f.fillPx(oxp + 2, oyp + 2, mwp - 4, mhp - 4, Art.GLASS)
            for (yy in 0 until Board.ROWS) for (xx in 0 until Board.COLS) {
                val j = themBoard.i(xx, yy)
                if (themBoard.kind[j] != Board.EMPTY) f.fillPx(oxp + 2 + xx * cp, oyp + 2 + yy * cp, cp, cp, Art.MID[themBoard.color[j]])
            }
            val tg = "$themGerms"
            f.text(tg, minOf(rx + 1 - f.textWidth(tg) / 2, W - 1 - f.textWidth(tg)), jy + sideGap + mhp / U + 4, Art.PAPER)
            if (g.pendingGarbage() > 0) f.textCentered("!", mx, jy - 12, Art.MID[0])
        }

        // Controls
        val gap = 3
        val w4 = (W - 6 - 3 * gap) / 4
        val order = if (leftHanded) intArrayOf(2, 3, 0, 1) else intArrayOf(0, 1, 2, 3)
        val icons = arrayOf(Art.ICON_LEFT, Art.ICON_RIGHT, Art.ICON_TURN, Art.ICON_DOWN)
        val extra = (W - 6 - 3 * gap) - w4 * 4
        var x = 3
        for (k in 0..3) {
            val b = order[k]
            val w = w4 + if (k == 1) extra else 0
            iconButton(f, "pad$b", icons[b], x, cy, w, ch, true, dark = b >= 2)
            x += w + gap
        }

        when (over) {
            Over.PAUSE -> drawPause(f)
            Over.QUIT_ASK -> drawQuitAsk(f)
            Over.WON -> drawResult(f, true)
            Over.LOST -> drawResult(f, false)
            Over.VS_ROUND -> drawRound(f)
            Over.VS_PAUSED_BY_THEM -> message(f, "THEY PAUSED", "WAIT A MOMENT", null, null)
            Over.VS_GONE -> message(f, "LOST THE", "OTHER PHONE", "OK", "gone-ok")
            Over.NONE -> {}
        }
    }

    private fun stars(f: Frame, x: Int, y: Int, n: Int) {
        for (i in 0 until 3) f.spriteHD(Art.smooth(STAR), x + i * 7, y, Art.ink(if (i < n) Art.MID[1] else Art.GREY))
    }

    private fun jar(f: Frame, x: Int, y: Int, w: Int, h: Int, danger: Boolean) {
        val top = y - cell - 3   // one row of headroom inside, then the rim
        val glass = if (danger && beat() == 1) 0xFF2A1416.toInt() else Art.GLASS
        // body: outer ink, paper glass wall, ink inner line, dark inside
        f.round(x - 4, top - 1, w + 8, y + h - top + 5, Art.INK)
        f.round(x - 3, top, w + 6, y + h - top + 3, Art.PAPER)
        f.fill(x - 1, top + 2, w + 2, y + h - top - 1, Art.INK)
        f.fill(x, top + 3, w, y + h - top - 3, glass)
        // neck over the two middle columns, with a lip; the next capsule waits inside it
        val nx = x + 3 * cell - 3; val nw = 2 * cell + 6; val ny = top - 10
        f.round(nx - 3, ny - 2, nw + 6, 6, Art.INK)
        f.round(nx - 2, ny - 1, nw + 4, 4, Art.PAPER)
        f.fill(nx - 1, ny + 3, nw + 2, top - ny, Art.INK)
        f.fill(nx, ny + 3, nw, top - ny, Art.PAPER)
        f.fill(nx + 1, ny + 1, nw - 2, top - ny + 2, Art.INK)
        f.fill(nx + 2, ny + 1, nw - 4, top - ny + 2, glass)
        // faint grid dots
        for (r in 0 until Board.ROWS) for (c in 0 until Board.COLS) f.pix((x + c * cell) * U + 8, (y + r * cell) * U + 8, 0xFF20272E.toInt())
        // light on the glass: a bright line down the left wall, a soft one inside, a glint at the shoulder
        f.fillPx((x - 2) * U, (top + 3) * U, 1, h * U / 3, 0xFFFFFFFF.toInt())
        f.fillPx(x * U + 2, (top + 4) * U, 2, h * U / 4, 0x22FFFFFF)
        f.fillPx(x * U + 2, (top + 4) * U + h * U / 4 + 4, 2, 6, 0x22FFFFFF)
        f.fillPx((x + w) * U - 4, (top + 4) * U, 1, h * U / 6, 0x18FFFFFF)
        f.fillPx((nx + 1) * U, (ny + 1) * U, 1, 6, 0xFFFFFFFF.toInt())
    }

    private fun drawBoard(f: Frame, g: Player, x: Int, y: Int) {
        val b = g.board
        val hit = g.hit
        val pop = if (hit != null) (if (g.timer < Player.CLEAR_MS / 2) 0 else 1) else 0
        val bt = beat()
        for (r in 0 until Board.ROWS) for (c in 0 until Board.COLS) {
            val j = b.i(c, r)
            val k = b.kind[j]
            if (k == Board.EMPTY) continue
            val col = b.color[j]
            val px = x + c * cell; val py = y + r * cell
            if (hit != null && hit[j]) {
                if (pop == 0 && (g.timer / 60) % 2 == 0) drawCell(f, b, c, r, px, py, bt, flash = true)
                else f.spriteHD(ArtHD.POP[pop], px, py, Art.pal(col))
                continue
            }
            drawCell(f, b, c, r, px, py, (bt + c + r) % 2, false)
        }
        if (g.st == Player.St.FALLING) {
            val px = x + g.x * cell; val py = y + g.y * cell
            if (g.o == 0) pill(f, px, py, g.ca, g.cb) else pill(f, px, py - cell, g.ca, g.cb, upright = true)
        }
    }

    private fun drawCell(f: Frame, b: Board, c: Int, r: Int, px: Int, py: Int, frameN: Int, flash: Boolean) {
        val j = b.i(c, r); val col = b.color[j]
        val pal = if (flash) Art.MONO else Art.pal(col)
        if (b.kind[j] == Board.GERM) { f.spriteHD(ArtHD.GERM[col][frameN], px, py, pal); return }
        when (b.link[j]) {
            Board.RIGHT -> { f.spriteHD(ArtHD.HALF_L, px, py, pal); if (!flash) mark(f, px, py, col, 0) }
            Board.LEFT -> { f.spriteHD(ArtHD.HALF_R, px, py, pal); if (!flash) mark(f, px, py, col, 1) }
            Board.DOWN -> { f.spriteHD(halfT, px, py, pal); if (!flash) mark(f, px, py, col, 2) }
            Board.UP -> { f.spriteHD(halfB, px, py, pal); if (!flash) mark(f, px, py, col, 3) }
            else -> { f.spriteHD(ArtHD.SINGLE, px, py, pal); if (!flash) mark(f, px, py, col, 4) }
        }
    }

    private fun dim(f: Frame) = f.fill(0, 0, W, H, 0xB0000000.toInt())

    private fun drawPause(f: Frame) {
        dim(f)
        val w = W - 16; val x = 8
        val y = 40
        panel(f, x, y, w, 150)
        f.textCentered("PAUSED", W / 2, y + 8, Art.INK, 2)
        val g = game
        if (g != null && scene == Scene.PLAY) f.textCentered("LV ${g.level}  ${Player.SPEED_NAMES[g.speed]}", W / 2, y + 27, Art.GREY)
        var by = y + 42
        button(f, "resume", "RESUME", x + 6, by, w - 12, 20); by += 26
        if (scene == Scene.PLAY) { button(f, "restart", "RESTART", x + 6, by, w - 12, 20); by += 26 }
        button(f, "settings", "SETTINGS", x + 6, by, w - 12, 20); by += 26
        button(f, "quit", if (scene == Scene.PLAY) "MAIN MENU" else "LEAVE GAME", x + 6, by, w - 12, 20, dark = true)
    }

    private fun drawQuitAsk(f: Frame) {
        dim(f)
        val x = 8; val w = W - 16; val y = 70
        panel(f, x, y, w, 84)
        if (scene == Scene.PLAY) {
            f.textCentered("LEAVE NOW?", W / 2, y + 9, Art.INK)
            f.textCentered("YOUR GAME", W / 2, y + 21, Art.GREY)
            f.textCentered("WAITS FOR YOU", W / 2, y + 30, Art.GREY)
        } else {
            f.textCentered("LEAVE THE", W / 2, y + 12, Art.INK)
            f.textCentered("MATCH?", W / 2, y + 22, Art.INK)
        }
        button(f, "quit-yes", "LEAVE", x + 6, y + 44, w / 2 - 9, 20, dark = true)
        button(f, "quit-no", "STAY", x + w / 2 + 3, y + 44, w / 2 - 9, 20)
    }

    private fun drawResult(f: Frame, won: Boolean) {
        dim(f)
        val g = game ?: return
        val x = 8; val w = W - 16; val y = 56
        panel(f, x, y, w, 118)
        if (won) {
            f.textCentered("LEVEL ${g.level}", W / 2, y + 9, Art.INK)
            f.textCentered("CLEAR!", W / 2, y + 20, Art.INK, 2)
            for (c in 0..2) germ(f, c, 0, W / 2 - 28 + c * 19, y + 34, scale = 2, done = true)
        } else {
            f.textCentered("OH NO!", W / 2, y + 9, Art.INK, 2)
            f.textCentered("JAR IS FULL", W / 2, y + 27, Art.GREY)
            for (c in 0..2) germ(f, c, (beat() + c) % 2, W / 2 - 28 + c * 19, y + 38, scale = 2)
        }
        f.textCentered("SCORE ${g.score}", W / 2, y + 58, Art.INK)
        if (won) button(f, "next", "LEVEL ${g.level + 1}", x + 6, y + 70, w - 12, 20)
        else button(f, "again", "TRY AGAIN", x + 6, y + 70, w - 12, 20)
        button(f, "title", "MENU", x + 6, y + 95, w - 12, 17, dark = true)
    }

    private fun drawRound(f: Frame) {
        dim(f)
        val x = 8; val w = W - 16; val y = 60
        panel(f, x, y, w, 100)
        val match = myWins >= 3 || themWins >= 3
        val head = if (roundWon) "YOU WIN!" else "THEY WIN"
        val hs = if (f.textWidth(head, 2) <= w - 10) 2 else 1
        f.textCentered(head, W / 2, y + if (hs == 2) 9 else 13, Art.INK, hs)
        f.textCentered(if (match) "THE MATCH!" else "THIS ROUND", W / 2, y + 27, Art.GREY)
        f.text("YOU", x + 14, y + 44, Art.INK); stars(f, x + 14, y + 54, myWins)
        f.text("THEM", x + w - 44, y + 44, Art.INK); stars(f, x + w - 44, y + 54, themWins)
        button(f, "round-next", if (match) "NEW MATCH" else "NEXT ROUND", x + 6, y + 72, w - 12, 20)
    }

    private fun message(f: Frame, a: String, b: String, btn: String?, id: String?) {
        dim(f)
        val x = 8; val w = W - 16; val y = 80
        panel(f, x, y, w, if (btn != null) 70 else 40)
        f.textCentered(a, W / 2, y + 10, Art.INK); f.textCentered(b, W / 2, y + 21, Art.INK)
        if (btn != null && id != null) button(f, id, btn, x + 6, y + 40, w - 12, 20)
    }

    // ------------------------------------------------------------------ settings
    private fun drawSettings(f: Frame) {
        checker(f)
        header(f, "SETTINGS")
        val x = 6; val w = W - 12
        var y = 30
        fun volume(label: String, v: Int, idm: String, idp: String) {
            panel(f, x, y, w, 40, invert = true)
            f.text(label, x + 6, y + 5, Art.PAPER3)
            iconButton(f, idm, MINUS, x + 4, y + 16, 19, 17, false)
            iconButton(f, idp, PLUS, x + w - 23, y + 16, 19, 17, false)
            val bx = x + 27; val bwid = w - 54
            for (i in 0 until 10) {
                val px = bx + i * bwid / 10
                val hh = 4 + i
                f.fill(px, y + 31 - hh, bwid / 10 - 1, hh, if (i < v) Art.PAPER else Art.INK3)
            }
            y += 46
        }
        volume("MUSIC", mixer.musicVol, "mv-", "mv+")
        volume("SOUNDS", mixer.soundVol, "sv-", "sv+")
        button(f, "buzz", if (buzzOn) "BUZZ: ON" else "BUZZ: OFF", x, y, w, 20); y += 27
        button(f, "hand", if (leftHanded) "BUTTONS: LEFT" else "BUTTONS: RIGHT", x, y, w, 20); y += 26
        f.textCentered("TURN AND DROP", W / 2, y, Art.GREY)
        f.textCentered(if (leftHanded) "ON THE LEFT" else "ON THE RIGHT", W / 2, y + 9, Art.GREY)
        button(f, "settings-done", "DONE", x, H - 26, w, 20, dark = true)
    }

    // ------------------------------------------------------------------ help
    private fun drawHelp(f: Frame) {
        checker(f)
        header(f, "HOW TO PLAY  ${helpPage + 1}/3")
        val x = 6; val w = W - 12
        when (helpPage) {
            0 -> {
                panel(f, x, 28, w, 100, invert = true)
                // a little row: three red pieces and a red germ, then it clears
                val gy = 60; val gx = W / 2 - 2 * cell
                val phase = (clock / 700 % 3).toInt()
                if (phase < 2) {
                    f.spriteHD(ArtHD.HALF_L, gx, gy, Art.pal(0)); mark(f, gx, gy, 0, 0)
                    f.spriteHD(ArtHD.HALF_R, gx + cell, gy, Art.pal(0)); mark(f, gx + cell, gy, 0, 1)
                    f.spriteHD(ArtHD.SINGLE, gx + 2 * cell, gy, Art.pal(0)); mark(f, gx + 2 * cell, gy, 0, 4)
                    germ(f, 0, beat(), gx + 3 * cell, gy)
                } else for (k in 0..3) f.spriteHD(ArtHD.POP[1], gx + k * cell, gy, Art.pal(0))
                f.textCentered("LINE UP FOUR", W / 2, 38, Art.PAPER)
                f.textCentered("OF ONE COLOUR", W / 2, 47, Art.PAPER)
                f.textCentered("IN A ROW OR", W / 2, 80, Art.PAPER3)
                f.textCentered("A COLUMN, AND", W / 2, 89, Art.PAPER3)
                f.textCentered("THEY VANISH", W / 2, 98, Art.PAPER3)
                f.textCentered("GERMS TOO", W / 2, 112, Art.PAPER3)
                f.textCentered("SHAPES HELP:", W / 2, 140, Art.PAPER)
                for (c in 0..2) {
                    val yy = 154 + c * 14
                    f.spriteHD(ArtHD.SINGLE, x + 14, yy, Art.pal(c)); mark(f, x + 14, yy, c, 4)
                    germ(f, c, beat(), x + 26, yy)
                    f.text(arrayOf("ROUND", "POINTY", "SQUARE")[c], x + 40, yy + 1, Art.PAPER3)
                }
            }
            1 -> {
                panel(f, x, 28, w, 120, invert = true)
                f.textCentered("CLEAR EVERY", W / 2, 38, Art.PAPER)
                f.textCentered("GERM TO WIN", W / 2, 47, Art.PAPER)
                f.textCentered("THE LEVEL", W / 2, 56, Art.PAPER)
                for (c in 0..2) germ(f, c, (beat() + c) % 2, W / 2 - 28 + c * 19, 66, scale = 2)
                f.textCentered("IF CAPSULES", W / 2, 92, Art.PAPER3)
                f.textCentered("REACH THE TOP", W / 2, 101, Art.PAPER3)
                f.textCentered("YOU TRY AGAIN", W / 2, 110, Art.PAPER3)
                f.textCentered("EACH LEVEL", W / 2, 126, Art.GREY)
                f.textCentered("ADDS GERMS", W / 2, 135, Art.GREY)
                f.textCentered("YOUR GAME", W / 2, 165, Art.PAPER)
                f.textCentered("SAVES ITSELF", W / 2, 174, Art.PAPER)
            }
            else -> {
                panel(f, x, 28, w, 150, invert = true)
                val rows = arrayOf(Art.ICON_LEFT to "LEFT", Art.ICON_RIGHT to "RIGHT", Art.ICON_TURN to "TURN", Art.ICON_DOWN to "DROP FAST")
                for ((k, r) in rows.withIndex()) {
                    val yy = 38 + k * 26
                    f.round(x + 8, yy, 20, 19, if (k >= 2) Art.PAPER else Art.INK4)
                    f.round(x + 9, yy + 1, 18, 17, if (k >= 2) Art.INK else Art.PAPER)
                    f.spriteHD(Art.smooth(r.first), x + 13, yy + 4, Art.ink(if (k >= 2) Art.PAPER else Art.INK))
                    f.text(r.second, x + 34, yy + 6, Art.PAPER)
                }
                f.textCentered("HOLD AN ARROW", W / 2, 148, Art.PAPER3)
                f.textCentered("TO KEEP GOING", W / 2, 157, Art.PAPER3)
            }
        }
        val by = H - 26
        button(f, "help-back", "BACK", x, by, w / 2 - 3, 20, dark = true)
        button(f, "help-next", if (helpPage < 2) "NEXT" else "DONE", x + w / 2 + 3, by, w / 2 - 3, 20)
    }

    // ------------------------------------------------------------------ two phones
    private fun drawLobby(f: Frame) {
        checker(f)
        header(f, "TWO PHONES")
        val x = 6; val w = W - 12
        val d = pf.duo
        when (lobby) {
            Lobby.CHOOSE -> {
                panel(f, x, 28, w, 72, invert = true)
                f.textCentered("BOTH PHONES", W / 2, 36, Art.PAPER)
                f.textCentered("ON ONE WI-FI", W / 2, 45, Art.PAPER)
                f.textCentered("ONE HOSTS,", W / 2, 61, Art.PAPER3)
                f.textCentered("ONE JOINS", W / 2, 70, Art.PAPER3)
                f.textCentered("BEST OF FIVE", W / 2, 86, Art.GREY)
                button(f, "host", "HOST A GAME", x, 112, w, 22)
                button(f, "join", "JOIN A GAME", x, 141, w, 22)
                button(f, "title", "BACK", x, H - 26, w, 20, dark = true)
            }
            Lobby.HOSTING, Lobby.CONNECTING -> {
                panel(f, x, 28, w, 92, invert = true)
                val dots = ".".repeat(((clock / 400) % 4).toInt())
                if (lobby == Lobby.HOSTING) {
                    f.textCentered("WAITING$dots", W / 2, 38, Art.PAPER)
                    f.textCentered("OTHER PHONE:", W / 2, 54, Art.PAPER3)
                    f.textCentered("TAP JOIN", W / 2, 63, Art.PAPER3)
                    f.textCentered("THIS PHONE:", W / 2, 82, Art.GREY)
                    f.textCentered(DuoHello.clean(pf.phoneName).uppercase(), W / 2, 92, Art.PAPER)
                } else f.textCentered("CONNECTING$dots", W / 2, 60, Art.PAPER)
                if (d?.state == Duo.State.FAILED) { f.textCentered(d.problem.uppercase().take(18), W / 2, 106, Art.MID[0]) }
                germ(f, (clock / 900 % 3).toInt(), beat(), W / 2 - 9, 136, scale = 2)
                button(f, "lobby-back", "CANCEL", x, H - 26, w, 20, dark = true)
            }
            Lobby.BROWSING -> {
                val found = d?.found ?: emptyList()
                val dots = ".".repeat(((clock / 400) % 4).toInt())
                f.textCentered(if (found.isEmpty()) "LOOKING$dots" else "TAP TO JOIN", W / 2, 30, Art.PAPER)
                var y = 44
                for ((k, p) in found.take(5).withIndex()) { button(f, "peer:$k", p.name.uppercase().take(15), x, y, w, 22); y += 28 }
                if (found.isEmpty()) {
                    f.textCentered("OTHER PHONE:", W / 2, 60, Art.PAPER3)
                    f.textCentered("TAP HOST", W / 2, 69, Art.PAPER3)
                    if (d?.state == Duo.State.FAILED) f.textCentered(d.problem.uppercase().take(18), W / 2, 90, Art.MID[0])
                }
                button(f, "lobby-back", "CANCEL", x, H - 26, w, 20, dark = true)
            }
        }
    }

    private fun drawVsSetup(f: Frame) {
        checker(f)
        header(f, "TWO PHONES")
        val x = 6; val w = W - 12
        val name = pf.duo?.otherName?.uppercase()?.take(14) ?: "THEM"
        panel(f, x, 27, w, 30)
        f.text("PLAYING WITH", x + 5, 31, Art.GREY)
        f.text(name, x + 5, 42, Art.INK)
        var y = 64
        panel(f, x, y, w, 76, invert = true)
        f.text("YOUR LEVEL", x + 6, y + 5, Art.PAPER3)
        arrows(f, "lv-", "lv+", level.toString().padStart(2, '0'), x + 4, y + 15, w - 8)
        f.text("YOUR SPEED", x + 6, y + 39, Art.PAPER3)
        arrows(f, "sp-", "sp+", Player.SPEED_NAMES[speed], x + 4, y + 49, w - 8)
        y += 82
        f.text("THEM", x + 2, y, Art.PAPER3)
        val their = "LV $themLevel ${arrayOf("SLOW", "MED", "FAST")[themSpeed]}"
        f.text(their, x + w - 2 - f.textWidth(their), y, Art.PAPER3)
        f.text(if (themReady) "READY!" else "CHOOSING...", x + 2, y + 10, if (themReady) Art.MID[1] else Art.GREY)
        y += 24
        button(f, "ready", if (myReady) "READY! (UNDO)" else "I'M READY", x, y, w, 22, dark = myReady)
        if (y + 46 < H - 28) {
            f.textCentered("STARTS WHEN", W / 2, y + 28, Art.GREY)
            f.textCentered("BOTH ARE READY", W / 2, y + 37, Art.GREY)
        }
        if (myWins + themWins > 0 && y + 58 < H - 28) f.textCentered("YOU $myWins - $themWins THEM", W / 2, y + 52, Art.PAPER)
        button(f, "title", "LEAVE", x, H - 26, w, 20, dark = true)
        if (over == Over.VS_GONE) message(f, "LOST THE", "OTHER PHONE", "OK", "gone-ok")
    }

    // =================================================================== for screenshots and tests
    fun debugScene(s: Scene, o: Over = Over.NONE, g: Player? = null) { scene = s; over = o; if (g != null) game = g }
    fun debugClock(ms: Long) { clock = ms }
    fun debugVs(mine: Int, theirs: Int, tb: Board?, tg: Int) { myWins = mine; themWins = theirs; tb?.let { themBoard.decode(it.encode()) }; themGerms = tg }
}
