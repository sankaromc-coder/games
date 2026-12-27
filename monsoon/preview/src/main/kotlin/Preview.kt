import com.umasankar.monsoon.core.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

/** Screenshots of Monsoon at the Fold's sizes, and a simple autopilot run through level 1. */
fun assetsDir() = File(System.getProperty("monsoon.assets") ?: "../src/main/assets")

fun loadAtlas(): Atlas {
    val im = ImageIO.read(File(assetsDir(), "atlas.png"))
    val px = IntArray(im.width * im.height)
    im.getRGB(0, 0, im.width, im.height, px, 0, im.width)
    for (i in px.indices) if (px[i] ushr 24 != 255) px[i] = 0
    return Atlas.parse(Img(im.width, im.height, px), File(assetsDir(), "atlas.txt").readText())
}

class FakePlatform : Platform {
    val store = HashMap<String, String>()
    override fun load(key: String) = store[key]
    override fun save(key: String, value: String?) { if (value == null) store.remove(key) else store[key] = value }
    override fun buzz(ms: Int) {}
    override fun quit() {}
}

fun newGame(pf: Platform = FakePlatform()) = Game(pf, Mixer(), loadAtlas()) { n -> File(assetsDir(), "levels/$n.txt").takeIf { it.exists() }?.readText() }

fun save(p: Pix, file: File, scale: Int = 3) {
    val im = BufferedImage(p.w * scale, p.h * scale, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until p.h * scale) for (x in 0 until p.w * scale) im.setRGB(x, y, p.px[(y / scale) * p.w + x / scale])
    file.parentFile.mkdirs()
    ImageIO.write(im, "png", file)
}

/** Holds right, jumps at gaps, walls, stones and thorns, throws at enemies ahead, lets go of swings going forward. */
class Autopilot {
    private var holdJump = 0
    private var throwCool = 0
    private var mode = 0

    /** Follows the flight a release would give now and checks it ends on a lily pad or the bank. */
    private fun landsSafe(w: World, s: Swing): Boolean {
        var x = s.tipX
        var y = s.tipY + 36
        var vx = (s.omega * s.len * kotlin.math.cos(s.theta) + 0.7f).coerceIn(-3f, 3f)
        var vy = -s.omega * s.len * kotlin.math.sin(s.theta) - 2.6f
        var hold = 10
        for (i in 0 until 200) {
            vy += if (vy < 0 && hold-- > 0) 0.17f else 0.32f
            vy = minOf(vy, 5f)
            if (vx > 1.7f) vx -= 0.012f
            x += vx; y += vy
            if (vy > 0) {
                for (t in w.things) if (t is Lily && x > t.left - 1 && x < t.right + 1 && y >= t.y && y - vy <= t.y + 1) return true
                val c = Math.floorDiv(x.toInt(), 16)
                if (w.level.solid(c, 11) && y >= 176) return true
                if (y > 190) return false
            }
        }
        return false
    }

