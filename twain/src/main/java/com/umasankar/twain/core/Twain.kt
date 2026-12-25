package com.umasankar.twain.core

import com.umasankar.duo.Duo
import com.umasankar.twain.core.games.Games
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** What the phone gives Twain: the Wi-Fi link, a name for this phone, a buzz, a way to keep the screen on. */
interface Platform {
    val duo: Duo
    val phoneName: String
    fun buzz(ms: Int)
    fun keepAwake(on: Boolean)
    fun load(key: String): String?
    fun save(key: String, value: String?)
    fun quit()
}

/**
 * The whole app above the games: the list of ten, linking two phones, and running a game on one phone or two.
 *
 * On one phone both players share the screen: a finger that lands below the seam is player 0's, above it player
 * 1's. On two phones the hosting phone is player 0 and runs the game; the joining phone is player 1, sends its
 * fingers across and draws the host's snapshots with the table turned round, so each player sits at the bottom.
 */
class Twain(private val pf: Platform, private val mixer: Mixer) {
    enum class Screen { HOME, LINK, GAME }
    enum class Role { SOLO, HOST, GUEST }

    var screen = Screen.HOME; private set
    var role = Role.SOLO; private set
    var game: Game? = null; private set

    private var sw = 1080f
    private var sh = 2340f
    private var u = 1.08f
    private val uiH get() = sh / u
    private var gs = 1f; private var gox = 0f; private var goy = 0f

    private val pads = arrayOf(Pad(), Pad())
    private val ownPad = Pad()
    private val owner = HashMap<Int, Int>()
    private var acc = 0f
    private var time = 0f

    // two phones
    private var linkMode = 0            // 0 choosing, 1 hosting, 2 joining
    private var lastState = Duo.State.IDLE
    private val outEvents = StringBuilder()
    private val pendingEv = ArrayList<Sfx>()
    private var sendT = 0f
    private var snapClock = 0f
    private var snapAge = 0f

    // the menu
    private class UiTouch(val id: Int, val x0: Float, val y0: Float, var x: Float, var y: Float, var moved: Boolean = false)
    private val uiTouches = HashMap<Int, UiTouch>()
    private var scroll = 0f
    private var pressed = -1
    private var toast = ""
    private var toastT = 0f

    val duo get() = pf.duo
    private val linked get() = duo.state == Duo.State.CONNECTED

    fun resize(w: Int, h: Int) {
        sw = w.toFloat(); sh = h.toFloat()
        u = sw / 1000f
        gs = minOf(sw / Game.W, sh / Game.H)
        gox = (sw - Game.W * gs) / 2; goy = (sh - Game.H * gs) / 2
        scroll = scroll.coerceIn(0f, scrollMax())
    }

    // ------------------------------------------------------------------ clock
    fun frame(dtMs: Int) {
        val dt = dtMs.coerceIn(0, 100) / 1000f
        time += dt
        if (toastT > 0) toastT -= dt
        pollNet()
        if (screen == Screen.GAME) stepGame(dt)
    }

    private fun stepGame(dt: Float) {
        val g = game ?: return
        if (role == Role.GUEST) {
            snapAge += dt
            if (outEvents.isNotEmpty()) { duo.send("I " + outEvents.toString().trim()); outEvents.setLength(0) }
            ownPad.endStep()
            return
        }
        acc += dt
        var n = 0
        while (acc >= Game.STEP && n < 8) {
            g.step(Game.STEP, pads)
            pads[0].endStep(); pads[1].endStep()
            acc -= Game.STEP; n++
        }
        if (n == 8) acc = 0f
        for (e in g.events) sound(e)
        if (role == Role.HOST) pendingEv.addAll(g.events)
        g.events.clear()
        if (g.exitAsked) { if (role == Role.HOST) duo.send("L"); goHome(); return }
        if (role == Role.HOST) {
            sendT += dt
            if (sendT >= 1f / 60f) {
                duo.send("S " + g.snapshot(pendingEv)); pendingEv.clear()
                sendT = minOf(sendT - 1f / 60f, 1f / 60f)
            }
        }
    }

