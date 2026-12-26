package com.hanna.netguard.data.repository

import android.content.Context
import com.hanna.netguard.data.local.HannaDatabase
import com.hanna.netguard.data.local.entity.ConnectionLogEntity
import com.hanna.netguard.data.local.entity.DeviceEntity
import com.hanna.netguard.data.local.entity.TrafficSampleEntity
import com.hanna.netguard.data.model.AppSettings
import com.hanna.netguard.data.model.DeviceType
import com.hanna.netguard.data.model.RootStatus
import com.hanna.netguard.data.model.RouterInfo
import com.hanna.netguard.data.preferences.HannaPreferences
import com.hanna.netguard.network.ArpControlEngine
import com.hanna.netguard.network.ControlResult
import com.hanna.netguard.network.NetworkDiscoveryEngine
import com.hanna.netguard.network.RootShellExecutor
import com.hanna.netguard.network.RouterProtocolClient
import com.hanna.netguard.network.TrafficMonitor
import com.hanna.netguard.network.WifiInfoProvider
import com.hanna.netguard.worker.NotificationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.Calendar

data class ScanSummary(
    val totalDiscovered: Int,
    val newUnknownDevices: List<DeviceEntity>,
    val routerInfo: RouterInfo
)

class NetworkRepository(private val context: Context) {

    private val database = HannaDatabase.getInstance(context)
    private val deviceDao = database.deviceDao()
    private val logDao = database.connectionLogDao()
    private val trafficDao = database.trafficSampleDao()

    val preferences = HannaPreferences(context)
    private val wifiInfoProvider = WifiInfoProvider(context)
    private val discoveryEngine = NetworkDiscoveryEngine(context)
    private val arpControlEngine = ArpControlEngine()
    private val trafficMonitor = TrafficMonitor()
    private val routerProtocolClient = RouterProtocolClient()

    val devicesFlow: Flow<List<DeviceEntity>> = deviceDao.observeAllDevices()
    val settingsFlow: Flow<AppSettings> = preferences.settingsFlow

    fun observeDevice(mac: String): Flow<DeviceEntity?> = deviceDao.observeDeviceByMac(mac)
    fun observeLogsForDevice(mac: String): Flow<List<ConnectionLogEntity>> = logDao.observeLogsForDevice(mac)
    fun observeTrafficForDevice(mac: String): Flow<List<TrafficSampleEntity>> = trafficDao.observeRecentSamples(mac)

    suspend fun detectRoot(): RootStatus = RootShellExecutor.detectRootStatus()

    suspend fun getRouterInfo(includeUpnpProbe: Boolean = false): RouterInfo {
        val onlineCount = deviceDao.getOnlineDevicesOnce().size
        val base = wifiInfoProvider.getCurrentRouterInfo(connectedCount = onlineCount)
        if (!includeUpnpProbe) return base

        val probe = routerProtocolClient.probeRouter()
        return base.copy(
            upnpSupported = probe.upnpSupported,
            tr064Supported = probe.tr064Supported,
            upnpModelName = probe.modelName,
            upnpManufacturer = probe.manufacturer,
            upnpWanStatus = probe.wanStatus,
            upnpDownstreamBytes = probe.downstreamBytes,
            upnpUpstreamBytes = probe.upstreamBytes,
            upnpLastCheckedMs = System.currentTimeMillis()
        )
    }

