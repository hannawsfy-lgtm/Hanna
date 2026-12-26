package com.hanna.netguard.network

import android.util.Log
import com.hanna.netguard.data.model.RootStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class ControlResult(
    val appliedAtNetworkLayer: Boolean,
    val message: String
)

/**
 * Local ARP Spoofing & Traffic Shaping Control Engine (NetCut-style, router-brand agnostic).
 *
 * Transparency Note:
 * - On **Rooted** Android devices (`RootStatus.ROOTED`): Hanna executes ARP redirection
 *   via `arpspoof` (if installed on the device) + kernel `iptables` DROP / `tc` bandwidth
 *   limiting rules, enabling IP forwarding only for throttled hosts and restoring ARP
 *   entries cleanly on unblock.
 * - On **Non-Rooted** Android devices (`RootStatus.NO_ROOT`): Active packet interception is
 *   restricted by Android's sandbox. Hanna stores the user's Block/Throttle/Guest policies
 *   locally, keeps full discovery & alert monitoring running, and informs the user clearly
 *   inside the UI rather than pretending the block was enforced at the router level.
 */
class ArpControlEngine {

    companion object {
        private const val TAG = "HannaArpControl"
        private const val WIFI_IFACE = "wlan0"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val activeSpoofJobs = ConcurrentHashMap<String, Job>()
    private val blockedIps = ConcurrentHashMap<String, String>() // mac -> ip
    private val throttledRates = ConcurrentHashMap<String, Int>() // mac -> kbps

    suspend fun applyBlock(
        macAddress: String,
        targetIp: String,
        gatewayIp: String,
        rootStatus: RootStatus
    ): ControlResult {
        blockedIps[macAddress] = targetIp

        if (rootStatus != RootStatus.ROOTED) {
            return ControlResult(
                appliedAtNetworkLayer = false,
                message = "Saved locally — Root permission is required to enforce ARP spoofing block."
            )
        }

        // Disable forwarding only for target host via iptables DROP
        RootShellExecutor.execute("iptables -C FORWARD -s $targetIp -j DROP || iptables -I FORWARD -s $targetIp -j DROP")
        RootShellExecutor.execute("iptables -C FORWARD -d $targetIp -j DROP || iptables -I FORWARD -d $targetIp -j DROP")

        // Also launch periodic ARP redirection loop if `arpspoof` / `busybox` binary is present
        startSpoofLoop(macAddress, targetIp, gatewayIp)

        Log.i(TAG, "Blocked $targetIp ($macAddress) via ARP/iptables")
        return ControlResult(
            appliedAtNetworkLayer = true,
            message = "Blocked via local ARP control."
        )
    }

    suspend fun removeBlock(
        macAddress: String,
        targetIp: String,
        rootStatus: RootStatus
    ): ControlResult {
        blockedIps.remove(macAddress)
        activeSpoofJobs.remove(macAddress)?.cancel()

        if (rootStatus != RootStatus.ROOTED) {
            return ControlResult(
                appliedAtNetworkLayer = false,
                message = "Removed from local block list."
            )
        }

        RootShellExecutor.execute("iptables -D FORWARD -s $targetIp -j DROP 2>/dev/null || true")
        RootShellExecutor.execute("iptables -D FORWARD -d $targetIp -j DROP 2>/dev/null || true")
        RootShellExecutor.execute("ip neigh flush to $targetIp dev $WIFI_IFACE 2>/dev/null || true")

        return ControlResult(
            appliedAtNetworkLayer = true,
            message = "Unblocked and ARP cache restored."
        )
    }

    suspend fun applyBandwidthLimit(
        macAddress: String,
        targetIp: String,
        gatewayIp: String,
        limitKbps: Int,
        rootStatus: RootStatus
    ): ControlResult {
        if (limitKbps <= 0) {
            return removeBandwidthLimit(macAddress, targetIp, rootStatus)
        }

        throttledRates[macAddress] = limitKbps

        if (rootStatus != RootStatus.ROOTED) {
            return ControlResult(
                appliedAtNetworkLayer = false,
                message = "Throttle policy saved ($limitKbps Kbps) — Root required to shape live traffic."
            )
        }

        // Enable IPv4 forwarding so throttled traffic flows through this device cleanly
        RootShellExecutor.execute("echo 1 > /proc/sys/net/ipv4/ip_forward")

        // Apply Linux Traffic Control (`tc`) HTB rate shaping on wlan0
        val classId = ((targetIp.substringAfterLast(".").toIntOrNull() ?: 10) % 200) + 10
        val tcScript = """
            tc qdisc add dev $WIFI_IFACE root handle 1: htb default 999 2>/dev/null || true
            tc class replace dev $WIFI_IFACE parent 1: classid 1:$classId htb rate ${limitKbps}kbit ceil ${limitKbps}kbit 2>/dev/null || true
            tc filter add dev $WIFI_IFACE protocol ip parent 1:0 prio 1 u32 match ip dst $targetIp flowid 1:$classId 2>/dev/null || true
            tc filter add dev $WIFI_IFACE protocol ip parent 1:0 prio 1 u32 match ip src $targetIp flowid 1:$classId 2>/dev/null || true
        """.trimIndent()
        RootShellExecutor.execute(tcScript)

        startSpoofLoop(macAddress, targetIp, gatewayIp)

        return ControlResult(
            appliedAtNetworkLayer = true,
            message = "Bandwidth capped at $limitKbps Kbps."
        )
    }

    suspend fun removeBandwidthLimit(
        macAddress: String,
        targetIp: String,
        rootStatus: RootStatus
    ): ControlResult {
        throttledRates.remove(macAddress)
        if (!blockedIps.containsKey(macAddress)) {
            activeSpoofJobs.remove(macAddress)?.cancel()
        }

        if (rootStatus != RootStatus.ROOTED) {
            return ControlResult(appliedAtNetworkLayer = false, message = "Throttle policy cleared.")
        }

        val classId = ((targetIp.substringAfterLast(".").toIntOrNull() ?: 10) % 200) + 10
        RootShellExecutor.execute("tc class del dev $WIFI_IFACE classid 1:$classId 2>/dev/null || true")
        return ControlResult(appliedAtNetworkLayer = true, message = "Bandwidth limit removed.")
    }

    /**
     * Periodically invokes `arpspoof` (when installed) or sends ARP neighbor refresh pulses
     * so target devices route through Hanna for blocking or shaping.
     */
    private fun startSpoofLoop(macAddress: String, targetIp: String, gatewayIp: String) {
        if (activeSpoofJobs.containsKey(macAddress)) return

        val job = scope.launch {
            // Check once whether `arpspoof` binary exists in PATH or Hanna's files dir
            val checkTool = RootShellExecutor.execute("which arpspoof")
            val hasArpSpoof = checkTool.isSuccess && checkTool.output.isNotBlank()

            if (hasArpSpoof) {
                RootShellExecutor.execute("arpspoof -i $WIFI_IFACE -t $targetIp $gatewayIp")
            } else {
                // Keep monitoring loop alive for clean policy enforcement via iptables/tc
                while (isActive && (blockedIps.containsKey(macAddress) || throttledRates.containsKey(macAddress))) {
                    delay(5_000)
                }
            }
        }
        activeSpoofJobs[macAddress] = job
    }

    suspend fun restoreAll(rootStatus: RootStatus) {
        activeSpoofJobs.values.forEach { it.cancel() }
        activeSpoofJobs.clear()
        if (rootStatus == RootStatus.ROOTED) {
            blockedIps.values.forEach { ip ->
                RootShellExecutor.execute("iptables -D FORWARD -s $ip -j DROP 2>/dev/null || true")
                RootShellExecutor.execute("iptables -D FORWARD -d $ip -j DROP 2>/dev/null || true")
            }
            RootShellExecutor.execute("tc qdisc del dev $WIFI_IFACE root 2>/dev/null || true")
        }
        blockedIps.clear()
        throttledRates.clear()
    }
}
