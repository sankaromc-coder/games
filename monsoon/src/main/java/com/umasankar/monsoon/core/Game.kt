package com.umasankar.monsoon.core

import kotlin.math.sin

/** What the phone provides: saved values, a buzz, and quitting. */
interface Platform {
    fun load(key: String): String?
    fun save(key: String, value: String?)
    fun buzz(ms: Int)
    fun quit()
}

/**
 * Monsoon: the whole game. One tick is 1/60 s; draw() paints the whole screen (playfield and controls) into [pix].
 */
class Game(private val pf: Platform, private val mixer: Mixer, atlas: Atlas, private val levelText: (Int) -> String?) : Feedback {
    enum class State { TITLE, PLAY, PAUSE, FADE, OVER, CLEAR }

    val layout = Layout()
    val pix = Pix(384, 224).also { it.atlas = atlas }
    val input = Input()
    var state = State.TITLE; private set
    private var world: World? = null
    /** For the preview's autopilot and tests. */
    val currentWorld get() = world
    private var session: Session? = null
    private var level: Level? = null
    private var time = 0
    private var stateT = 0
    private var best = pf.load("best")?.toIntOrNull() ?: 0
    private var cleared = pf.load("cleared") == "1"
    private var fadeBack = false
    private var banner = 0
    private var menu: Menu? = null
    private var titleStep = 0f
    private val titleKite = Kite()
    private val titleHero = Hero(0f, 176f)

    init {
        mixer.sound = pf.load("sound") != "0"
        mixer.music = pf.load("music") != "0"
        toTitle()
    }

    // ------------------------------------------------------------------ platform hooks

    fun resize(sw: Int, sh: Int, cutTop: Int = 0, cutBottom: Int = 0) {
        layout.compute(sw, sh, cutTop, cutBottom)
        pix.resize(layout.lw, layout.lh)
        world?.pw = layout.pw
    }

    /** Back gesture: pause the game, or step out of a menu. Returns false when the app should close. */
    fun back(): Boolean = when (state) {
        State.PLAY -> { pause(); true }
        State.PAUSE -> { resume(); true }
        State.TITLE -> false
        else -> { toTitle(); true }
    }

    /** The app went to the background. */
    fun pause() {
        if (state == State.PLAY) {
            state = State.PAUSE; stateT = 0
            menu = pauseMenu()
            mixer.song(null)
            sfx(Sfx.SELECT)
        }
        saveContinue()
    }

    private fun resume() {
        state = State.PLAY; stateT = 0; menu = null
        mixer.song(Tunes.JUNGLE)
    }

    override fun sfx(s: Sfx) = mixer.play(s)
    override fun buzz(ms: Int) = pf.buzz(ms)

    // ------------------------------------------------------------------ flow

    private fun toTitle() {
        state = State.TITLE; stateT = 0
        world = null
        menu = titleMenu()
        mixer.song(Tunes.TITLE)
    }

    private fun titleMenu(): Menu {
        val items = ArrayList<Menu.Item>()
        val saved = Session.decode(pf.load("continue"))
        if (saved != null) items += Menu.Item({ "CONTINUE" }) { start(saved) }
        items += Menu.Item({ if (saved != null) "NEW GAME" else "PLAY" }) { start(Session()) }
        items += Menu.Item({ "SOUND  " + if (mixer.sound) "ON" else "OFF" }) { toggleSound() }
        items += Menu.Item({ "MUSIC  " + if (mixer.music) "ON" else "OFF" }) { toggleMusic() }
        return Menu(items)
    }

    private fun pauseMenu() = Menu(listOf(
        Menu.Item({ "RESUME" }) { resume() },
        Menu.Item({ "RESTART FROM CHECKPOINT" }) { restartFromCheckpoint() },
        Menu.Item({ "SOUND  " + if (mixer.sound) "ON" else "OFF" }) { toggleSound() },
        Menu.Item({ "MUSIC  " + if (mixer.music) "ON" else "OFF" }) { toggleMusic() },
        Menu.Item({ "MAIN MENU" }) { saveContinue(); toTitle() },
    ))

    private fun toggleSound() { mixer.sound = !mixer.sound; pf.save("sound", if (mixer.sound) "1" else "0") }
    private fun toggleMusic() {
        mixer.music = !mixer.music; pf.save("music", if (mixer.music) "1" else "0")
    }

    private fun start(s: Session) {
        session = s
        val text = levelText(s.level) ?: levelText(1)!!
        level = Level.parse(text)
        newWorld()
        banner = 100
        saveContinue()
    }

    private fun newWorld() {
        world = World(level!!, session!!, this, layout.pw)
        state = State.PLAY; stateT = 0; menu = null
        mixer.song(Tunes.JUNGLE)
    }

    private fun restartFromCheckpoint() {
        val s = session ?: return
        newWorld()
    }

    private fun saveContinue() {
        val s = session ?: return
        if (state == State.OVER || state == State.CLEAR) return
        pf.save("continue", s.encode())
    }