    suspend fun runFullScan(
        rootStatus: RootStatus,
        notifyUnknown: Boolean = true,
        onProgress: (Float) -> Unit = {}
    ): ScanSummary {
        val settings = settingsFlow.first()
        val routerInfo = wifiInfoProvider.getCurrentRouterInfo()
        val now = System.currentTimeMillis()

        val discovered = discoveryEngine.discoverDevices(
            localIp = routerInfo.localIp,
            gatewayIp = routerInfo.gatewayIp,
            onProgress = onProgress
        )

        val newUnknowns = mutableListOf<DeviceEntity>()
        val onlineMacs = mutableListOf<String>()

        discovered.forEach { d ->
            onlineMacs.add(d.macAddress)
            val existing = deviceDao.getDeviceByMac(d.macAddress)
            val entity = if (existing == null) {
                val created = DeviceEntity(
                    macAddress = d.macAddress,
                    ipAddress = d.ipAddress,
                    hostname = d.hostname,
                    vendor = d.vendor,
                    deviceType = d.deviceType.key,
                    isOnline = true,
                    isTrusted = d.isRouter || d.isSelf,
                    isRouter = d.isRouter,
                    isSelf = d.isSelf,
                    firstSeenMs = now,
                    lastSeenMs = now,
                    discoverySource = d.discoverySource
                )
                deviceDao.upsertDevice(created)
                if (!d.isRouter && !d.isSelf) {
                    newUnknowns.add(created)
                    logDao.insertLog(
                        ConnectionLogEntity(
                            deviceMac = d.macAddress,
                            eventType = "NEW_UNKNOWN",
                            detail = "${d.ipAddress} (${d.discoverySource})",
                            timestampMs = now
                        )
                    )
                }
                created
            } else {
                val updated = existing.copy(
                    ipAddress = d.ipAddress,
                    hostname = d.hostname ?: existing.hostname,
                    vendor = if (existing.vendor == "Unknown Vendor") d.vendor else existing.vendor,
                    isOnline = true,
                    lastSeenMs = now,
                    discoverySource = d.discoverySource
                )
                deviceDao.updateDevice(updated)
                if (!existing.isOnline) {
                    logDao.insertLog(
                        ConnectionLogEntity(
                            deviceMac = d.macAddress,
                            eventType = "CONNECTED",
                            detail = d.ipAddress,
                            timestampMs = now
                        )
                    )
                }
                updated
            }

            // Sample approximate traffic delta
            trafficMonitor.ensureAccountingRule(entity.ipAddress, rootStatus)
            val delta = trafficMonitor.sampleDeviceDelta(
                ipAddress = entity.ipAddress,
                isSelf = entity.isSelf,
                rootStatus = rootStatus
            )
            if (delta.rxBytes > 0 || delta.txBytes > 0) {
                deviceDao.addTrafficBytes(entity.macAddress, delta.rxBytes, delta.txBytes)
                trafficDao.insertSample(
                    TrafficSampleEntity(
                        deviceMac = entity.macAddress,
                        rxBytesDelta = delta.rxBytes,
                        txBytesDelta = delta.txBytes,
                        timestampMs = now
                    )
                )
            }
        }

        if (onlineMacs.isNotEmpty()) {
            deviceDao.markOfflineExcept(onlineMacs)
        } else {
            deviceDao.markAllOffline()
        }

        // Unknown Device Alert notification
        if (notifyUnknown && settings.unknownDeviceAlerts && newUnknowns.isNotEmpty()) {
            newUnknowns.forEach { dev ->
                NotificationHelper.showUnknownDeviceAlert(
                    context = context,
                    deviceName = dev.displayName,
                    ipAddress = dev.ipAddress,
                    vendor = dev.vendor
                )
            }
        }

        // Max simultaneous devices check
        val onlineNow = deviceDao.getOnlineDevicesOnce()
        if (onlineNow.size > settings.maxAllowedDevices) {
            NotificationHelper.showMaxLimitAlert(context, onlineNow.size, settings.maxAllowedDevices)
            if (settings.autoBlockOverLimit && newUnknowns.isNotEmpty()) {
                val overflowCount = onlineNow.size - settings.maxAllowedDevices
                newUnknowns.take(overflowCount).forEach { dev ->
                    setDeviceBlocked(dev.macAddress, true, routerInfo.gatewayIp, rootStatus)
                }
            }
        }

        // Enforce Guest Mode schedules
        enforceGuestSchedules(settings, routerInfo.gatewayIp, rootStatus)

        // Prune logs older than 14 days
        val cutoff = now - 14L * 24 * 60 * 60 * 1000
        logDao.pruneOlderThan(cutoff)
        trafficDao.pruneOlderThan(cutoff)

        return ScanSummary(
            totalDiscovered = discovered.size,
            newUnknownDevices = newUnknowns,
            routerInfo = routerInfo.copy(connectedCount = onlineNow.size)
        )
    }

