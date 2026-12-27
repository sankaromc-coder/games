package com.umasankar.monsoon.core

import kotlin.math.floor

/** The layered dawn sky, hills and jungle behind the level, scrolled at different speeds for depth. */
object Scenery {
    private val WATERFALL = intArrayOf(Pix.rgb(255, 255, 255), Pix.rgb(200, 232, 248), Pix.rgb(144, 184, 232))
    private val SHAFT = Pix.rgb(255, 236, 200)

    fun back(p: Pix, cam: Float, t: Int, pw: Int) {
        val a = p.atlas
        p.drawOpaque(a["bg_sky"], 0, 0, 0, minOf(pw, a["bg_sky"].w))
        if (pw > a["bg_sky"].w) p.drawOpaque(a["bg_sky"], a["bg_sky"].w, 0, 0, pw - a["bg_sky"].w)
        p.draw("sun", pw / 2 - 18 - (cam * 0.01f).toInt(), 98)
        // clouds drift on their own, slower than the hills
        val span = pw + 120
        fun cloud(name: String, x0: Int, y: Int, speed: Float) {
            val x = Math.floorMod((x0 - (cam * 0.04f + t * speed).toInt()), span) - 60
            p.draw(name, x, y)
        }
        cloud("cloud_b", 104, 52, 0.020f)
        cloud("cloud_a", 160, 70, 0.012f)
        cloud("cloud_b", 12 + pw / 2, 86, 0.016f)
        p.strip(a["bg_far"], 80, (cam * 0.08f).toInt(), pw)
        val nearOff = (cam * 0.16f).toInt()
        p.strip(a["bg_near"], 104, nearOff, pw)
        waterfall(p, nearOff, t, pw)
        p.strip(a["bg_mist"], 140, (cam * 0.28f).toInt(), pw)
        p.strip(a["bg_jungle"], 152, (cam * 0.42f).toInt(), pw)
    }

    private fun waterfall(p: Pix, off: Int, t: Int, pw: Int) {
        val m = p.atlas.meta["waterfall"] ?: return
        val wx = m[0]
        val top = m[1]
        var x = wx - Math.floorMod(off, 512)
        while (x < pw) {
            if (x > -8) {
                for (y in top until 156) for (i in 0 until 4) {
                    val k = (y - t / 3 + i * 2) and 7
                    p.dot(x + i, y, WATERFALL[if (k < 2) 0 else if (k < 5) 1 else 2])
                }
                val sp = (t / 6) and 1
                for ((dx, dy) in arrayOf(-2 to 0, -1 to -1, 0 to 0, 2 to -1, 3 to 0, 4 to -1, 5 to 0, 1 to 1, 3 to 1, -1 to 1, 5 to 1)) {
                    if (((dx + dy + sp) and 1) == 0) p.dot(x + dx, 155 + dy, WATERFALL[0])
                }
            }
            x += 512
        }
    }

    /** Sunlight falling through the gaps in the canopy (the canopy scrolls with the level). */
    fun shafts(p: Pix, cam: Float, pw: Int) {
        val c = cam.toInt()
        var g = -Math.floorMod(c, 512) + 92
        while (g < pw + 120) {
            for (y in 20 until 176) {
                val shift = ((y - 20) * 0.45f).toInt()
                for ((a, b) in BANDS) {
                    for (x in g + a + shift until g + b + shift) {
                        if (x < 0 || x >= pw) continue
                        if (Pix.BAYER[(y and 3) * 4 + (x and 3)] < 8) p.shadeDot(x, y, SHAFT, 4)
                    }
                }
            }
            g += 512
        }
    }

    private val BANDS = arrayOf(12 to 22, 32 to 38, 48 to 64)

    fun canopy(p: Pix, cam: Float, pw: Int) = p.strip(p.atlas["bg_canopy"], -6, floor(cam).toInt(), pw)
}
