import com.umasankar.duo.Duo
import com.umasankar.duo.Peer
import com.umasankar.twain.core.*
import com.umasankar.twain.core.games.Games
import java.awt.image.BufferedImage
import java.io.File
import java.util.concurrent.ConcurrentLinkedQueue
import javax.imageio.ImageIO

/** Two in-memory "phones" for tests and previews: what one sends, the other polls. */
class LoopDuo(val myName: String) : Duo {
    var other: LoopDuo? = null
    override var state = Duo.State.IDLE
    override val found = ArrayList<Peer>()
    override var otherName = ""
    override var problem = ""
    private val inbox = ConcurrentLinkedQueue<String>()
    override fun host() { state = Duo.State.HOSTING }
    override fun browse() { state = Duo.State.BROWSING; found.clear(); other?.let { if (it.state == Duo.State.HOSTING) found.add(Peer(it.myName, "10.0.0.2", 4000)) } }
    override fun join(p: Peer) { val o = other ?: return; state = Duo.State.CONNECTED; o.state = Duo.State.CONNECTED; otherName = o.myName; o.otherName = myName }
    override fun send(line: String) { if (state == Duo.State.CONNECTED) other?.inbox?.add(line) }
    override fun poll(): String? = inbox.poll()
    override fun stop() { if (state == Duo.State.CONNECTED) other?.let { it.state = Duo.State.LOST; it.problem = "CONNECTION LOST" }; state = Duo.State.IDLE; inbox.clear() }
    companion object { fun pair(a: String, b: String): Pair<LoopDuo, LoopDuo> { val x = LoopDuo(a); val y = LoopDuo(b); x.other = y; y.other = x; return Pair(x, y) } }
}

class FakePlatform(override val duo: Duo, override val phoneName: String) : Platform {
    override fun buzz(ms: Int) {}
    override fun keepAwake(on: Boolean) {}
    private val prefs = HashMap<String, String>()
    override fun load(key: String) = prefs[key]
    override fun save(key: String, value: String?) { if (value == null) prefs.remove(key) else prefs[key] = value }
    override fun quit() {}
}

const val SW = 1080
const val SH = 2400

fun shot(out: File, name: String, draw: (Gfx) -> Unit) {
    val img = BufferedImage(SW, SH, BufferedImage.TYPE_INT_ARGB)
    val g = AwtGfx(img)
    draw(g)
    ImageIO.write(img, "png", File(out, "$name.png"))
    println("wrote $name.png")
}

/** Draws a game the way the phone does: the 1000 x 2000 table fitted to the screen, turned round for player 1. */
fun drawGame(g: Gfx, game: Game, turned: Boolean = false) {
    val s = minOf(SW / Game.W, SH / Game.H)
    g.save(); g.translate((SW - Game.W * s) / 2, (SH - Game.H * s) / 2); g.scale(s)
    if (turned) { g.translate(Game.W / 2, Game.H / 2); g.rotate(180f); g.translate(-Game.W / 2, -Game.H / 2) }
    Look.useCourt(game.kind.id)
    game.draw(g)
    Look.court = null
    g.restore()
}

/** Plays a game with the bots for [seconds] of game time. */
fun run(game: Game, seconds: Float, bots: Bots, pads: Array<Pad> = arrayOf(Pad(), Pad()), stop: (Game) -> Boolean = { false }) {
    var t = 0f
    while (t < seconds) {
        bots.drive(pads, Game.STEP)
        game.step(Game.STEP, pads)
        pads[0].endStep(); pads[1].endStep()
        game.events.clear()
        t += Game.STEP
        if (stop(game)) break
    }
}

