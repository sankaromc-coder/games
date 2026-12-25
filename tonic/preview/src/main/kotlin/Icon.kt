import com.umasankar.tonic.core.*
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** The launcher icon's foreground: 36 x 36 art pixels on a 108dp canvas; the ink half with an S edge and the red germ on it. */
fun icon(resDir: String) {
    val f = Frame(36, 36)
    // transparent start
    for (i in f.px.indices) f.px[i] = 0
    for (x in 0 until 36) {
        val yb = 18 + (Math.sin(x / 35.0 * Math.PI * 2 + Math.PI) * 3).toInt()
        f.fill(x, yb, 1, 36 - yb, Art.INK)
    }
    // germ, doubled, centred on the edge
    f.sprite(Art.GERM[0][0], 9, 9, Art.pal(0), scale = 2)
    val sizes = mapOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)
    for ((d, px) in sizes) {
        val img = BufferedImage(px, px, BufferedImage.TYPE_INT_ARGB)
        for (y in 0 until px) for (x in 0 until px) img.setRGB(x, y, f.px[(y * 36 / px) * 36 + x * 36 / px])
        val out = File("$resDir/mipmap-$d/ic_launcher_fg.png"); out.parentFile.mkdirs()
        ImageIO.write(img, "png", out)
    }
    // a flat preview with the paper background, for checking
    val prev = BufferedImage(216, 216, BufferedImage.TYPE_INT_RGB)
    for (y in 0 until 216) for (x in 0 until 216) { val c = f.px[(y / 6) * 36 + x / 6]; prev.setRGB(x, y, if (c ushr 24 == 0) Art.PAPER else c) }
    ImageIO.write(prev, "png", File("/tmp/tonic/icon-preview.png"))
}
