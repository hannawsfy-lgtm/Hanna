package com.hanna.netguard.data.model

enum class DeviceType(val key: String) {
    SMARTPHONE("smartphone"),
    LAPTOP("laptop"),
    SMART_TV("smart_tv"),
    CAMERA("camera"),
    ROUTER("router"),
    TABLET("tablet"),
    GAMING_CONSOLE("gaming_console"),
    PRINTER("printer"),
    IOT("iot"),
    UNKNOWN("unknown");

    companion object {
        fun fromKey(key: String?): DeviceType =
            entries.firstOrNull { it.key == key } ?: UNKNOWN
    }
}
