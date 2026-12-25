import com.umasankar.tonic.core.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun save(f: Frame, scale: Int, path: String) {
    val img = BufferedImage(f.w * scale, f.h * scale, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until f.h * scale) for (x in 0 until f.w * scale) img.setRGB(x, y, f.px[(y / scale) * f.w + x / scale])
    File(path).parentFile?.mkdirs()
    ImageIO.write(img, "png", File(path))
}

fun main(args: Array<String>) {
    val out = args.getOrElse(0) { "out" }
    val f = Frame(120, 60)
    f.clear(Art.INK2)
    for (c in 0..2) {
        val p = Art.pal(c)
        val y = 4 + c * 18
        f.sprite(Art.HALF_L, 4, y, p); f.sprite(Art.HALF_R, 13, y, p)
        f.sprite(Art.HALF_T, 26, y - 4, p); f.sprite(Art.HALF_B, 26, y + 5, p)
        f.sprite(Art.SINGLE, 38, y, p)
        f.sprite(Art.GERM[c][0], 52, y, p); f.sprite(Art.GERM[c][1], 64, y, p); f.sprite(Art.GERM_DONE[c], 76, y, p)
        f.sprite(Art.GERM[c][0], 88, y - 4, p, scale = 2)
    }
    f.text("TONIC 0123", 4, 52, Art.PAPER)
    save(f, 8, "$out/sprites.png")
    if (args.getOrNull(1) == "audio") audio(out)
    if (args.getOrNull(1) == "icon") { icon(args[2]); return }
    shots(out, 216, 504, 2, "a")
    shots(out, 216, 480, 2, "c")
    shots(out, 240, 533, 2, "b")
}

fun wav(path: String, data: ShortArray, rate: Int) {
    val f = File(path); f.parentFile?.mkdirs()
    val out = java.io.DataOutputStream(java.io.BufferedOutputStream(f.outputStream()))
    fun le32(v: Int) { out.write(v and 255); out.write((v shr 8) and 255); out.write((v shr 16) and 255); out.write((v shr 24) and 255) }
    fun le16(v: Int) { out.write(v and 255); out.write((v shr 8) and 255) }
    out.writeBytes("RIFF"); le32(36 + data.size * 2); out.writeBytes("WAVEfmt "); le32(16); le16(1); le16(1); le32(rate); le32(rate * 2); le16(2); le16(16)
    out.writeBytes("data"); le32(data.size * 2); for (s in data) le16(s.toInt())
    out.close()
}

fun renderSong(s: Song, seconds: Double, path: String, loop: Boolean = true) {
    val m = Mixer(); m.musicVol = 8; m.play(s, loop)
    val buf = ShortArray((m.rate * seconds).toInt()); m.render(buf)
    var peak = 0; var sum = 0.0; for (v in buf) { peak = maxOf(peak, Math.abs(v.toInt())); sum += v * v.toDouble() }
    println("${s.name}: peak $peak rms ${Math.sqrt(sum / buf.size).toInt()}")
    wav(path, buf, m.rate)
}

fun audio(out: String) {
    renderSong(Songs.SUNNY, 60.0, "$out/sunny.wav")
    renderSong(Songs.BREEZE, 70.0, "$out/breeze.wav")
    renderSong(Songs.CLEAR, 3.0, "$out/clear.wav", false)
    renderSong(Songs.OVER, 4.0, "$out/over.wav", false)
    val m = Mixer(); m.soundVol = 8
    val all = ArrayList<Short>()
    for (e in Sfx.values()) { m.sfx(e); val b = ShortArray(m.rate * 6 / 10); m.render(b); all.addAll(b.toList()) }
    wav("$out/sfx.wav", all.toShortArray(), m.rate)
}