    private fun sound(e: Sfx) {
        mixer.play(e)
        when (e) { Sfx.GOAL -> pf.buzz(22); Sfx.WIN -> pf.buzz(70); Sfx.BOOM, Sfx.CRASH -> pf.buzz(35); else -> {} }
    }

    // ------------------------------------------------------------------ the link
    private fun pollNet() {
        val d = duo
        var line = d.poll()
        while (line != null) { handle(line); line = d.poll() }
        val st = d.state
        if (lastState == Duo.State.CONNECTED && st != Duo.State.CONNECTED) {
            val was = role
            role = Role.SOLO
            if (was != Role.SOLO) {
                show("The link to the other phone was lost")
                if (screen == Screen.GAME) goHome()
            }
        }
        if (st == Duo.State.CONNECTED && lastState != Duo.State.CONNECTED && linkMode != 0) {
            role = if (linkMode == 1) Role.HOST else Role.GUEST
            linkMode = 0; screen = Screen.HOME; scroll = 0f
            show("Linked with ${d.otherName}")
            mixer.play(Sfx.GO)
        }
        lastState = st
    }

    private fun handle(line: String) {
        val sp = line.indexOf(' ')
        val head = if (sp < 0) line else line.substring(0, sp)
        val rest = if (sp < 0) "" else line.substring(sp + 1)
        if (role == Role.HOST) when (head) {
            "I" -> applyRemote(rest)
            "Z" -> game?.let { if (it.phase != Game.Phase.OVER) it.paused = true }
            "X" -> game?.exitAsked = true
            "L" -> if (screen == Screen.GAME) goHome()
        } else if (role == Role.GUEST) when (head) {
            "S" -> game?.let { g -> for (e in g.apply(rest)) sound(e); snapClock = g.clock; snapAge = 0f }
            "G" -> Games.byId(rest.toIntOrNull() ?: -1)?.let { begin(it) }
            "L" -> if (screen == Screen.GAME) goHome()
        }
    }

    /** The joining phone's fingers, replayed on the host into player 1's pad. */
    private fun applyRemote(s: String) {
        val t = s.split(' ')
        var k = 0
        val pad = pads[1]
        val now = game?.clock ?: 0f
        while (k + 3 < t.size) {
            val op = t[k]; val id = t[k + 1].toIntOrNull() ?: break
            val x = (t[k + 2].toIntOrNull() ?: 0) / 10f; val y = (t[k + 3].toIntOrNull() ?: 0) / 10f
            k += 4
            when (op) {
                "d" -> { val at = (t.getOrNull(k)?.toIntOrNull() ?: 0) / 1000f; k++; pad.down(id, x, y, minOf(at, now)) }
                "m" -> pad.move(id, x, y)
                "u" -> pad.up(id, x, y)
                else -> return
            }
        }
    }

    private fun begin(kind: Kind) {
        val g = kind.make()
        g.mirror = role == Role.GUEST
        g.localPlayer = if (role == Role.GUEST) 1 else 0
        g.localPad = if (role == Role.GUEST) ownPad else null
        g.grace = if (role == Role.HOST) 0.2f else 0f
        g.start()
        pads[0].clear(); pads[1].clear(); ownPad.clear(); owner.clear(); acc = 0f
        pendingEv.clear(); outEvents.setLength(0); snapAge = 0f
        game = g
        screen = Screen.GAME
        Look.lightFlip = role == Role.GUEST
        pf.keepAwake(true)
        mixer.play(Sfx.SELECT)
        if (role == Role.HOST) duo.send("G ${kind.id}")
    }

    private fun goHome() {
        game = null; screen = Screen.HOME
        Look.lightFlip = false
        pads[0].clear(); pads[1].clear(); ownPad.clear(); owner.clear(); uiTouches.clear(); pressed = -1
        pf.keepAwake(false)
    }

    private fun show(s: String) { toast = s; toastT = 3f }

