package com.umasankar.twain.core.games

import com.umasankar.twain.core.*

/** The ten games, in menu order, each with a small emblem drawn in one colour plus the seal red. */
object Games {
    val GLIDE = Kind(0, "Glide", "Air hockey", "Drag your striker anywhere on your side. Knock the red puck into the far goal.", { Glide() }) { g, x, y, s, c ->
        g.color = c; g.stroke = s * 0.09f; g.ring(x - s * 0.25f, y + s * 0.2f, s * 0.42f); g.circle(x - s * 0.25f, y + s * 0.2f, s * 0.17f)
        g.color = Look.iconAccent; g.circle(x + s * 0.42f, y - s * 0.38f, s * 0.22f)
    }
    val RALLY = Kind(1, "Rally", "Paddle duel", "Slide a finger left and right to move your paddle. Don't let the ball past you.", { Rally() }) { g, x, y, s, c ->
        g.color = c; g.round(x - s * 0.6f, y + s * 0.35f, x + s * 0.6f, y + s * 0.55f, s * 0.1f)
        g.round(x - s * 0.6f, y - s * 0.75f, x + s * 0.1f, y - s * 0.55f, s * 0.1f)
        g.color = Look.iconAccent; g.circle(x + s * 0.18f, y - s * 0.05f, s * 0.15f)
    }
    val QUICK = Kind(2, "Draw", "Quick draw", "Wait for the red seal in the middle, then tap first. Tap too soon and the point goes across.", { Quick() }) { g, x, y, s, c ->
        g.save(); g.translate(x, y); g.rotate(-8f)
        g.color = Look.iconAccent; g.round(-s * 0.55f, -s * 0.55f, s * 0.55f, s * 0.55f, s * 0.1f)
        g.color = if (Look.iconAccent == Look.SEAL) Look.ON_SEAL else Look.PAPER; g.stroke = s * 0.09f
        g.arc(0f, s * 0.1f, s * 0.2f, 180f, 180f); g.line(-s * 0.33f, s * 0.1f, s * 0.33f, s * 0.1f); g.line(-s * 0.19f, s * 0.26f, s * 0.19f, s * 0.26f)
        g.restore()
    }
    val TUG = Kind(3, "Tug", "Rope pull", "Tap anywhere on your side, as fast as you can, to pull the knot over your line.", { Tug() }) { g, x, y, s, c ->
        g.color = c; g.stroke = s * 0.16f; g.line(x, y - s * 0.75f, x, y + s * 0.75f)
        g.stroke = s * 0.05f; Draw2.dashed(g, x - s * 0.55f, y + s * 0.5f, x + s * 0.55f, y + s * 0.5f, s * 0.12f, s * 0.1f)
        g.color = Look.iconAccent; g.circle(x, y + s * 0.12f, s * 0.2f)
    }
    val SUMO = Kind(4, "Sumo", "Ring push", "Put a finger down and drag to steer your stone. Push the other stone out of the ring.", { Sumo() }) { g, x, y, s, c ->
        g.color = c; g.stroke = s * 0.07f; g.ring(x, y, s * 0.72f)
        g.circle(x - s * 0.18f, y + s * 0.14f, s * 0.24f)
        g.stroke = s * 0.05f; g.ring(x + s * 0.24f, y - s * 0.2f, s * 0.21f)
        g.color = Look.iconAccent; g.circle(x + s * 0.03f, y - s * 0.03f, s * 0.06f)
    }
    val TANKS = Kind(5, "Tanks", "Tank duel", "Your tank turns by itself. Hold your side to drive straight, and let go to fire.", { Tanks() }) { g, x, y, s, c ->
        g.save(); g.translate(x, y); g.rotate(-30f)
        g.color = c; g.round(-s * 0.45f, -s * 0.36f, s * 0.45f, s * 0.36f, s * 0.1f); g.round(0f, -s * 0.07f, s * 0.75f, s * 0.07f, s * 0.05f)
        g.color = Look.iconAccent; g.circle(s * 1.0f, 0f, s * 0.08f)
        g.restore()
    }
    val TRAILS = Kind(6, "Trails", "Light trails", "Your line never stops. Hold the left or right of your side to turn. Don't touch any line.", { Trails() }) { g, x, y, s, c ->
        g.color = c; g.stroke = s * 0.09f
        g.line(x - s * 0.6f, y + s * 0.6f, x - s * 0.6f, y - s * 0.1f); g.line(x - s * 0.6f, y - s * 0.1f, x + s * 0.1f, y - s * 0.1f)
        g.color = Look.iconAccent
        g.line(x + s * 0.6f, y - s * 0.6f, x + s * 0.6f, y + s * 0.25f); g.line(x + s * 0.6f, y + s * 0.25f, x - s * 0.05f, y + s * 0.25f)
    }
    val FLICK = Kind(7, "Flick", "Disc football", "Hold one of your stones, pull back like a slingshot and let go. Score in the far goal.", { Flick() }) { g, x, y, s, c ->
        g.color = c
        g.circle(x - s * 0.45f, y + s * 0.4f, s * 0.2f); g.circle(x + s * 0.05f, y + s * 0.55f, s * 0.2f); g.circle(x + s * 0.5f, y + s * 0.3f, s * 0.2f)
        g.color = Look.iconAccent; g.circle(x, y - s * 0.4f, s * 0.15f)
    }
    val LAPS = Kind(8, "Laps", "Slot racing", "Hold your side to speed up, and ease off before the bends. Three laps wins.", { Laps() }) { g, x, y, s, c ->
        g.color = c; g.stroke = s * 0.13f
        g.arc(x, y - s * 0.3f, s * 0.38f, 180f, 180f); g.arc(x, y + s * 0.3f, s * 0.38f, 0f, 180f)
        g.line(x - s * 0.38f, y - s * 0.3f, x - s * 0.38f, y + s * 0.3f); g.line(x + s * 0.38f, y - s * 0.3f, x + s * 0.38f, y + s * 0.3f)
        g.color = Look.iconAccent; g.round(x + s * 0.3f, y - s * 0.12f, x + s * 0.46f, y + s * 0.14f, s * 0.05f)
    }
    val SHARP = Kind(9, "Sharp", "Brain race", "A quick question faces you both. Tap Yes or No on your side; right and first takes the point.", { Sharp() }) { g, x, y, s, c ->
        g.color = c; g.text("7+8", x - s * 0.08f, y - s * 0.12f, s * 0.62f, Face.DISPLAY)
        g.color = Look.iconAccent; g.stroke = s * 0.09f
        g.line(x - s * 0.3f, y + s * 0.42f, x - s * 0.1f, y + s * 0.6f); g.line(x - s * 0.1f, y + s * 0.6f, x + s * 0.3f, y + s * 0.2f)
    }

    val all = listOf(GLIDE, RALLY, QUICK, TUG, SUMO, TANKS, TRAILS, FLICK, LAPS, SHARP)
    fun byId(id: Int) = all.firstOrNull { it.id == id }

}
