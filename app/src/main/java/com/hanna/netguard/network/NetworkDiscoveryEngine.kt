package com.hanna.netguard.network

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.util.Log
import com.hanna.netguard.data.model.DeviceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

data class DiscoveredDevice(
    val ipAddress: String,
    val macAddress: String,
    val hostname: String? = null,
    val vendor: String = "Unknown Vendor",
    val deviceType: DeviceType = DeviceType.UNKNOWN,
    val isRouter: Boolean = false,
    val isSelf: Boolean = false,
    val discoverySource: String = "ARP"
)

/**
 * Combined LAN Discovery Engine:
 * 1) Parallel Ping/TCP Sweep to populate the kernel ARP neighbor cache.
 * 2) ARP Table Reading via `/proc/net/arp` (with `ip neigh show` fallback on Android 10+).
 * 3) mDNS Service Discovery via Android [NsdManager] (AirPlay, Google Cast, HTTP, IPP, HomeKit).
 * 4) NetBIOS NBSTAT (UDP 137) hostname resolution for Windows/SMB devices.
 * 5) Offline OUI vendor lookup + smart DeviceType classification.
 */
class NetworkDiscoveryEngine(private val context: Context) {

    companion object {
        private const val TAG = "HannaDiscovery"
        private val MDNS_SERVICES = listOf(
            "_http._tcp.",
            "_googlecast._tcp.",
            "_airplay._tcp.",
            "_ipp._tcp.",
            "_hap._tcp.",
            "_workstation._tcp."
        )
        private val PROBE_PORTS = listOf(80, 443, 445, 62078, 8080, 53)
        private const val MAX_CONCURRENT_PROBES = 36
    }

