package com.hanna.netguard.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import com.hanna.netguard.data.model.RouterInfo
import java.net.Inet4Address
import java.net.InetAddress
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Reads active Wi-Fi connection metadata (SSID, BSSID, RSSI, Link Speed, Gateway, Subnet, DNS).
 */
class WifiInfoProvider(private val context: Context) {

    @Suppress("DEPRECATION")
    fun getCurrentRouterInfo(connectedCount: Int = 0): RouterInfo {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val wifiManager =
            context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

        val activeNetwork = connectivityManager.activeNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(activeNetwork)
        val linkProps = connectivityManager.getLinkProperties(activeNetwork)

        val isWifi = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        if (!isWifi) {
            return RouterInfo(ssid = "No Wi-Fi", connectedCount = 0)
        }

        val wifiInfo: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            (capabilities.transportInfo as? WifiInfo) ?: wifiManager.connectionInfo
        } else {
            wifiManager.connectionInfo
        }

        val dhcp = wifiManager.dhcpInfo
        val gatewayFromLink = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress

        val gatewayIp = gatewayFromLink ?: intToIp(dhcp?.gateway ?: 0).takeIf { it != "0.0.0.0" } ?: "192.168.1.1"
        val localIp = linkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet4Address }
            ?.address?.hostAddress
            ?: intToIp(wifiInfo?.ipAddress ?: 0)

        val subnetMask = dhcp?.netmask?.takeIf { it != 0 }?.let { intToIp(it) } ?: "255.255.255.0"
        val dns = linkProps?.dnsServers?.firstOrNull { it is Inet4Address }?.hostAddress
            ?: dhcp?.dns1?.takeIf { it != 0 }?.let { intToIp(it) }
            ?: "--"

        val rawSsid = wifiInfo?.ssid?.removePrefix("\"")?.removeSuffix("\"") ?: "Wi-Fi Network"
        val ssid = if (rawSsid == "<unknown ssid>") "Location Permission Needed" else rawSsid
        val rssi = wifiInfo?.rssi ?: -100
        val signalPct = WifiManager.calculateSignalLevel(rssi, 100).coerceIn(0, 100)

        return RouterInfo(
            ssid = ssid,
            bssid = wifiInfo?.bssid ?: "--:--:--:--:--:--",
            gatewayIp = gatewayIp,
            localIp = localIp,
            subnetMask = subnetMask,
            dnsPrimary = dns,
            rssiDbm = rssi,
            signalPercent = signalPct,
            linkSpeedMbps = wifiInfo?.linkSpeed ?: 0,
            frequencyMhz = wifiInfo?.frequency ?: 0,
            connectedCount = connectedCount
        )
    }

    private fun intToIp(ip: Int): String {
        val bytes = ByteBuffer.allocate(4)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(ip)
            .array()
        return InetAddress.getByAddress(bytes).hostAddress ?: "0.0.0.0"
    }
}