    private fun recordBest() {
        val s = session ?: return
        if (s.score > best) { best = s.score; pf.save("best", best.toString()) }
    }

    // ------------------------------------------------------------------ tick

    fun tick() {
        time++
        stateT++
        input.poll(layout)
        when (state) {
            State.TITLE -> {
                titleStep += 1.4f
                titleHero.t++
                titleHero.x = layout.pw * 0.28f + 12; titleHero.y = 176f; titleHero.vx = 1.4f; titleHero.ground = true
                titleHero.animate()
                titleKite.tick(titleHero)
                menu?.update(input, this, layout)
            }
            State.PLAY -> {
                val w = world ?: return
                if (input.pressed(Btn.PAUSE)) { pause(); return }
                if (banner > 0) banner--
                w.tick(input)
                when (w.result) {
                    World.Result.DIED -> {
                        val s = session!!
                        s.lives--
                        recordBest()
                        if (s.lives <= 0) {
                            state = State.OVER; stateT = 0
                            pf.save("continue", null)
                            mixer.song(null); sfx(Sfx.OVER)
                            menu = Menu(listOf(
                                Menu.Item({ "TRY AGAIN" }) { start(Session(s.level)) },
                                Menu.Item({ "MAIN MENU" }) { toTitle() },
                            ))
                        } else {
                            state = State.FADE; stateT = 0; fadeBack = false
                            saveContinue()
                        }
                    }
                    World.Result.CLEARED -> {
                        val s = session!!
                        recordBest()
                        cleared = true; pf.save("cleared", "1")
                        pf.save("continue", null)
                        state = State.CLEAR; stateT = 0
                        menu = Menu(listOf(
                            Menu.Item({ "PLAY AGAIN" }) { start(Session(s.level)) },
                            Menu.Item({ "MAIN MENU" }) { toTitle() },
                        ))
                    }
                    else -> {}
                }
            }
            State.PAUSE -> { if (input.pressed(Btn.PAUSE)) { resume(); return }; menu?.update(input, this, layout) }
            State.FADE -> { if (stateT == 24) newWorld().also { state = State.FADE; stateT = 24; fadeBack = true } else if (stateT >= 48) { state = State.PLAY; stateT = 0 } }
            State.OVER, State.CLEAR -> if (stateT > 50) menu?.update(input, this, layout)
        }
    }

    // ------------------------------------------------------------------ draw

    fun draw() {
        val p = pix
        val l = layout
        p.reset()
        p.fill(DECK)
        p.view(l.px, l.py, l.pw, l.ph)
        when (state) {
            State.TITLE -> drawTitle(p)
            else -> {
                world?.draw(p)
                when (state) {
                    State.PLAY -> if (banner > 0) drawBanner(p)
                    State.PAUSE -> { dim(p, 8); Font.outlined(p, "PAUSED", l.pw / 2 - Font.width("PAUSED", 3) / 2, 34, WHITE, WHITE, INK, 3); menu?.draw(p, l, 74) }
                    State.FADE -> fade(p, if (!fadeBack) stateT * 16 / 24 else (48 - stateT) * 16 / 24)
                    State.OVER -> drawOver(p)
                    State.CLEAR -> drawClear(p)
                    else -> {}
                }
            }
        }
        p.reset()
        Deck.draw(p, l, input, state == State.PLAY)
    }

    private fun drawTitle(p: Pix) {
        val pw = layout.pw
        val cam = titleStep
        Scenery.back(p, cam, time, pw)
        Scenery.shafts(p, cam, pw)
        Scenery.canopy(p, cam, pw)
        val a = p.atlas
        // a strip of ground that runs past under the hero
        val off = Math.floorMod(cam.toInt(), 16)
        var x = -off
        while (x < pw) {
            p.draw(a["t_grass"], x, 176); p.draw(a["t_soil"], x, 192); p.draw(a["t_soil_low"], x, 208)
            x += 16
        }
        val fx = Math.floorMod(-(cam * 1.0f).toInt(), pw + 60) - 30
        p.draw("fern", fx, 166)
        titleKite.drawBehind(p, 0, titleHero, time)
        titleHero.draw(p, 0, worldStub)
        // the name, in the raincoat's yellow
        val name = "MONSOON"
        val sc = if (pw >= 340) 4 else 3
        val tw = Font.width(name, sc)
        val ty = 30 + (sin(time * 0.04) * 1.5).toInt()
        Font.outlined(p, name, pw / 2 - tw / 2, ty, YELLOW, PALE, INK, sc)
        Font.center(p, "A JUNGLE RUN", pw / 2, ty + 7 * sc + 8, WHITE, INK)
        menu?.draw(p, layout, ty + 7 * sc + 26)
        if (best > 0) {
            val s = "BEST " + best.toString().padStart(6, '0') + if (cleared) "  *" else ""
            Font.draw(p, s, pw - Font.width(s) - 6, 212, WHITE, INK)
        }
    }

    private val worldStub by lazy { World(Level.parse(STUB), Session(), this, 0) }

