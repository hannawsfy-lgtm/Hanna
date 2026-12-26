package com.hanna.netguard

import com.hanna.netguard.data.model.DeviceType
import com.hanna.netguard.network.DeviceClassifier
import com.hanna.netguard.network.MacVendorLookup
import org.junit.Assert.assertEquals
import org.junit.Test

class NetworkClassificationTest {

    @Test
    fun macVendorLookup_recognizesKnownVendors() {
        assertEquals("Apple", MacVendorLookup.lookup("28:CF:E9:12:34:56"))
        assertEquals("Huawei", MacVendorLookup.lookup("00:e0:fc:aa:bb:cc"))
        assertEquals("Hikvision", MacVendorLookup.lookup("28-57-BE-01-02-03"))
    }

    @Test
    fun macVendorLookup_detectsPrivateRandomizedMac() {
        assertEquals("Private MAC (Mobile)", MacVendorLookup.lookup("0A:11:22:33:44:55"))
    }

    @Test
    fun deviceClassifier_identifiesDeviceTypes() {
        assertEquals(
            DeviceType.ROUTER,
            DeviceClassifier.classify(vendor = "Huawei", hostname = "HG8245", isRouter = true)
        )
        assertEquals(
            DeviceType.CAMERA,
            DeviceClassifier.classify(vendor = "Hikvision", hostname = "IPCam-Garage")
        )
        assertEquals(
            DeviceType.SMART_TV,
            DeviceClassifier.classify(
                vendor = "Samsung",
                hostname = "LivingRoom-TV",
                mdnsServices = listOf("_googlecast._tcp.")
            )
        )
        assertEquals(
            DeviceType.LAPTOP,
            DeviceClassifier.classify(vendor = "Dell", hostname = "DESKTOP-AHMED")
        )
    }
}
