package com.umasankar.monsoon.core

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MonsoonTest {
    private val assets = File(System.getProperty("monsoon.assets") ?: "../src/main/assets")
    private fun level() = Level.parse(File(assets, "levels/1.txt").readText())

    @Test fun levelHasStartGateAndCheckpoint() {
        val lv = level()
        assertEquals(14, lv.rows)
        assertTrue(lv.spawns.count { it.kind == '@' } == 1, "one start")
        assertTrue(lv.spawns.any { it.kind == 'G' }, "a gate")
        assertTrue(lv.spawns.any { it.kind == 'P' }, "a checkpoint")
        assertTrue(lv.spawns.any { it.kind == 'K' }, "the kite")
        assertTrue(lv.spawns.any { it.kind == 'H' }, "a knothole")
    }

    @Test fun gapsAreJumpableOrBridged() {
        // a run of columns with no ground must be short, or have a bridge, lily pads or a swing root in it
        val lv = level()
        var c = 0
        while (c < lv.cols) {
            if (lv.groundTop(c) < 0) {
                val start = c
                while (c < lv.cols && lv.groundTop(c) < 0) c++
                val width = c - start
                val helped = (start until c).any { col -> (0 until lv.rows).any { lv.bridge(col, it) } } ||
                    lv.spawns.any { (it.kind == 'L' || it.kind == 'S') && it.col in start until c }
                assertTrue(width <= 3 || helped, "gap of $width at column $start has no way across")
            } else c++
        }
    }

    @Test fun trunksStandOnGroundAndKnotholesSitOnTrunks() {
        val lv = level()
        for (t in lv.spawns.filter { it.kind == 'T' }) {
            assertTrue(lv.groundTop(t.col) > 0 && lv.groundTop(t.col + 1) > 0, "trunk at ${t.col} needs ground under both columns")
        }
        for (h in lv.spawns.filter { it.kind == 'H' }) {
            assertTrue(lv.spawns.any { it.kind == 'T' && (h.col == it.col || h.col == it.col + 1) }, "knothole at ${h.col} has no trunk")
        }
    }

    @Test fun songsLineUp() {
        for (s in listOf(Tunes.JUNGLE, Tunes.TITLE)) {
            assertEquals(0, s.lead.size % 16, "lead is whole bars")
            assertEquals(s.lead.size, s.bass.size, "bass matches lead")
            assertEquals(s.lead.size, s.harm.size, "chords match lead")
            assertEquals(s.lead.size, s.drums.length, "drums match lead")
            for (n in s.lead + s.bass + s.harm) if (n != "-" && n != ".") assertTrue(Chip.hz(n) in 40.0..3000.0, "note $n")
        }
    }

    @Test fun soundsAreMadeAndQuiet() {
        for (s in Sfx.entries) {
            val d = Chip.make(s)
            assertTrue(d.isNotEmpty(), "$s is empty")
            assertTrue(d.maxOf { kotlin.math.abs(it) } < 1.6f, "$s is too loud")
        }
    }

    @Test fun sessionSurvivesASave() {
        val s = Session(1).apply { score = 4250; lives = 2; fruit = 12; checkpoint = 110; taken += 7; taken += 100000 + 144 * 100 + 7 }
        val back = Session.decode(s.encode())!!
        assertEquals(4250, back.score); assertEquals(2, back.lives); assertEquals(110, back.checkpoint)
        assertEquals(s.taken, back.taken)
        assertEquals(null, Session.decode("rubbish"))
    }

    @Test fun layoutFitsTheFold() {
        val l = Layout()
        l.compute(2184, 1968)    // open, sideways
        assertEquals(Layout.Mode.BOTTOM, l.mode); assertEquals(224, l.ph); assertTrue(l.pw in 288..400)
        l.compute(1968, 2184)    // open, upright
        assertEquals(Layout.Mode.BOTTOM, l.mode)
        l.compute(2520, 1080)    // closed, sideways
        assertEquals(Layout.Mode.SIDES, l.mode); assertTrue(l.px >= 80)
        l.compute(1080, 2520)    // closed, upright
        assertEquals(Layout.Mode.BOTTOM, l.mode)
        l.compute(1920, 1080)    // a 16:9 phone sideways: controls float
        assertEquals(Layout.Mode.OVERLAY, l.mode)
        // every button sits on the screen
        for (sz in listOf(2184 to 1968, 1968 to 2184, 2520 to 1080, 1080 to 2520, 1920 to 1080)) {
            l.compute(sz.first, sz.second)
            for (b in l.buttons.values) assertTrue(b.cx - b.r >= 0 && b.cx + b.r <= l.lw && b.cy - b.r >= 0 && b.cy + b.r <= l.lh, "${b.b} off screen at $sz")
        }
    }

    @Test fun fontHasEveryLetterUsed() {
        for (s in listOf("MONSOON", "A JUNGLE RUN", "CONTINUE", "NEW GAME", "SOUND ON OFF", "MUSIC", "PAUSED", "RESTART FROM CHECKPOINT",
                "GAME OVER", "LEVEL 1 CLEAR", "BANYAN DAWN", "MORE LEVELS ARE ON THE WAY", "ENERGY BONUS", "0123456789")) {
            assertTrue(Font.width(s) > 0)
        }
    }
}
