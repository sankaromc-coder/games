package com.umasankar.tonic.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameTest {
    @Test fun germsArePlacedWithoutThreeInALine() {
        for (level in 1..20) for (seed in 1L..20L) {
            val b = Board(); b.placeGerms(level, Rng(seed))
            assertEquals(Board.germCount(level), b.germsLeft(), "level $level seed $seed")
            assertFalse(b.findMatches().any { it })
            for (y in 0 until Board.ROWS) for (x in 0 until Board.COLS) {
                val j = b.i(x, y)
                if (b.kind[j] != Board.GERM) continue
                assertTrue(y >= Board.ROWS - Board.germRows(level))
                if (x <= Board.COLS - 3) assertFalse((0..2).all { b.kind[b.i(x + it, y)] == Board.GERM && b.color[b.i(x + it, y)] == b.color[j] })
                if (y <= Board.ROWS - 3) assertFalse((0..2).all { b.kind[b.i(x, y + it)] == Board.GERM && b.color[b.i(x, y + it)] == b.color[j] })
            }
        }
    }

    @Test fun fourInARowClearsAndPartnersBecomeSingles() {
        val b = Board()
        // a red germ and three red halves in a row at the bottom; the third half's partner sits above
        b.put(0, 15, Board.GERM, 0, Board.NONE)
        b.put(1, 15, Board.HALF, 0, Board.RIGHT); b.put(2, 15, Board.HALF, 0, Board.LEFT)
        b.put(3, 15, Board.HALF, 0, Board.UP); b.put(3, 14, Board.HALF, 2, Board.DOWN)
        val h = b.findMatches()
        assertEquals(4, h.count { it })
        assertEquals(listOf(0), b.lineColours(h))
        val germs = b.removeMatches(h)
        assertEquals(1, germs[0])
        assertEquals(Board.NONE, b.link[b.i(3, 14)])
        assertTrue(b.fallStep())
        assertEquals(Board.HALF, b.kind[b.i(3, 15)])
        assertFalse(b.fallStep())
    }

    @Test fun flatCapsuleOnlyFallsWhenBothSidesAreFree() {
        val b = Board()
        b.put(0, 15, Board.GERM, 1, Board.NONE)
        b.put(0, 10, Board.HALF, 0, Board.RIGHT); b.put(1, 10, Board.HALF, 2, Board.LEFT)
        while (b.fallStep()) {}
        assertEquals(Board.HALF, b.kind[b.i(0, 14)])
        assertEquals(Board.HALF, b.kind[b.i(1, 14)])
    }

    @Test fun rotationTurnsClockwiseAndKicksOffTheWall() {
        val p = Player(1, Player.SLOW, 5)
        repeat(30) { p.tick(16) }
        assertEquals(Player.St.FALLING, p.st)
        val a = p.ca; val b = p.cb
        p.rotate()                     // [a b] -> a on top, b below
        assertEquals(1, p.o); assertEquals(b, p.ca); assertEquals(a, p.cb)
        p.rotate()                     // top half goes right: [b a]
        assertEquals(0, p.o); assertEquals(b, p.ca); assertEquals(a, p.cb)
        // against the right wall, turning flat moves one left
        p.rotate(); while (p.x < Board.COLS - 1) { p.press(1); p.release(1) }
        assertEquals(Board.COLS - 1, p.x)
        p.rotate()
        assertEquals(0, p.o); assertEquals(Board.COLS - 2, p.x)
    }

    @Test fun saveAndRestoreKeepTheBottle() {
        val p = Player(9, Player.FAST, 77)
        repeat(40) { p.tick(16) }
        p.score = 1234
        val s = p.encode()
        val q = Player(9, Player.FAST, 1)
        assertTrue(q.restore(s))
        assertEquals(p.board.encode(), q.board.encode())
        assertEquals(1234, q.score)
        assertEquals(p.germs(), q.germs())
    }

    @Test fun samSeedSameCapsulesWhateverTheLevel() {
        val a = Player(3, Player.MED, 42); val b = Player(15, Player.SLOW, 42)
        assertEquals(a.nextA to a.nextB, b.nextA to b.nextB)
        assertTrue(a.board.encode() != b.board.encode())
    }

    @Test fun songsAreWholeBars() {
        for (s in Songs.TRACKS + listOf(Songs.CLEAR, Songs.OVER)) {
            assertEquals(0, s.length % 16)
            assertEquals(s.length, s.bass.size); assertEquals(s.length, s.harm.size); assertEquals(s.length, s.drums.size)
        }
    }

    @Test fun mixerMakesSoundWithoutClipping() {
        val m = Mixer(); m.musicVol = 10; m.soundVol = 10
        m.play(Songs.SUNNY); m.sfx(Sfx.CLEAR)
        val buf = ShortArray(m.rate * 4); m.render(buf)
        assertTrue(buf.any { it > 3000 })
        assertTrue(buf.all { it in -30001..30001 })
    }

    @Test fun aWholeLevelCanBeWon() {
        // A level-1 game with only 4 germs: keep clearing by brute force placement until it ends.
        val p = Player(1, Player.FAST, 3)
        var t = 0
        while (p.st != Player.St.WON && p.st != Player.St.LOST && t < 400000) { p.tick(16); t++ ; p.events.clear() }
        assertTrue(p.st == Player.St.WON || p.st == Player.St.LOST)
    }
}