    private fun drawBanner(p: Pix) {
        val k = banner
        if (k < 10 && k % 2 == 0) return
        val s = session ?: return
        val pw = layout.pw
        val title = "LEVEL ${s.level}"
        val sub = level?.name?.uppercase() ?: ""
        p.shade(0, 86, pw, 52, INK, 10)
        Font.outlined(p, title, pw / 2 - Font.width(title, 2) / 2, 92, WHITE, WHITE, INK, 2)
        Font.center(p, sub, pw / 2, 112, YELLOW, INK)
        if (s.level == 1 && s.checkpoint < 0) Font.center(p, "FRUIT KEEPS YOUR LEAVES GREEN", pw / 2, 125, PALE, INK)
    }

    private fun drawOver(p: Pix) {
        val pw = layout.pw
        dim(p, minOf(10, stateT / 3))
        if (stateT < 20) return
        Font.outlined(p, "GAME OVER", pw / 2 - Font.width("GAME OVER", 3) / 2, 44, WHITE, WHITE, INK, 3)
        val s = session ?: return
        Font.center(p, "SCORE " + s.score.toString().padStart(6, '0'), pw / 2, 80, YELLOW, INK)
        Font.center(p, "BEST " + best.toString().padStart(6, '0'), pw / 2, 92, WHITE, INK)
        if (stateT > 50) menu?.draw(p, layout, 118)
    }

    private fun drawClear(p: Pix) {
        val pw = layout.pw
        val s = session ?: return
        dim(p, minOf(9, stateT / 3))
        if (stateT < 14) return
        val t = "LEVEL ${s.level} CLEAR"
        Font.outlined(p, t, pw / 2 - Font.width(t, 2) / 2, 30, YELLOW, PALE, INK, 2)
        Font.center(p, level?.name?.uppercase() ?: "", pw / 2, 52, WHITE, INK)
        Font.center(p, "FRUIT  " + s.fruit, pw / 2, 72, WHITE, INK)
        Font.center(p, "ENERGY BONUS  " + (world?.bonus ?: 0), pw / 2, 84, WHITE, INK)
        Font.center(p, "SCORE  " + s.score.toString().padStart(6, '0'), pw / 2, 96, YELLOW, INK)
        Font.center(p, "MORE LEVELS ARE ON THE WAY", pw / 2, 114, PALE, INK)
        if (stateT > 50) menu?.draw(p, layout, 134)
    }

    private fun dim(p: Pix, k: Int) = p.shade(0, 0, layout.pw, layout.ph, INK, k.coerceIn(0, 12))
    private fun fade(p: Pix, k: Int) = p.shade(0, 0, layout.pw, layout.ph, Pix.rgb(0, 0, 0), k.coerceIn(0, 16))

    companion object {
        val DECK = Pix.rgb(18, 18, 20)
        val YELLOW = Pix.rgb(248, 200, 48)
        val PALE = Pix.rgb(255, 240, 160)
        private val STUB = (0 until Level.ROWS).joinToString("\n") { "................" }
    }
}

/** A list of choices drawn in the playfield: tap one, or move with the arrows and pick with jump. */
class Menu(private val items: List<Item>) {
    class Item(val label: () -> String, val action: () -> Unit)

    private var sel = 0
    private val rects = ArrayList<IntArray>()   // x, y, w, h in screen game pixels

    fun update(input: Input, game: Feedback, layout: Layout) {
        if (input.pressed(Btn.RIGHT)) { sel = (sel + 1) % items.size; game.sfx(Sfx.SELECT) }
        if (input.pressed(Btn.LEFT)) { sel = (sel + items.size - 1) % items.size; game.sfx(Sfx.SELECT) }
        if (input.pressed(Btn.JUMP)) { game.sfx(Sfx.SELECT); items[sel].action(); return }
        val tap = input.takeTap() ?: return
        for ((i, r) in rects.withIndex()) {
            if (tap[0] >= r[0] - 6 && tap[0] < r[0] + r[2] + 6 && tap[1] >= r[1] - 4 && tap[1] < r[1] + r[3] + 4) {
                sel = i; game.sfx(Sfx.SELECT); items[i].action(); return
            }
        }
    }

    fun draw(p: Pix, l: Layout, y0: Int) {
        rects.clear()
        val w = maxOf(120, items.maxOf { Font.width(it.label()) } + 32)
        val h = items.size * 16 + 8
        val x0 = l.pw / 2 - w / 2
        p.shade(x0, y0 - 6, w, h, INK, 10)
        for (i in 0 until w) { p.dot(x0 + i, y0 - 6, Pix.rgb(255, 255, 255)); p.dot(x0 + i, y0 - 7 + h, Pix.rgb(120, 112, 130)) }
        for ((i, it) in items.withIndex()) {
            val s = it.label()
            val y = y0 + i * 16
            val on = i == sel
            Font.center(p, s, l.pw / 2, y, if (on) Game.YELLOW else WHITE, INK)
            if (on) p.draw("seed", l.pw / 2 - Font.width(s) / 2 - 13, y - 1)
            rects += intArrayOf(l.px + x0, l.py + y - 4, w, 15)
        }
    }
}