    fun drive(g: Game) {
        val w = g.currentWorld ?: return
        val h = w.hero
        val lv = w.level
        val inp = g.input
        inp.key(Btn.RIGHT, true)
        inp.key(Btn.LEFT, false)
        var jump = false
        if (h.state == Hero.S.SWING) {
            val s = h.swing!!
            inp.key(Btn.RIGHT, s.omega >= 0)
            if (s.omega > 0 && landsSafe(w, s)) jump = true
        } else if (h.ground) {
            val ahead = h.x + 14
            val c = Math.floorDiv(ahead.toInt(), 16)
            val c2 = Math.floorDiv((h.x + 9).toInt(), 16)
            val feetRow = Math.floorDiv((h.y + 1).toInt(), 16)
            val gap = (feetRow..feetRow + 1).none { lv.solid(c2, it) || lv.bridge(c2, it) }
            val lilyAhead = w.things.any { it is Lily && it.x - h.x in 0f..60f }
            val bodyRow = Math.floorDiv((h.y - 1).toInt(), 16); val wall = lv.solid(c, bodyRow) || lv.solid(c, bodyRow - 1)
            val obstacle = w.things.any { (it is Rock || it is Thorns) && it.x - h.x in 6f..30f }
            val foeLow = w.things.any { it is Foe && it !is Thorns && it.active && it.x - h.x in 0f..40f && abs(it.y - h.y) < 20 }
            if (gap || wall || obstacle || foeLow) jump = true
            if (gap && lilyAhead) jump = true
        }
        if (jump && holdJump == 0) { holdJump = 18; inp.key(Btn.JUMP, true) }
        else if (holdJump > 0) { holdJump--; if (holdJump == 0) inp.key(Btn.JUMP, false) else inp.key(Btn.JUMP, true) }
        if (throwCool > 0) throwCool--
        val foe = w.things.any { it is Foe && it !is Thorns && it.active && it.hittable && it.x - h.x in 10f..130f && abs((it.y - it.bh / 2) - (h.y - 13)) < 26 }
        val near = w.things.any { it is Foe && it !is Thorns && it.active && it.hittable && it.x - h.x in 0f..110f && abs((it.y - it.bh / 2) - (h.y - 13)) < 22 }
        val above = w.things.any { it is Moth && it.active && it.hitT == 0 && it.x - h.x in -40f..90f && it.y < h.y - 44 }
        if (above && h.ground && h.state == Hero.S.NORMAL) { inp.key(Btn.RIGHT, false); holdJump = 0; inp.key(Btn.JUMP, false) }
        if (near && h.ground && h.state == Hero.S.NORMAL) { inp.key(Btn.RIGHT, false); if (holdJump > 0) { holdJump = 0; inp.key(Btn.JUMP, false) } }
        if (foe && throwCool == 0) { inp.key(Btn.THROW, true); throwCool = 12 } else inp.key(Btn.THROW, false)
        mode++
    }
}

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "out")
    val sizes = listOf("open_landscape" to (2184 to 1968), "open_portrait" to (1968 to 2184), "cover_landscape" to (2520 to 1080), "cover_portrait" to (1080 to 2520))
    val g = newGame()
    for ((name, sz) in sizes) {
        g.resize(sz.first, sz.second, cutTop = 0)
        repeat(30) { g.tick() }
        g.draw()
        save(g.pix, File(out, "title_$name.png"), if (sz.first > sz.second) 2 else 2)
    }
    // play with the autopilot on the open screen and on the cover screen
    for ((name, sz) in listOf(sizes[0], sizes[2])) {
        val pf = FakePlatform()
        val game = newGame(pf)
        game.resize(sz.first, sz.second)
        game.input.key(Btn.JUMP, true); game.tick(); game.input.key(Btn.JUMP, false); game.tick()
        val pilot = Autopilot()
        val marks = listOf(30, 400, 900, 1400, 1700, 2000, 2400, 2800, 3300, 3700)
        var tick = 0
        var lastX = 0f
        val log = StringBuilder()
        while (tick < 9000) {
            pilot.drive(game)
            val pre = game.currentWorld?.let { w -> "hero=${w.hero.x.toInt()},${w.hero.y.toInt()} ${w.hero.state} g=${w.hero.ground} seeds=${w.seeds.size} foes=" + w.things.filter { it is Foe && it.active }.joinToString { "${it.javaClass.simpleName}@${it.x.toInt()},${it.y.toInt()}" } + " rocks=" + w.things.filter { it is Rock }.joinToString { "${it.x.toInt()}:${(it as Rock).cool}" } } ?: ""
            game.tick()
            game.currentWorld?.let { w -> if (name.startsWith("open") && w.hero.x > 2420 && w.hero.x < 2530 && w.session.lives == 3 && w.hero.state != Hero.S.DEAD) log.append("   t=$tick h=${w.hero.x.toInt()},${w.hero.y.toInt()} ${w.hero.state} cool=${w.hero.cool} seeds=" + w.seeds.joinToString { "${it.x.toInt()},${it.y.toInt()}" } + " vy=${"%.2f".format(w.hero.vy)} vx=${"%.2f".format(w.hero.vx)} plat=${w.hero.platform != null} sw=" + w.swings.joinToString { "%.2f/%.3f".format(it.theta, it.omega) } + "\n") }
            game.currentWorld?.let { w -> if (w.deathT == 1 && w.hero.state == Hero.S.DEAD && name.startsWith("open")) log.append("   before: $pre\n") }
            tick++
            val w = game.currentWorld
            if (w != null && (tick in marks || (w.hero.x - lastX > 600))) {
                lastX = w.hero.x
                game.draw()
                save(game.pix, File(out, "play_${name}_${tick.toString().padStart(5, '0')}.png"), 2)
            }
            if (w != null && w.hero.state == Hero.S.DEAD && w.deathT == 1 || w != null && w.hero.state == Hero.S.DROWN && w.deathT == 1) log.append("  died at x=${w.hero.x.toInt()} col=${w.hero.x.toInt() / 16} cause=${w.cause}\n")
            if (w != null && tick % 300 == 0) log.append("t=$tick x=${w.hero.x.toInt()} state=${w.hero.state} lives=${w.session.lives} energy=${w.energy} score=${w.session.score} game=${game.state}\n")
            if (game.state == Game.State.CLEAR || game.state == Game.State.OVER) {
                repeat(80) { game.tick() }
                game.draw(); save(game.pix, File(out, "end_$name.png"), 2)
                log.append("END at t=$tick: ${game.state} score=${w?.session?.score}\n")
                break
            }
        }
        File(out, "log_$name.txt").writeText(log.toString())
        print(log)
    }
}