    suspend fun discoverDevices(
        localIp: String,
        gatewayIp: String,
        onProgress: (Float) -> Unit = {}
    ): List<DiscoveredDevice> = withContext(Dispatchers.IO) {
        val subnetPrefix = localIp.substringBeforeLast(".", "")
        if (subnetPrefix.isBlank() || localIp == "0.0.0.0") {
            return@withContext emptyList()
        }

        val mdnsHostnames = ConcurrentHashMap<String, String>()
        val mdnsServiceTags = ConcurrentHashMap<String, MutableList<String>>()
        val netbiosNames = ConcurrentHashMap<String, String>()

        onProgress(0.05f)

        // Step A: Run mDNS listener concurrently while doing Ping/TCP sweep
        val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
        val discoveryListeners = mutableListOf<NsdManager.DiscoveryListener>()
        if (nsdManager != null) {
            startMdnsDiscovery(nsdManager, discoveryListeners, mdnsHostnames, mdnsServiceTags)
        }

        // Step B: Populate ARP table via bounded parallel sweep across /24 subnet
        val semaphore = Semaphore(MAX_CONCURRENT_PROBES)
        val completedCount = java.util.concurrent.atomic.AtomicInteger(0)
        val reachableIps = ConcurrentHashMap.newKeySet<String>()

        coroutineScope {
            (1..254).map { host ->
                val targetIp = "$subnetPrefix.$host"
                async {
                    semaphore.withPermit {
                        if (targetIp == localIp || targetIp == gatewayIp || probeHost(targetIp)) {
                            reachableIps.add(targetIp)
                        }
                        val done = completedCount.incrementAndGet()
                        if (done % 16 == 0 || done == 254) {
                            onProgress(0.05f + (done / 254f) * 0.65f)
                        }
                    }
                }
            }.awaitAll()
        }

        // Allow mDNS replies to settle slightly
        delay(600)
        nsdManager?.let { stopMdnsDiscovery(it, discoveryListeners) }
        onProgress(0.75f)

        // Step C: Read ARP table entries (/proc/net/arp + `ip neigh` fallback)
        val arpTable = readArpTable()
        val candidateIps = (arpTable.keys + reachableIps + gatewayIp + localIp).toSet()

        // Step D: Resolve NetBIOS names for reachable IPs (fast UDP 137 query)
        coroutineScope {
            candidateIps.filter { it != localIp }.map { ip ->
                async {
                    val nbName = queryNetbiosName(ip)
                    if (!nbName.isNullOrBlank()) {
                        netbiosNames[ip] = nbName
                    }
                }
            }.awaitAll()
        }
        onProgress(0.92f)

        // Step E: Combine results, lookup vendor, classify device type
        val discovered = candidateIps.mapNotNull { ip ->
            val mac = arpTable[ip] ?: if (ip == localIp) {
                "02:00:00:00:00:01" // Placeholder for self when Android masks hardware MAC
            } else if (ip in reachableIps || ip == gatewayIp) {
                // Non-root Android 10+ may hide ARP MAC; synthesize stable virtual ID keyed by IP
                "FA:CA:${ip.split(".").drop(2).joinToString(":") { it.toInt().toString(16).padStart(2, '0').uppercase() }}:00:01"
            } else {
                return@mapNotNull null
            }

            if (mac == "00:00:00:00:00:00") return@mapNotNull null

            val isRouter = ip == gatewayIp
            val isSelf = ip == localIp
            val vendor = if (mac.startsWith("FA:CA:")) "Private / Hidden MAC" else MacVendorLookup.lookup(mac)

            val mdnsName = mdnsHostnames[ip]
            val nbName = netbiosNames[ip]
            val reverseDns = try {
                withTimeoutOrNull(250L) {
                    val addr = InetAddress.getByName(ip)
                    addr.canonicalHostName?.takeIf { it != ip }
                }
            } catch (_: Exception) {
                null
            }

            val hostname = mdnsName ?: nbName ?: reverseDns ?: when {
                isRouter -> "Home Router"
                isSelf -> "This Android Device"
                else -> null
            }

            val sources = buildList {
                if (arpTable.containsKey(ip)) add("ARP")
                if (mdnsName != null || mdnsServiceTags.containsKey(ip)) add("mDNS")
                if (nbName != null) add("NetBIOS")
                if (isEmpty()) add("Sweep")
            }.joinToString("+")

            val type = DeviceClassifier.classify(
                vendor = vendor,
                hostname = hostname,
                mdnsServices = mdnsServiceTags[ip].orEmpty(),
                isRouter = isRouter
            )

            DiscoveredDevice(
                ipAddress = ip,
                macAddress = mac,
                hostname = hostname,
                vendor = vendor,
                deviceType = type,
                isRouter = isRouter,
                isSelf = isSelf,
                discoverySource = sources
            )
        }.sortedWith(
            compareByDescending<DiscoveredDevice> { it.isRouter }
                .thenByDescending { it.isSelf }
                .thenBy { it.ipAddress.substringAfterLast(".").toIntOrNull() ?: 999 }
        )

        onProgress(1f)
        discovered
    }

