package com.hanna.netguard.network

/**
 * Offline IEEE OUI (first 3 bytes of MAC address) vendor lookup database.
 * Covers popular home routers, smartphones, laptops, smart TVs, cameras, and IoT brands.
 */
object MacVendorLookup {

    private val ouiMap: Map<String, String> = mapOf(
        // Apple
        "00:03:93" to "Apple", "00:1C:B3" to "Apple", "00:25:00" to "Apple",
        "14:10:9F" to "Apple", "28:CF:E9" to "Apple", "3C:07:54" to "Apple",
        "40:6C:8F" to "Apple", "60:03:08" to "Apple", "70:EC:E4" to "Apple",
        "8C:85:90" to "Apple", "A4:5E:60" to "Apple", "BC:52:B7" to "Apple",
        "D0:03:4B" to "Apple", "F0:18:98" to "Apple", "F4:5C:89" to "Apple",
        // Samsung
        "00:07:AB" to "Samsung", "00:15:99" to "Samsung", "00:26:37" to "Samsung",
        "18:3A:2D" to "Samsung", "24:4B:03" to "Samsung", "34:23:BA" to "Samsung",
        "50:01:BB" to "Samsung", "64:B8:53" to "Samsung", "84:25:DB" to "Samsung",
        "A0:82:1F" to "Samsung", "C0:BD:D1" to "Samsung", "E4:7C:F9" to "Samsung",
        "FC:A1:3E" to "Samsung",
        // Huawei / ZTE / WE Routers (common in Egypt & MENA)
        "00:E0:FC" to "Huawei", "04:BD:70" to "Huawei", "28:31:52" to "Huawei",
        "48:46:FB" to "Huawei", "70:72:3C" to "Huawei", "88:28:B3" to "Huawei",
        "A4:99:47" to "Huawei", "D4:6A:A8" to "Huawei", "E0:24:7F" to "Huawei",
        "00:19:C6" to "ZTE", "14:60:80" to "ZTE", "34:4B:50" to "ZTE",
        "54:22:F8" to "ZTE", "78:96:82" to "ZTE", "CC:1A:FA" to "ZTE",
        // TP-Link
        "00:27:19" to "TP-Link", "14:CC:20" to "TP-Link", "30:B5:C2" to "TP-Link",
        "50:C7:BF" to "TP-Link", "60:E3:27" to "TP-Link", "98:DA:C4" to "TP-Link",
        "B0:BE:76" to "TP-Link", "C0:25:E9" to "TP-Link", "E8:DE:27" to "TP-Link",
        // D-Link & Netgear & Asus
        "00:1B:11" to "D-Link", "1C:7E:E5" to "D-Link", "28:10:7B" to "D-Link",
        "00:1E:2A" to "Netgear", "2C:B0:5D" to "Netgear", "A4:2B:8C" to "Netgear",
        "04:D4:C4" to "ASUS", "2C:56:DC" to "ASUS", "AC:9E:17" to "ASUS",
        // Xiaomi / Redmi / Poco
        "04:CF:8C" to "Xiaomi", "14:F6:5A" to "Xiaomi", "28:6C:07" to "Xiaomi",
        "34:CE:00" to "Xiaomi", "50:EC:50" to "Xiaomi", "64:09:80" to "Xiaomi",
        "78:11:DC" to "Xiaomi", "8C:BE:BE" to "Xiaomi", "B0:E2:35" to "Xiaomi",
        "F4:8B:32" to "Xiaomi",
        // OPPO / Realme / Vivo / OnePlus
        "1C:77:F6" to "OPPO", "A4:3B:FA" to "OPPO", "E8:B4:C8" to "OPPO",
        "94:65:2D" to "OnePlus", "AC:37:43" to "OnePlus",
        "2C:26:17" to "Vivo", "A4:55:90" to "Vivo",
        // Google
        "00:1A:11" to "Google", "3C:5A:B4" to "Google", "54:60:09" to "Google",
        "94:EB:2C" to "Google", "F4:F5:D8" to "Google",
        // LG / Sony (Smart TVs & PlayStation)
        "00:1C:62" to "LG", "10:68:3F" to "LG", "38:8C:50" to "LG",
        "A8:23:FE" to "LG", "CC:2D:8C" to "LG",
        "00:13:A9" to "Sony", "28:0D:FC" to "Sony", "70:9E:29" to "Sony",
        "AC:9B:0A" to "Sony", "FC:0F:E6" to "Sony",
        // Laptops: Dell, HP, Lenovo, Intel
        "00:14:22" to "Dell", "18:03:73" to "Dell", "F8:B1:56" to "Dell",
        "00:1A:4B" to "HP", "3C:D9:2B" to "HP", "A0:D3:C1" to "HP",
        "00:21:CC" to "Lenovo", "28:D2:44" to "Lenovo", "54:EE:75" to "Lenovo",
        "00:1B:77" to "Intel", "34:13:E8" to "Intel", "80:86:F2" to "Intel",
        // Cameras & IoT (Hikvision, Dahua, Espressif, Raspberry Pi, Tuya)
        "28:57:BE" to "Hikvision", "44:19:B6" to "Hikvision", "BC:AD:28" to "Hikvision",
        "3C:EF:8C" to "Dahua", "E0:50:8B" to "Dahua",
        "24:0A:C4" to "Espressif IoT", "30:AE:A4" to "Espressif IoT", "84:CC:A8" to "Espressif IoT",
        "B8:27:EB" to "Raspberry Pi", "DC:A6:32" to "Raspberry Pi", "E4:5F:01" to "Raspberry Pi",
        "10:D5:61" to "Tuya Smart", "50:8A:06" to "Tuya Smart",
        // Printers
        "00:1E:8F" to "Canon", "00:00:48" to "Epson", "00:80:77" to "Brother"
    )

    fun lookup(macAddress: String): String {
        val normalized = macAddress.trim().uppercase().replace("-", ":")
        val parts = normalized.split(":")
        if (parts.size < 3) return "Unknown Vendor"

        val prefix = "${parts[0]}:${parts[1]}:${parts[2]}"
        ouiMap[prefix]?.let { return it }

        // Check locally-administered MAC bit (randomized MAC used by Android 10+ / iOS 14+)
        val firstByte = parts[0].toIntOrNull(16) ?: return "Unknown Vendor"
        return if ((firstByte and 0x02) != 0) {
            "Private MAC (Mobile)"
        } else {
            "Unknown Vendor"
        }
    }
}
