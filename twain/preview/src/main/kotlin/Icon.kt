import com.umasankar.twain.core.Look
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI
import kotlin.math.sin

/**
 * The launcher icon's foreground: ink above a soft S, paper below (the paper is the icon's background), a white
 * stone resting on the ink and a black stone on the paper, touching across the seam.
 */
fun drawIcon(size: Int): BufferedImage {
    val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
    val g = AwtGfx(img)
    val u = size / 108f
    g.scale(u)
    val n = 60
    val xs = FloatArray(n + 3); val ys = FloatArray(n + 3)
    xs[0] = -2f; ys[0] = -2f; xs[1] = 110f; ys[1] = -2f
    for (k in 0..n) { val x = 110f - 112f * k / n; xs[k + 2] = x; ys[k + 2] = 54f - 7f * sin(2 * PI * (x - 21f) / 66f).toFloat() }
    g.color = Look.INK; g.poly(xs, ys, n + 3, fill = true)
    Look.stone(g, 46f, 44f, 10.5f, 1)
    Look.stone(g, 62f, 64f, 10.5f, 0)
    return img
}

fun writeIcons(res: File) {
    for ((dir, px) in listOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)) {
        val d = File(res, "mipmap-$dir").apply { mkdirs() }
        ImageIO.write(drawIcon(px), "png", File(d, "ic_launcher_fg.png"))
    }
}
