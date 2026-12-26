package com.hanna.netguard.data.model

enum class RootStatus {
    ROOTED,
    NO_ROOT,
    CHECKING
}

data class RouterInfo(
    val ssid: String = "Unknown",
    val bssid: String = "--:--:--:--:--:--",
    val gatewayIp: String = "192.168.1.1",
    val localIp: String = "0.0.0.0",
    val subnetMask: String = "255.255.255.0",
    val dnsPrimary: String = "--",
    val rssiDbm: Int = -100,
    val signalPercent: Int = 0,
    val linkSpeedMbps: Int = 0,
    val frequencyMhz: Int = 0,
    val connectedCount: Int = 0,
    val upnpSupported: Boolean = false,
    val tr064Supported: Boolean = false,
    val upnpModelName: String? = null,
    val upnpManufacturer: String? = null,
    val upnpWanStatus: String? = null,
    val upnpDownstreamBytes: Long? = null,
    val upnpUpstreamBytes: Long? = null,
    val upnpLastCheckedMs: Long = 0L
) {
    val bandLabel: String
        get() = when {
            frequencyMhz >= 5000 -> "5 GHz"
            frequencyMhz in 2400..2500 -> "2.4 GHz"
            else -> "--"
        }
}

data class AppSettings(
    val onboardingCompleted: Boolean = false,
    val maxAllowedDevices: Int = 12,
    val autoBlockOverLimit: Boolean = false,
    val unknownDeviceAlerts: Boolean = true,
    val backgroundScanMinutes: Int = 15,
    val guestModeEnabled: Boolean = false,
    val guestStartHour: Int = 22,
    val guestEndHour: Int = 7,
    val languageTag: String = "ar" // "ar" or "en"
)
