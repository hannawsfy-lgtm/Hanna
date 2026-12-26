package com.hanna.netguard.network

import com.hanna.netguard.data.model.DeviceType

/**
 * Infers a likely DeviceType from vendor, hostname, mDNS hints, and gateway flag.
 */
object DeviceClassifier {

    fun classify(
        vendor: String,
        hostname: String?,
        mdnsServices: List<String> = emptyList(),
        isRouter: Boolean = false
    ): DeviceType {
        if (isRouter) return DeviceType.ROUTER

        val v = vendor.lowercase()
        val h = (hostname ?: "").lowercase()
        val s = mdnsServices.joinToString(" ").lowercase()

        return when {
            // Router clues
            h.contains("router") || h.contains("gateway") || h.contains("hg") && v.contains("huawei") ||
                v.contains("tp-link") || v.contains("zte") || v.contains("d-link") || v.contains("netgear") -> {
                if (h.contains("cam") || h.contains("tapo")) DeviceType.CAMERA else DeviceType.ROUTER
            }
            // Cameras
            v.contains("hikvision") || v.contains("dahua") || h.contains("cam") || h.contains("ipcam") ||
                h.contains("ezviz") || h.contains("tapo-c") || h.contains("nvr") -> DeviceType.CAMERA
            // Smart TV / Streaming
            s.contains("googlecast") || s.contains("airplay") || h.contains("tv") || h.contains("bravia") ||
                h.contains("webos") || h.contains("tizen") || h.contains("chromecast") || h.contains("roku") ||
                v.contains("lg") && !h.contains("phone") -> DeviceType.SMART_TV
            // Gaming Consoles
            h.contains("playstation") || h.contains("ps5") || h.contains("ps4") ||
                h.contains("xbox") || h.contains("nintendo") -> DeviceType.GAMING_CONSOLE
            // Printers
            s.contains("_ipp._tcp") || s.contains("printer") || h.contains("printer") ||
                h.contains("laserjet") || v.contains("canon") || v.contains("epson") || v.contains("brother") -> DeviceType.PRINTER
            // Tablets
            h.contains("ipad") || h.contains("tab") || h.contains("tablet") -> DeviceType.TABLET
            // Laptops / Desktops
            h.contains("macbook") || h.contains("desktop") || h.contains("laptop") ||
                h.contains("win") || h.contains("ubuntu") || h.contains("pc") ||
                v.contains("dell") || v.contains("hp") || v.contains("lenovo") || v.contains("intel") -> DeviceType.LAPTOP
            // IoT / Smart Home
            v.contains("espressif") || v.contains("tuya") || v.contains("raspberry") ||
                s.contains("_hap._tcp") || h.contains("esp") || h.contains("plug") || h.contains("bulb") -> DeviceType.IOT
            // Smartphones
            v.contains("apple") || v.contains("samsung") || v.contains("xiaomi") || v.contains("oppo") ||
                v.contains("oneplus") || v.contains("vivo") || v.contains("private mac") ||
                h.contains("iphone") || h.contains("android") || h.contains("galaxy") || h.contains("redmi") -> DeviceType.SMARTPHONE
            else -> DeviceType.UNKNOWN
        }
    }
}