    private fun probeHost(ip: String): Boolean {
        // Fast ICMP / echo check
        try {
            if (InetAddress.getByName(ip).isReachable(220)) return true
        } catch (_: Exception) {
        }
        // Fallback TCP connect attempt (triggers OS ARP request even if port refuses!)
        for (port in PROBE_PORTS) {
            try {
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(ip, port), 120)
                    return true
                }
            } catch (e: Exception) {
                // Connection refused means host IS alive and responded with RST!
                if (e.message?.contains("ECONNREFUSED", ignoreCase = true) == true ||
                    e.message?.contains("refused", ignoreCase = true) == true
                ) {
                    return true
                }
            }
        }
        return false
    }

    /**
     * Reads IP -> MAC mappings from `/proc/net/arp` (when accessible) and falls back
     * to `ip neigh show` for newer Android versions / rooted shells.
     */
    private fun readArpTable(): Map<String, String> {
        val map = mutableMapOf<String, String>()

        // 1) Try /proc/net/arp directly
        try {
            val arpFile = File("/proc/net/arp")
            if (arpFile.canRead()) {
                arpFile.readLines().drop(1).forEach { line ->
                    val tokens = line.trim().split(Regex("\\s+"))
                    if (tokens.size >= 4) {
                        val ip = tokens[0]
                        val flags = tokens[2]
                        val mac = tokens[3].uppercase()
                        if (flags != "0x0" && mac.matches(MAC_REGEX)) {
                            map[ip] = mac
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.d(TAG, "Direct /proc/net/arp unavailable: ${e.message}")
        }

        // 2) Fallback: `ip neigh show`
        if (map.isEmpty()) {
            try {
                val proc = Runtime.getRuntime().exec(arrayOf("ip", "neigh", "show"))
                proc.inputStream.bufferedReader().useLines { lines ->
                    lines.forEach { line ->
                        // Format: 192.168.1.10 dev wlan0 lladdr aa:bb:cc:dd:ee:ff REACHABLE
                        val match = IP_NEIGH_REGEX.find(line)
                        if (match != null) {
                            val ip = match.groupValues[1]
                            val mac = match.groupValues[2].uppercase()
                            if (mac.matches(MAC_REGEX)) {
                                map[ip] = mac
                            }
                        }
                    }
                }
                proc.waitFor()
            } catch (e: Exception) {
                Log.d(TAG, "ip neigh fallback failed: ${e.message}")
            }
        }

        return map
    }

    private fun startMdnsDiscovery(
        nsdManager: NsdManager,
        listeners: MutableList<NsdManager.DiscoveryListener>,
        hostnames: ConcurrentHashMap<String, String>,
        serviceTags: ConcurrentHashMap<String, MutableList<String>>
    ) {
        MDNS_SERVICES.forEach { serviceType ->
            val listener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {}
                override fun onDiscoveryStopped(serviceType: String) {}
                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                override fun onServiceLost(service: NsdServiceInfo) {}

                override fun onServiceFound(service: NsdServiceInfo) {
                    try {
                        nsdManager.resolveService(service, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                            override fun onServiceResolved(info: NsdServiceInfo) {
                                val host = info.host
                                if (host is Inet4Address) {
                                    val ip = host.hostAddress ?: return
                                    val cleanName = info.serviceName.trim()
                                    if (cleanName.isNotBlank()) {
                                        hostnames.putIfAbsent(ip, cleanName)
                                    }
                                    serviceTags.computeIfAbsent(ip) { mutableListOf() }.add(serviceType)
                                }
                            }
                        })
                    } catch (_: Exception) {
                    }
                }
            }

            try {
                nsdManager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
                listeners.add(listener)
            } catch (e: Exception) {
                Log.d(TAG, "mDNS start failed for $serviceType: ${e.message}")
            }
        }
    }

    private fun stopMdnsDiscovery(
        nsdManager: NsdManager,
        listeners: List<NsdManager.DiscoveryListener>
    ) {
        listeners.forEach {
            try {
                nsdManager.stopServiceDiscovery(it)
            } catch (_: Exception) {
            }
        }
    }

    /**
     * Sends a standard NetBIOS NBSTAT request to UDP port 137 to discover Windows/SMB hostnames.
     */
    private fun queryNetbiosName(ip: String): String? {
        return try {
            val query = byteArrayOf(
                0x80.toByte(), 0x94.toByte(), 0x00, 0x00, 0x00, 0x01, 0x00, 0x00,
                0x00, 0x00, 0x00, 0x00, 0x20, 0x43, 0x4b, 0x41, 0x41, 0x41, 0x41,
                0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
                0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41, 0x41,
                0x41, 0x41, 0x41, 0x41, 0x00, 0x00, 0x21, 0x00, 0x01
            )
            DatagramSocket().use { socket ->
                socket.soTimeout = 250
                val address = InetAddress.getByName(ip)
                socket.send(DatagramPacket(query, query.size, address, 137))

                val buffer = ByteArray(1024)
                val response = DatagramPacket(buffer, buffer.size)
                socket.receive(response)

                if (response.length > 57) {
                    val nameCount = buffer[56].toInt() and 0xFF
                    if (nameCount > 0 && response.length >= 57 + 15) {
                        val rawName = String(buffer, 57, 15, Charsets.US_ASCII).trim()
                        if (rawName.isNotBlank()) return rawName
                    }
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private val MAC_REGEX = Regex("^[0-9A-F]{2}(:[0-9A-F]{2}){5}$")
    private val IP_NEIGH_REGEX = Regex("(\\d+\\.\\d+\\.\\d+\\.\\d+).*lladdr\\s+([0-9a-fA-F:]{17})")
}