    // ------------------------------------------------------------------ system keys
    /** Back: pauses a game, then leaves it; leaves the link screen; unlinks. False means close the app. */
    fun back(): Boolean {
        when (screen) {
            Screen.GAME -> {
                val g = game ?: return true
                if (role == Role.GUEST) { duo.send(if (g.paused || g.phase == Game.Phase.OVER) "X" else "Z"); return true }
                if (g.paused || g.phase == Game.Phase.OVER || g.phase == Game.Phase.READY) { if (role == Role.HOST) duo.send("L"); goHome() }
                else g.paused = true
                return true
            }
            Screen.LINK -> { duo.stop(); linkMode = 0; screen = Screen.HOME; return true }
            Screen.HOME -> {
                if (role != Role.SOLO) { duo.stop(); role = Role.SOLO; lastState = Duo.State.IDLE; show("Back to one phone"); return true }
                return false
            }
        }
    }

    /** The app went to the background: pause any game in play. */
    fun pause() {
        val g = game ?: return
        if (role == Role.GUEST) { duo.send("Z"); return }
        if (g.phase == Game.Phase.PLAY || g.phase == Game.Phase.COUNT) g.paused = true
        cancelTouches()
    }

    fun cancelTouches() {
        for (pd in pads) for (t in pd.active.toList()) pd.up(t.id, t.x, t.y)
        for (t in ownPad.active.toList()) { ownPad.up(t.id, t.x, t.y); if (role == Role.GUEST) outEvents.append("u ${t.id} ${tenth(t.x)} ${tenth(t.y)} ") }
        owner.clear(); uiTouches.clear(); pressed = -1
    }

    // ------------------------------------------------------------------ touches
    private fun wx(px: Float, py: Float): Float { val x = (px - gox) / gs; return if (role == Role.GUEST) Game.W - x else x }
    private fun wy(px: Float, py: Float): Float { val y = (py - goy) / gs; return if (role == Role.GUEST) Game.H - y else y }
    private fun tenth(v: Float) = Math.round(v * 10f)

    fun down(id: Int, px: Float, py: Float) {
        if (screen == Screen.GAME) {
            val g = game ?: return
            val x = wx(px, py); val y = wy(px, py)
            when (role) {
                Role.SOLO -> { val p = if (y > Look.seamY(x)) 0 else 1; owner[id] = p; pads[p].down(id, x, y, g.clock) }
                Role.HOST -> { owner[id] = 0; pads[0].down(id, x, y, g.clock) }
                Role.GUEST -> {
                    val at = snapClock + snapAge
                    ownPad.down(id, x, y, at)
                    outEvents.append("d $id ${tenth(x)} ${tenth(y)} ${Math.round(at * 1000f)} ")
                }
            }
            return
        }
        val x = px / u; val y = py / u
        uiTouches[id] = UiTouch(id, x, y, x, y)
        pressed = if (screen == Screen.HOME) tileAt(x, y + scroll) else -1
    }

    fun move(id: Int, px: Float, py: Float) {
        if (screen == Screen.GAME) {
            val x = wx(px, py); val y = wy(px, py)
            if (role == Role.GUEST) {
                val t = ownPad.find(id) ?: return
                if (abs(t.x - x) + abs(t.y - y) < 0.5f) return
                ownPad.move(id, x, y); outEvents.append("m $id ${tenth(x)} ${tenth(y)} ")
            } else owner[id]?.let { pads[it].move(id, x, y) }
            return
        }
        val t = uiTouches[id] ?: return
        val x = px / u; val y = py / u
        if (!t.moved && abs(y - t.y0) > 22f) { t.moved = true; pressed = -1 }
        if (t.moved && screen == Screen.HOME) scroll = (scroll - (y - t.y)).coerceIn(0f, scrollMax())
        t.x = x; t.y = y
    }

    fun up(id: Int, px: Float, py: Float) {
        if (screen == Screen.GAME) {
            val x = wx(px, py); val y = wy(px, py)
            if (role == Role.GUEST) { ownPad.up(id, x, y); outEvents.append("u $id ${tenth(x)} ${tenth(y)} ") }
            else owner.remove(id)?.let { pads[it].up(id, x, y) }
            return
        }
        val t = uiTouches.remove(id) ?: return
        pressed = -1
        if (!t.moved) tap(t.x0, t.y0)
    }

    private fun tap(x: Float, y: Float) {
        when (screen) {
            Screen.HOME -> tapHome(x, y + scroll)
            Screen.LINK -> tapLink(x, y)
            else -> {}
        }
    }

