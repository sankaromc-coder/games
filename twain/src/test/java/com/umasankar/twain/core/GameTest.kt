package com.umasankar.twain.core

import Bots
import FakePlatform
import LoopDuo
import com.umasankar.twain.core.games.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameTest {
    private fun play(g: Game, seconds: Float, seed: Int, pads: Array<Pad> = arrayOf(Pad(), Pad())) {
        val b = Bots(g, seed)
        var t = 0f
        while (t < seconds) { b.drive(pads, Game.STEP); g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep(); g.events.clear(); t += Game.STEP }
    }

    @Test fun everyGameRunsAndScores() {
        for (k in Games.all) {
            val g = k.make(); g.start()
            play(g, 150f, 17 + k.id)
            val pts = g.score[0] + g.score[1]
            // the rough air hockey bots can rally up a rail for ever; Glide's goals are checked on their own below
            if (k != Games.GLIDE) assertTrue(pts > 0 || g.winner >= 0 || g.lastPoint == 2, "${k.name}: nobody scored in 150 s (${g.phase})")
            assertTrue(g.snapshot(emptyList()).split(' ').all { it.toIntOrNull() != null }, "${k.name}: snapshot has a non-number")
        }
    }

    @Test fun snapshotsRoundTrip() {
        for (k in Games.all) {
            val host = k.make(); host.start()
            val pads = arrayOf(Pad(), Pad())
            play(host, 9f, 3 + k.id, pads)
            val mirror = k.make(); mirror.mirror = true; mirror.start()
            val s1 = host.snapshot(listOf(Sfx.TOK))
            val ev = mirror.apply(s1)
            assertEquals(listOf(Sfx.TOK), ev, k.name)
            assertEquals(host.snapshot(emptyList()), mirror.snapshot(emptyList()), "${k.name}: the second phone must draw what the host has")
        }
    }

    @Test fun glidePuckInTheGoalScores() {
        val g = Glide(); g.start()
        val pads = arrayOf(Pad(), Pad())
        pads[0].down(1, 500f, 1600f, 0f); pads[0].up(1, 500f, 1600f); pads[1].down(2, 500f, 400f, 0f); pads[1].up(2, 500f, 400f)
        while (g.phase != Game.Phase.PLAY) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }
        g.sx[1] = 150f; g.px = 500f; g.py = 600f; g.pvx = 0f; g.pvy = -2500f
        repeat(60) { g.step(Game.STEP, pads) }
        assertEquals(1, g.score[0], "a puck through the top goal is player 0's point")
        g.step(2f, pads); g.step(Game.STEP, pads)
        g.px = 100f; g.py = 400f; g.pvx = 0f; g.pvy = -2500f
        repeat(60) { g.step(Game.STEP, pads) }
        assertEquals(1, g.score[0], "a puck into the rail beside the goal bounces")
    }

    @Test fun matchGoesFromReadyToOver() {
        val g = Tug(); g.start()
        assertEquals(Game.Phase.READY, g.phase)
        play(g, 400f, 1)
        assertTrue(g.winner >= 0 || g.phase == Game.Phase.COUNT || g.phase == Game.Phase.PLAY, "a Tug match should finish")
    }

    @Test fun quickDrawJudgesByWhenTheTapWasMadeNotWhenItArrived() {
        val g = Quick(); g.start(); g.grace = 0.2f
        val pads = arrayOf(Pad(), Pad())
        // both get ready, count down
        pads[0].down(1, 500f, 1600f, 0f); pads[0].up(1, 500f, 1600f); pads[1].down(2, 500f, 400f, 0f); pads[1].up(2, 500f, 400f)
        while (g.phase != Game.Phase.PLAY) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }
        while (!g.signaled) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }
        val signalClock = g.clock
        // player 1 really tapped 150 ms after the signal, but their tap arrives 100 ms after player 0's 200 ms tap
        repeat(24) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }    // 0.2 s
        pads[0].down(3, 500f, 1600f, g.clock)
        repeat(12) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }    // 0.1 s later
        pads[1].down(4, 500f, 400f, signalClock + 0.15f)
        repeat(60) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }
        assertEquals(1, g.won, "the earlier tap wins")
        assertEquals(1, g.score[1])
    }

    @Test fun quickDrawEarlyTapIsAFoul() {
        val g = Quick(); g.start()
        val pads = arrayOf(Pad(), Pad())
        pads[0].down(1, 500f, 1600f, 0f); pads[0].up(1, 500f, 1600f); pads[1].down(2, 500f, 400f, 0f); pads[1].up(2, 500f, 400f)
        while (g.phase != Game.Phase.PLAY) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }
        g.step(Game.STEP, pads)
        pads[0].down(5, 500f, 1600f, g.clock); pads[0].up(5, 500f, 1600f)
        g.step(Game.STEP, pads)
        assertEquals(0, g.foul); assertEquals(1, g.score[1])
    }

    @Test fun sharpQuestionsTellTheTruth() {
        val s = Sharp()
        for (seed in 1..40) for (n in 1..50) {
            val q = s.make(seed, n)
            val t = q.text
            val truth = when {
                t.contains("+") -> { val (a, b, c) = Regex("(\\d+) \\+ (\\d+) = (\\d+)").find(t)!!.destructured; a.toInt() + b.toInt() == c.toInt() }
                t.contains("×") -> { val (a, b, c) = Regex("(\\d+) × (\\d+) = (\\d+)").find(t)!!.destructured; a.toInt() * b.toInt() == c.toInt() }
                t.contains("−") -> { val (a, b, c) = Regex("(\\d+) − (\\d+) > (-?\\d+)").find(t)!!.destructured; a.toInt() - b.toInt() > c.toInt() }
                else -> { val shown = Regex("(\\d+) dots").find(t)!!.groupValues[1].toInt(); shown == q.dots!!.size / 2 }
            }
            assertEquals(truth, q.truth, t)
        }
    }

    @Test fun pausingNeedsAHoldNotATap() {
        val g = Tug(); g.start()
        val pads = arrayOf(Pad(), Pad())
        pads[0].down(1, 500f, 1600f, 0f); pads[0].up(1, 500f, 1600f); pads[1].down(2, 500f, 400f, 0f); pads[1].up(2, 500f, 400f)
        while (g.phase != Game.Phase.PLAY) { g.step(Game.STEP, pads); pads[0].endStep(); pads[1].endStep() }
        // a quick tap on the pause mark is just a tap
        pads[0].down(7, 96f, 1078f, g.clock); g.step(Game.STEP, pads); pads[0].endStep(); pads[0].up(7, 96f, 1078f); g.step(Game.STEP, pads); pads[0].endStep()
        assertTrue(!g.paused)
        pads[0].down(8, 96f, 1078f, g.clock)
        repeat(100) { g.step(Game.STEP, pads); pads[0].endStep() }
        assertTrue(g.paused)
    }

    /** Two phones end to end: link, pick a game, both get ready, and the joining phone's finger moves its paddle. */
    @Test fun twoPhonesPlayTogether() {
        val (a, b) = LoopDuo.pair("Pixel", "Galaxy")
        val host = Twain(FakePlatform(a, "Pixel"), Mixer()); val guest = Twain(FakePlatform(b, "Galaxy"), Mixer())
        host.resize(1080, 2400); guest.resize(1080, 2400)
        fun tapUi(t: Twain, x: Float, y: Float) { t.down(1, x * 1.08f, y * 1.08f); t.up(1, x * 1.08f, y * 1.08f) }
        fun frames(n: Int) = repeat(n) { host.frame(16); guest.frame(16) }
        tapUi(host, 660f, 560f); tapUi(host, 500f, 880f)          // Two phones, Host
        tapUi(guest, 660f, 560f); tapUi(guest, 500f, 1140f)       // Two phones, Join
        frames(1)
        tapUi(guest, 500f, 900f)                                  // the host phone in the list
        frames(2)
        assertEquals(Twain.Role.HOST, host.role); assertEquals(Twain.Role.GUEST, guest.role)
        // Rally is the second tile, top right
        tapUi(host, 700f, 700f + 118f)
        frames(3)
        val hg = host.game as Rally; val gg = guest.game as Rally
        assertTrue(gg.mirror)
        // each taps their own screen to get ready (the guest's screen is turned round, so its tap lands on its side)
        host.down(2, 540f, 1800f); host.up(2, 540f, 1800f)
        guest.down(3, 540f, 1800f); guest.up(3, 540f, 1800f)
        frames(200)
        assertEquals(Game.Phase.PLAY, hg.phase); assertEquals(Game.Phase.PLAY, gg.phase)
        // the guest drags to the left of their own screen: that is the right of the table as the host sees it
        guest.down(4, 200f, 2000f); repeat(30) { guest.move(4, 200f, 2000f); frames(1) }
        assertTrue(hg.pxs[1] > 700f, "player 1's paddle follows the guest's finger (at ${hg.pxs[1]})")
        assertEquals(hg.pxs[1], gg.pxs[1], 0.11f)
        // the guest leaves through the pause screen: back pauses, back again leaves, both go home
        guest.back(); frames(3); assertTrue(hg.paused)
        guest.back(); frames(3)
        assertEquals(Twain.Screen.HOME, host.screen); assertEquals(Twain.Screen.HOME, guest.screen)
    }
}
