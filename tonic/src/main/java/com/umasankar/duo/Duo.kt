package com.umasankar.duo

/**
 * Duo: two phones on the same Wi-Fi (or one phone's hotspot) finding each other and passing short text lines.
 * Kept apart from any one game so other two-player games can use it as is. One phone hosts and advertises itself;
 * the other browses, sees the host by name and joins. Messages are single lines of text; the game decides what
 * they mean. Nothing leaves the local network.
 */
interface Duo {
    enum class State { IDLE, HOSTING, BROWSING, CONNECTING, CONNECTED, LOST, FAILED }

    val state: State
    /** Games of the same kind found on this network while browsing. */
    val found: List<Peer>
    /** The other phone's name once connected. */
    val otherName: String
    /** A short reason when state is FAILED or LOST. */
    val problem: String

    fun host()
    fun browse()
    fun join(p: Peer)
    fun send(line: String)
    /** The next line from the other phone, or null. */
    fun poll(): String?
    fun stop()
}

data class Peer(val name: String, val address: String, val port: Int)

/** The handshake every Duo game sends first: protocol version, game name and the phone's display name. */
object DuoHello {
    const val VERSION = 1
    fun line(game: String, name: String) = "DUO $VERSION $game ${clean(name)}"
    /** Returns the other phone's name if the hello is for the same game, else null. */
    fun read(line: String, game: String): String? {
        val p = line.split(" ", limit = 4)
        if (p.size < 4 || p[0] != "DUO" || p[2] != game) return null
        return p[3]
    }
    fun clean(s: String) = s.replace(Regex("[^A-Za-z0-9 ]"), "").trim().take(16).ifEmpty { "PHONE" }
}
