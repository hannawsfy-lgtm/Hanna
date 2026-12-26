package com.hanna.netguard.network

import android.net.TrafficStats
import com.hanna.netguard.data.model.RootStatus

data class TrafficDelta(
    val rxBytes: Long,
    val txBytes: Long
)

/**
 * Estimates per-device network usage.
 * - On Rooted devices: reads kernel `iptables` accounting chain byte counters per IP.
 * - On Non-Rooted devices: reads local device totals via [TrafficStats] for self and
 *   reports conservative approximate delta = 0 for peer hosts (since Android isolates
 *   per-LAN-host packet stats without root or router UPnP/SNMP support).
 */
class TrafficMonitor {

    private var lastSelfRx: Long = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
    private var lastSelfTx: Long = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
    private val lastIpCounters = mutableMapOf<String, TrafficDelta>()

    suspend fun sampleDeviceDelta(
        ipAddress: String,
        isSelf: Boolean,
        rootStatus: RootStatus
    ): TrafficDelta {
        if (isSelf) {
            val currentRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            val currentTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            val delta = TrafficDelta(
                rxBytes = (currentRx - lastSelfRx).coerceAtLeast(0L),
                txBytes = (currentTx - lastSelfTx).coerceAtLeast(0L)
            )
            lastSelfRx = currentRx
            lastSelfTx = currentTx
            return delta
        }

        if (rootStatus != RootStatus.ROOTED) {
            return TrafficDelta(0L, 0L)
        }

        // Parse iptables accounting rule counters for this LAN IP if present
        val result = RootShellExecutor.execute(
            "iptables -L FORWARD -v -n -x | grep '$ipAddress'"
        )
        if (!result.isSuccess || result.output.isBlank()) {
            return TrafficDelta(0L, 0L)
        }

        var rxTotal = 0L
        var txTotal = 0L
        result.output.lines().forEach { line ->
            val cols = line.trim().split(Regex("\\s+"))
            if (cols.size >= 9) {
                val bytes = cols[1].toLongOrNull() ?: 0L
                val src = cols[7]
                val dst = cols[8]
                if (dst == ipAddress) rxTotal += bytes
                if (src == ipAddress) txTotal += bytes
            }
        }

        val previous = lastIpCounters[ipAddress] ?: TrafficDelta(rxTotal, txTotal)
        lastIpCounters[ipAddress] = TrafficDelta(rxTotal, txTotal)

        return TrafficDelta(
            rxBytes = (rxTotal - previous.rxBytes).coerceAtLeast(0L),
            txBytes = (txTotal - previous.txBytes).coerceAtLeast(0L)
        )
    }

    suspend fun ensureAccountingRule(ipAddress: String, rootStatus: RootStatus) {
        if (rootStatus != RootStatus.ROOTED) return
        RootShellExecutor.execute("iptables -C FORWARD -s $ipAddress -j ACCEPT 2>/dev/null || iptables -A FORWARD -s $ipAddress -j ACCEPT")
        RootShellExecutor.execute("iptables -C FORWARD -d $ipAddress -j ACCEPT 2>/dev/null || iptables -A FORWARD -d $ipAddress -j ACCEPT")
    }
}