    // ------------------------------------------------------------------ drawing
    fun draw(g: Gfx) {
        when (screen) {
            Screen.GAME -> drawGame(g)
            Screen.HOME -> Look.menu { drawHome(g) }
            Screen.LINK -> Look.menu { drawLink(g) }
        }
        if (toastT > 0f) Look.menu {
            g.save(); g.scale(u)
            val a = minOf(1f, toastT * 3f)
            val w = g.textWidth(toast, 32f, Face.BOLD) + 90f
            val y = uiH - 140f
            g.color = Look.alpha(Look.INK, 0.94f * a); g.round(500 - w / 2, y - 48, 500 + w / 2, y + 48, 48f)
            g.color = Look.alpha(Look.SEAL, a); g.circle(500 - w / 2 + 40, y, 8f)
            g.color = Look.alpha(Look.PAPER, a); g.text(toast, 500f + 12f, y, 32f, Face.BOLD)
            g.restore()
        }
    }

    private fun drawGame(g: Gfx) {
        val gm = game ?: return
        Look.useCourt(gm.kind.id)
        g.layer("${gm.kind.id} $role ${sw.toInt()}x${sh.toInt()}") { g.save(); tableFrame(g); gm.drawTable(g); g.restore() }
        g.save()
        tableFrame(g)
        gm.drawTop(g)
        g.restore()
    }

    private fun tableFrame(g: Gfx) {
        g.translate(gox, goy); g.scale(gs)
        if (role == Role.GUEST) { g.translate(Game.W / 2, Game.H / 2); g.rotate(180f); g.translate(-Game.W / 2, -Game.H / 2) }
    }