    suspend fun setDeviceBlocked(
        macAddress: String,
        blocked: Boolean,
        gatewayIp: String,
        rootStatus: RootStatus
    ): ControlResult {
        val device = deviceDao.getDeviceByMac(macAddress)
            ?: return ControlResult(false, "Device not found")
        if (device.isRouter || device.isSelf) {
            return ControlResult(false, "Cannot block router or this device")
        }

        deviceDao.setBlocked(macAddress, blocked)
        val result = if (blocked) {
            arpControlEngine.applyBlock(macAddress, device.ipAddress, gatewayIp, rootStatus)
        } else {
            arpControlEngine.removeBlock(macAddress, device.ipAddress, rootStatus)
        }

        logDao.insertLog(
            ConnectionLogEntity(
                deviceMac = macAddress,
                eventType = if (blocked) "BLOCKED" else "UNBLOCKED",
                detail = result.message
            )
        )
        return result
    }

    suspend fun setDeviceThrottle(
        macAddress: String,
        limitKbps: Int,
        gatewayIp: String,
        rootStatus: RootStatus
    ): ControlResult {
        val device = deviceDao.getDeviceByMac(macAddress)
            ?: return ControlResult(false, "Device not found")

        deviceDao.setThrottleLimit(macAddress, limitKbps)
        val result = arpControlEngine.applyBandwidthLimit(
            macAddress = macAddress,
            targetIp = device.ipAddress,
            gatewayIp = gatewayIp,
            limitKbps = limitKbps,
            rootStatus = rootStatus
        )
        logDao.insertLog(
            ConnectionLogEntity(
                deviceMac = macAddress,
                eventType = "THROTTLED",
                detail = if (limitKbps > 0) "${limitKbps} Kbps" else "Unlimited"
            )
        )
        return result
    }

    suspend fun updateDeviceIdentity(macAddress: String, alias: String?, type: DeviceType) {
        deviceDao.setCustomAlias(macAddress, alias?.trim()?.ifBlank { null })
        deviceDao.setDeviceType(macAddress, type.key)
    }

    suspend fun setDeviceGuestPolicy(
        macAddress: String,
        isGuest: Boolean,
        startHour: Int?,
        endHour: Int?
    ) {
        deviceDao.setGuestPolicy(macAddress, isGuest, startHour, endHour)
        logDao.insertLog(
            ConnectionLogEntity(
                deviceMac = macAddress,
                eventType = "GUEST_RESTRICTED",
                detail = if (isGuest) "Guest policy enabled ($startHour:00 - $endHour:00)" else "Removed from Guest Mode"
            )
        )
    }

    suspend fun setDeviceTrusted(macAddress: String, trusted: Boolean) {
        deviceDao.setTrusted(macAddress, trusted)
    }

    private suspend fun enforceGuestSchedules(
        settings: AppSettings,
        gatewayIp: String,
        rootStatus: RootStatus
    ) {
        if (!settings.guestModeEnabled) return
        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val guests = deviceDao.getAllDevicesOnce().filter { it.isGuest && !it.isRouter && !it.isSelf }

        guests.forEach { guest ->
            val start = guest.guestAllowedStartHour ?: settings.guestStartHour
            val end = guest.guestAllowedEndHour ?: settings.guestEndHour
            val isInsideWindow = if (start <= end) {
                currentHour in start until end
            } else {
                // Overnight window e.g., 22:00 -> 07:00
                currentHour >= start || currentHour < end
            }
            val shouldBlock = isInsideWindow
            if (shouldBlock != guest.isBlocked) {
                setDeviceBlocked(guest.macAddress, shouldBlock, gatewayIp, rootStatus)
            }
        }
    }
}