fun main(args: Array<String>) {
    val out = File(args.getOrElse(0) { "out" }).apply { mkdirs() }
    val what = args.getOrElse(1) { "all" }

    // a theme can be chosen for the whole run: the last argument "theme=pop" / "theme=riso" / "theme=ink"
    args.firstOrNull { it.startsWith("theme=") }?.let { t ->
        Look.theme = when (t.substringAfter("=")) { "ink" -> Themes.CLASSIC; "riso" -> Themes.RISO; else -> Themes.POP }
    }

    if (what == "looks") {
        for ((tag, th) in listOf("court" to Themes.COURT)) {
            Look.theme = th
            val (a, _) = LoopDuo.pair("Pixel", "Galaxy")
            val tw = Twain(FakePlatform(a, "Pixel"), Mixer()); tw.resize(SW, SH)
            shot(out, "look_${tag}_0_menu") { tw.draw(it) }
            val moments = mapOf(0 to 6f, 1 to 5f, 2 to 9f, 3 to 3.2f, 4 to 2.2f, 5 to 4.5f, 6 to 5.5f, 7 to 4f, 8 to 7f, 9 to 2.6f)
            for ((i, id) in (0..9).withIndex()) {
                val k = Games.all[id]
                val game = k.make(); game.start()
                val bots = Bots(game, 5 + k.id); val pads = arrayOf(Pad(), Pad())
                run(game, 6f, bots, pads) { it.phase == Game.Phase.PLAY && it.phaseT > 0.05f }
                run(game, moments[id] ?: 4f, bots, pads) { id == 2 && it is com.umasankar.twain.core.games.Quick && it.signaled && it.rt - it.fireAt > 0.2f }
                shot(out, "look_${tag}_%02d_".format(i + 1) + "${k.name.lowercase()}") { drawGame(it, game) }
            }
        }
        return
    }

    if (what == "all" || what == "menu") {
        val (a, _) = LoopDuo.pair("Pixel", "Galaxy")
        val tw = Twain(FakePlatform(a, "Pixel"), Mixer())
        tw.resize(SW, SH)
        shot(out, "00_menu") { tw.draw(it) }
        tw.down(1, 700f, 560f * SW / 1000f); tw.up(1, 700f, 560f * SW / 1000f)
        shot(out, "00_two_phones") { tw.draw(it) }
    }

    if (what == "all" || what == "games") {
        // a moment of play for each game, chosen to show what it is about
        val moments = mapOf(0 to 6f, 1 to 5f, 2 to 9f, 3 to 3.2f, 4 to 2.2f, 5 to 4.5f, 6 to 5.5f, 7 to 4f, 8 to 7f, 9 to 2.6f)
        for (k in Games.all) {
            val game = k.make(); game.start()
            val bots = Bots(game, 5 + k.id)
            val pads = arrayOf(Pad(), Pad())
            shotReady(out, k, game)
            run(game, 6f, bots, pads) { it.phase == Game.Phase.PLAY && it.phaseT > 0.05f }
            run(game, moments[k.id] ?: 3f, bots, pads) { k.id == 2 && it is com.umasankar.twain.core.games.Quick && it.signaled && it.rt - it.fireAt > 0.2f }
            shot(out, "%02d_%s_play".format(k.id + 1, k.name.lowercase())) { drawGame(it, game) }
        }
    }

    if (what == "all" || what == "over") {
        val game = Games.TUG.make(); game.start()
        run(game, 240f, Bots(game, 9)) { it.phase == Game.Phase.OVER && it.phaseT > 1f }
        shot(out, "20_game_over") { drawGame(it, game) }
        val g2 = Games.GLIDE.make(); g2.start()
        run(g2, 8f, Bots(g2, 4), arrayOf(Pad(), Pad())) { it.phase == Game.Phase.PLAY && it.phaseT > 2f }
        g2.paused = true
        shot(out, "21_paused") { drawGame(it, g2) }
        shot(out, "22_second_phone_view") { drawGame(it, g2.also { it.paused = false }, turned = true) }
    }

    if (what == "icon") { writeIcons(File(args[2])); val big = drawIcon(432); ImageIO.write(big, "png", File(out, "icon.png")); return }

    if (what == "all" || what == "sound") {
        val m = Mixer()
        for (s in Sfx.entries) wav(File(out, "sfx_${s.name.lowercase()}.wav"), m.sample(s))
    }
}

fun shotReady(out: File, k: Kind, game: Game) {
    if (k.id == 0 || k.id == 6) shot(out, "%02d_%s_ready".format(k.id + 1, k.name.lowercase())) { drawGame(it, game) }
}

fun wav(f: File, s: FloatArray) {
    val rate = Synth.RATE
    val data = ByteArray(s.size * 2)
    for (i in s.indices) { val v = (s[i].coerceIn(-1f, 1f) * 30000).toInt(); data[i * 2] = v.toByte(); data[i * 2 + 1] = (v shr 8).toByte() }
    val h = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
    h.put("RIFF".toByteArray()); h.putInt(36 + data.size); h.put("WAVE".toByteArray()); h.put("fmt ".toByteArray())
    h.putInt(16); h.putShort(1); h.putShort(1); h.putInt(rate); h.putInt(rate * 2); h.putShort(2); h.putShort(16)
    h.put("data".toByteArray()); h.putInt(data.size)
    f.writeBytes(h.array() + data)
}