    // ---- the menu
    private val gridTop get() = if (role == Role.SOLO) 660f else 700f
    private val tileW = 440f
    private val tileH = 236f
    private val tileGap = 28f
    private fun tileRect(i: Int): FloatArray {
        val c = i % 2; val r = i / 2
        val l = 40f + c * (tileW + 40f); val t = gridTop + r * (tileH + tileGap)
        return floatArrayOf(l, t, l + tileW, t + tileH)
    }
    private fun tileAt(x: Float, y: Float): Int {
        for (i in Games.all.indices) { val r = tileRect(i); if (x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3]) return i }
        return -1
    }
    private fun contentH() = tileRect(Games.all.size - 1)[3] + 190f
    private fun scrollMax() = maxOf(0f, contentH() - uiH)

    private fun tapHome(x: Float, y: Float) {
        if (y in 500f..620f) {
            if (x in 170f..500f) {
                if (role != Role.SOLO) { duo.stop(); role = Role.SOLO; lastState = Duo.State.IDLE; show("Back to one phone") }
                mixer.play(Sfx.SELECT); return
            }
            if (x in 500f..830f) {
                if (role == Role.SOLO) { screen = Screen.LINK; linkMode = 0 }
                mixer.play(Sfx.SELECT); return
            }
        }
        val i = tileAt(x, y)
        if (i < 0) return
        if (role == Role.GUEST) { show("${duo.otherName} picks the game"); return }
        begin(Games.all[i])
    }

    private fun drawHome(g: Gfx) {
        g.save(); g.scale(u)
        g.color = Look.PAPER; g.rect(0f, 0f, 1000f, uiH + 10f)
        g.translate(0f, -scroll)
        // the ink band with its soft seam
        val n = 40
        val xs = FloatArray(n + 3); val ys = FloatArray(n + 3)
        xs[0] = 0f; ys[0] = -2000f; xs[1] = 1000f; ys[1] = -2000f
        for (k in 0..n) { val x = 1000f * (n - k) / n; xs[k + 2] = x; ys[k + 2] = 420f - 26f * sin(2 * PI * x / 1000f).toFloat() }
        val th = Look.theme
        g.color = th.band; g.poly(xs, ys, n + 3, fill = true)
        g.color = th.onBand
        g.text("Twain", 500f, 200f, 170f, Face.DISPLAY)
        g.color = Look.alpha(th.onBand, 0.7f)
        g.text("Ten games for two", 500f, 318f, 36f)
        Look.stone(g, 462f, 416f, 30f, 1)
        Look.stone(g, 538f, 424f, 30f, 0)

        // one phone or two
        val segY = 560f
        g.color = Look.INK; g.stroke = 3.5f; g.roundOutline(170f, segY - 52, 830f, segY + 52, 52f)
        val two = role != Role.SOLO
        g.color = Look.INK
        if (!two) g.round(170f, segY - 52, 500f, segY + 52, 52f) else g.round(500f, segY - 52, 830f, segY + 52, 52f)
        g.color = if (!two) Look.PAPER else Look.INK; g.text("One phone", 335f, segY, 34f, Face.BOLD)
        g.color = if (two) Look.PAPER else Look.INK; g.text("Two phones", 665f, segY, 34f, Face.BOLD)
        if (two) {
            g.color = Look.alpha(Look.INK, 0.6f)
            val who = duo.otherName
            g.text(if (role == Role.HOST) "Linked with $who. Pick a game for you both." else "Linked with $who, who picks the game.", 500f, 648f, 28f)
        }

        for ((i, k) in Games.all.withIndex()) {
            val r = tileRect(i)
            val nt = th.tiles.size
            val ti = if (nt == 2) (i / 2 + i % 2) % 2 else intArrayOf(0, 1, 2, 3, 1, 0, 3, 2, 0, 1)[i] % nt
            val fg = th.onTiles[ti]
            val bg = th.tiles[ti]
            val dark = luminance(bg) < 0.5f
            val press = pressed == i
            val inset = if (press) 6f else 0f
            val dim = role == Role.GUEST
            g.color = Look.shadow(if (press) 0.06f else 0.12f)
            g.round(r[0] + 4, r[1] + 9, r[2] + 4, r[3] + 9, 34f)
            g.color = bg; g.round(r[0] + inset, r[1] + inset, r[2] - inset, r[3] - inset, 34f)
            if (!dark) { g.color = Look.alpha(Look.INK, 0.12f); g.stroke = 2f; g.roundOutline(r[0] + inset + 1, r[1] + inset + 1, r[2] - inset - 1, r[3] - inset - 1, 33f) }
            val fa = if (dim) 0.45f else 1f
            g.color = Look.alpha(fg, 0.45f * fa); g.text((i + 1).toString().padStart(2, '0'), r[0] + 38, r[1] + 46, 24f, Face.BOLD, Align.LEFT)
            g.color = Look.alpha(fg, fa); g.text(k.name, r[0] + 36, r[1] + 136, 70f, Face.DISPLAY, Align.LEFT)
            g.color = Look.alpha(fg, 0.62f * fa); g.text(k.sort, r[0] + 38, r[1] + 192, 27f, Face.TEXT, Align.LEFT)
            Look.iconAccent = if (bg == th.token) th.dark else if (bg == th.dark) th.token else th.token
            k.icon(g, r[2] - 92f, r[1] + 104f, 68f, Look.alpha(fg, fa))
        }
        val foot = tileRect(Games.all.size - 1)[3] + 80f
        g.color = Look.alpha(Look.INK, 0.45f)
        g.text("In a game, hold the small round mark by the middle line to pause.", 500f, foot, 26f)
        g.restore()
    }

    // ---- linking two phones
    private fun tapLink(x: Float, y: Float) {
        if (x < 300f && y < 160f) { back(); return }
        when (linkMode) {
            0 -> {
                if (Look.inRect(x, y, 500f, 880f, 720f, 180f)) { duo.host(); linkMode = 1; mixer.play(Sfx.SELECT) }
                else if (Look.inRect(x, y, 500f, 1140f, 720f, 180f)) { duo.browse(); linkMode = 2; mixer.play(Sfx.SELECT) }
            }
            1 -> if (Look.inRect(x, y, 500f, 1220f, 420f, 120f)) { duo.stop(); linkMode = 0 }
            2 -> {
                val found = duo.found.toList()
                for ((i, p) in found.withIndex()) if (Look.inRect(x, y, 500f, 900f + i * 140f, 720f, 120f)) { duo.join(p); mixer.play(Sfx.SELECT); return }
                if (Look.inRect(x, y, 500f, 900f + maxOf(1, found.size) * 140f + 60f, 420f, 120f)) { duo.stop(); linkMode = 0 }
            }
        }
    }

    private fun drawLink(g: Gfx) {
        g.save(); g.scale(u)
        g.color = Look.PAPER; g.rect(0f, 0f, 1000f, uiH + 10f)
        g.color = Look.alpha(Look.INK, 0.7f); g.text("‹  Back", 60f, 96f, 34f, Face.BOLD, Align.LEFT)
        g.color = Look.INK; g.text("Two phones", 500f, 280f, 120f, Face.DISPLAY)
        g.color = Look.alpha(Look.INK, 0.7f)
        var y = Draw2.paragraph(g, "Put both phones on the same Wi-Fi. With no Wi-Fi around, turn on one phone's hotspot and connect the other phone to it.", 500f, 420f, 780f, 34f)
        Draw2.paragraph(g, "One phone hosts and picks the games; the other joins. Each of you then plays on your own screen.", 500f, y + 24f, 780f, 34f)
        val st = duo.state
        when (linkMode) {
            0 -> {
                Look.pill(g, 500f, 880f, 720f, 170f, "Host", Look.INK, Look.PAPER, true, 56f, Face.DISPLAY)
                g.color = Look.alpha(Look.INK, 0.5f); g.text("This phone waits and picks the games", 500f, 994f, 27f)
                Look.pill(g, 500f, 1140f, 720f, 170f, "Join", Look.INK, Look.PAPER, false, 56f, Face.DISPLAY)
                g.color = Look.alpha(Look.INK, 0.5f); g.text("Find the phone that is hosting", 500f, 1254f, 27f)
            }
            1 -> {
                orbit(g, 500f, 900f)
                g.color = Look.INK; g.text(if (st == Duo.State.FAILED) "Couldn't start hosting" else "Waiting for the other phone", 500f, 1060f, 40f, Face.DISPLAY)
                g.color = Look.alpha(Look.INK, 0.55f); g.text("On the other phone, tap Two phones, then Join.", 500f, 1120f, 28f)
                Look.pill(g, 500f, 1220f, 400f, 110f, "Cancel", Look.INK, Look.PAPER, false)
            }
            2 -> {
                val found = duo.found.toList()
                if (found.isEmpty()) {
                    orbit(g, 500f, 900f)
                    g.color = Look.INK; g.text("Looking for a hosting phone", 500f, 1040f + 0f, 40f, Face.DISPLAY)
                } else for ((i, p) in found.withIndex()) Look.pill(g, 500f, 900f + i * 140f, 720f, 120f, p.name, Look.INK, Look.PAPER, true, 40f)
                if (st == Duo.State.CONNECTING) { g.color = Look.alpha(Look.INK, 0.6f); g.text("Joining…", 500f, 780f, 30f) }
                if (st == Duo.State.FAILED) { g.color = Look.SEAL; g.text("Couldn't join. Try again, or check the Wi-Fi.", 500f, 780f, 30f) }
                Look.pill(g, 500f, 900f + maxOf(1, found.size) * 140f + 60f + (if (found.isEmpty()) 120f else 0f), 400f, 110f, "Cancel", Look.INK, Look.PAPER, false)
            }
        }
        g.color = Look.alpha(Look.INK, 0.4f)
        g.text("This phone shows as ${com.umasankar.duo.DuoHello.clean(pf.phoneName)}", 500f, uiH - 90f, 26f)
        g.restore()
    }

    private fun luminance(c: Int): Float = (0.299f * (c shr 16 and 0xFF) + 0.587f * (c shr 8 and 0xFF) + 0.114f * (c and 0xFF)) / 255f

    /** Two stones circling each other while the phones look for one another. */
    private fun orbit(g: Gfx, cx: Float, cy: Float) {
        val a = time * 2.4f
        val r = 54f
        Look.stone(g, cx + cos(a) * r, cy + sin(a) * r, 28f, 0)
        Look.stone(g, cx - cos(a) * r, cy - sin(a) * r, 28f, 1)
    }
}
