package com.umasankar.duoandroid

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.umasankar.duo.Duo
import com.umasankar.duo.DuoHello
import com.umasankar.duo.Peer
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * Duo on Android: two phones on one Wi-Fi network (or a phone's hotspot). The host opens a socket and makes itself
 * known two ways, Android's network service discovery and a small broadcast every second, because some routers
 * block one or the other. The joining phone listens for both and connects over TCP. Lines of text go both ways;
 * a heartbeat notices when the other phone has gone. Reusable: pass a different [game] name for another game.
 */
class WifiDuo(context: Context, private val game: String, myName: String) : Duo {
    private val app = context.applicationContext
    private val nsd = app.getSystemService(NsdManager::class.java)
    private val wifi = app.getSystemService(WifiManager::class.java)
    private val name = DuoHello.clean(myName)

    @Volatile override var state = Duo.State.IDLE; private set
    override val found = CopyOnWriteArrayList<Peer>()
    @Volatile override var otherName = ""; private set
    @Volatile override var problem = ""; private set

    private val inbox = ConcurrentLinkedQueue<String>()
    private val io = Executors.newCachedThreadPool()
    private val writer = Executors.newSingleThreadExecutor()
    @Volatile private var session = 0
    @Volatile private var server: ServerSocket? = null
    @Volatile private var socket: Socket? = null
    @Volatile private var out: OutputStreamWriter? = null
    @Volatile private var udp: DatagramSocket? = null
    private var regListener: NsdManager.RegistrationListener? = null
    private var discListener: NsdManager.DiscoveryListener? = null
    private var multicast: WifiManager.MulticastLock? = null

    companion object {
        const val SERVICE = "_umasankarduo._tcp."
        const val BEACON_PORT = 45454
    }

    override fun host() {
        stop()
        val my = ++session
        state = Duo.State.HOSTING; problem = ""
        io.execute {
            try {
                val ss = ServerSocket(0); server = ss
                val port = ss.localPort
                advertise(port, my)
                beacon(port, my)
                val s = ss.accept()
                if (session != my) { s.close(); return@execute }
                quietAdverts()
                begin(s, my)
            } catch (e: Exception) { if (session == my) fail("COULD NOT HOST") }
        }
    }

    override fun browse() {
        stop()
        val my = ++session
        state = Duo.State.BROWSING; problem = ""
        found.clear()
        multicast = wifi?.createMulticastLock("duo")?.apply { setReferenceCounted(false); acquire() }
        listenBeacons(my)
        discover(my)
    }

    override fun join(p: Peer) {
        val my = ++session
        quietAdverts()
        state = Duo.State.CONNECTING
        io.execute {
            try {
                val s = Socket()
                s.connect(InetSocketAddress(p.address, p.port), 6000)
                if (session != my) { s.close(); return@execute }
                begin(s, my)
            } catch (e: Exception) { if (session == my) fail("COULD NOT JOIN") }
        }
    }

    private fun begin(s: Socket, my: Int) {
        socket = s
        s.tcpNoDelay = true
        s.soTimeout = 9000
        val w = OutputStreamWriter(s.getOutputStream(), Charsets.UTF_8); out = w
        val r = BufferedReader(InputStreamReader(s.getInputStream(), Charsets.UTF_8))
        w.write(DuoHello.line(game, name) + "\n"); w.flush()
        val hello = r.readLine()
        val other = hello?.let { DuoHello.read(it, game) }
        if (other == null) { fail("NOT THE SAME GAME"); s.close(); return }
        otherName = other
        state = Duo.State.CONNECTED
        // heartbeat
        io.execute {
            while (session == my && state == Duo.State.CONNECTED) {
                send("PING")
                try { Thread.sleep(2500) } catch (_: InterruptedException) { break }
            }
        }
        try {
            while (session == my) {
                val line = r.readLine() ?: break
                if (line != "PING") inbox.add(line)
            }
        } catch (_: Exception) {}
        if (session == my) { state = Duo.State.LOST; problem = "CONNECTION LOST" }
        try { s.close() } catch (_: Exception) {}
    }

    override fun send(line: String) {
        val w = out ?: return
        val my = session
        writer.execute {
            try { w.write(line.replace("\n", " ") + "\n"); w.flush() }
            catch (_: Exception) { if (session == my && state == Duo.State.CONNECTED) { state = Duo.State.LOST; problem = "CONNECTION LOST" } }
        }
    }

    override fun poll(): String? = inbox.poll()

    override fun stop() {
        session++
        quietAdverts()
        try { socket?.close() } catch (_: Exception) {}
        try { server?.close() } catch (_: Exception) {}
        socket = null; server = null; out = null
        inbox.clear(); found.clear()
        state = Duo.State.IDLE; problem = ""; otherName = ""
    }

    private fun fail(why: String) { state = Duo.State.FAILED; problem = why }

    /** Stops advertising and looking; the open connection, if any, stays. */
    private fun quietAdverts() {
        regListener?.let { try { nsd?.unregisterService(it) } catch (_: Exception) {} }; regListener = null
        discListener?.let { try { nsd?.stopServiceDiscovery(it) } catch (_: Exception) {} }; discListener = null
        try { udp?.close() } catch (_: Exception) {}; udp = null
        try { multicast?.release() } catch (_: Exception) {}; multicast = null
    }

    // ---------------------------------------------------------------- the host makes itself known
    private fun advertise(port: Int, my: Int) {
        val n = nsd ?: return
        val info = NsdServiceInfo().apply { serviceName = "$game|$name"; serviceType = SERVICE; this.port = port }
        val l = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(i: NsdServiceInfo) {}
            override fun onRegistrationFailed(i: NsdServiceInfo, code: Int) {}
            override fun onServiceUnregistered(i: NsdServiceInfo) {}
            override fun onUnregistrationFailed(i: NsdServiceInfo, code: Int) {}
        }
        regListener = l
        try { n.registerService(info, NsdManager.PROTOCOL_DNS_SD, l) } catch (_: Exception) {}
    }

    private fun beacon(port: Int, my: Int) {
        io.execute {
            try {
                val ds = DatagramSocket().apply { broadcast = true }
                val msg = "DUOBEACON $game $port $name".toByteArray()
                while (session == my && state == Duo.State.HOSTING) {
                    for (addr in broadcastAddresses()) try { ds.send(DatagramPacket(msg, msg.size, addr, BEACON_PORT)) } catch (_: Exception) {}
                    Thread.sleep(1000)
                }
                ds.close()
            } catch (_: Exception) {}
        }
    }

    private fun broadcastAddresses(): List<InetAddress> {
        val out = ArrayList<InetAddress>()
        try {
            for (ni in java.net.NetworkInterface.getNetworkInterfaces()) {
                if (!ni.isUp || ni.isLoopback) continue
                for (ia in ni.interfaceAddresses) ia.broadcast?.let { out.add(it) }
            }
        } catch (_: Exception) {}
        if (out.isEmpty()) out.add(InetAddress.getByName("255.255.255.255"))
        return out
    }

    // ---------------------------------------------------------------- the joining phone looks
    private fun listenBeacons(my: Int) {
        io.execute {
            try {
                val ds = DatagramSocket(null).apply { reuseAddress = true; broadcast = true; soTimeout = 1500; bind(InetSocketAddress(BEACON_PORT)) }
                udp = ds
                val buf = ByteArray(256)
                while (session == my) {
                    val pk = DatagramPacket(buf, buf.size)
                    try { ds.receive(pk) } catch (_: java.net.SocketTimeoutException) { continue }
                    val p = String(pk.data, 0, pk.length).split(" ", limit = 4)
                    if (p.size == 4 && p[0] == "DUOBEACON" && p[1] == game) {
                        val port = p[2].toIntOrNull() ?: continue
                        addPeer(Peer(p[3], pk.address.hostAddress ?: continue, port))
                    }
                }
            } catch (_: Exception) {}
        }
    }

    private val resolving = java.util.concurrent.atomic.AtomicBoolean(false)
    private val toResolve = ConcurrentLinkedQueue<NsdServiceInfo>()

    private fun discover(my: Int) {
        val n = nsd ?: return
        val l = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(t: String) {}
            override fun onDiscoveryStopped(t: String) {}
            override fun onStartDiscoveryFailed(t: String, code: Int) {}
            override fun onStopDiscoveryFailed(t: String, code: Int) {}
            override fun onServiceLost(i: NsdServiceInfo) {}
            override fun onServiceFound(i: NsdServiceInfo) {
                if (session != my || !i.serviceName.startsWith("$game|")) return
                toResolve.add(i); resolveNext(my)
            }
        }
        discListener = l
        try { n.discoverServices(SERVICE, NsdManager.PROTOCOL_DNS_SD, l) } catch (_: Exception) {}
    }

    @Suppress("DEPRECATION")
    private fun resolveNext(my: Int) {
        val n = nsd ?: return
        if (!resolving.compareAndSet(false, true)) return
        val i = toResolve.poll() ?: run { resolving.set(false); return }
        try {
            n.resolveService(i, object : NsdManager.ResolveListener {
                override fun onResolveFailed(s: NsdServiceInfo, code: Int) { resolving.set(false); resolveNext(my) }
                override fun onServiceResolved(s: NsdServiceInfo) {
                    val host = s.host?.hostAddress
                    if (session == my && host != null) addPeer(Peer(s.serviceName.substringAfter("|"), host, s.port))
                    resolving.set(false); resolveNext(my)
                }
            })
        } catch (_: Exception) { resolving.set(false) }
    }

    private fun addPeer(p: Peer) {
        if (found.none { it.address == p.address && it.port == p.port }) {
            found.removeAll { it.address == p.address }  // same phone, new game: keep the newest
            found.add(p)
        }
    }
}
