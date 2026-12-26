package com.hanna.netguard.ui.viewmodel

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hanna.netguard.HannaApplication
import com.hanna.netguard.data.local.entity.ConnectionLogEntity
import com.hanna.netguard.data.local.entity.DeviceEntity
import com.hanna.netguard.data.local.entity.TrafficSampleEntity
import com.hanna.netguard.data.model.AppSettings
import com.hanna.netguard.data.model.DeviceType
import com.hanna.netguard.data.model.RootStatus
import com.hanna.netguard.data.model.RouterInfo
import com.hanna.netguard.worker.NetworkScanWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DeviceFilter {
    ALL, ONLINE, BLOCKED, GUESTS, UNKNOWN
}

data class HomeUiState(
    val devices: List<DeviceEntity> = emptyList(),
    val filteredDevices: List<DeviceEntity> = emptyList(),
    val routerInfo: RouterInfo = RouterInfo(),
    val rootStatus: RootStatus = RootStatus.CHECKING,
    val settings: AppSettings = AppSettings(),
    val isScanning: Boolean = false,
    val scanProgress: Float = 0f,
    val isProbingUpnp: Boolean = false,
    val searchQuery: String = "",
    val activeFilter: DeviceFilter = DeviceFilter.ALL
) {
    val onlineCount: Int get() = devices.count { it.isOnline }
    val blockedCount: Int get() = devices.count { it.isBlocked }
    val guestCount: Int get() = devices.count { it.isGuest }
}

class HannaViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as HannaApplication).repository

    private val _rootStatus = MutableStateFlow(RootStatus.CHECKING)
    private val _routerInfo = MutableStateFlow(RouterInfo())
    private val _isScanning = MutableStateFlow(false)
    private val _scanProgress = MutableStateFlow(0f)
    private val _isProbingUpnp = MutableStateFlow(false)
    private val _searchQuery = MutableStateFlow("")
    private val _activeFilter = MutableStateFlow(DeviceFilter.ALL)

    private val _snackbarEvents = MutableSharedFlow<String>()
    val snackbarEvents = _snackbarEvents.asSharedFlow()

    val settingsFlow: StateFlow<AppSettings> = repo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val uiState: StateFlow<HomeUiState> = combine(
        repo.devicesFlow,
        _routerInfo,
        _rootStatus,
        settingsFlow,
        combine(_isScanning, _scanProgress, _isProbingUpnp, _searchQuery, _activeFilter) { a, b, c, d, e ->
            ScanFilterBundle(a, b, c, d, e)
        }
    ) { devices, router, root, settings, bundle ->
        val filtered = devices.filter { dev ->
            val matchesFilter = when (bundle.filter) {
                DeviceFilter.ALL -> true
                DeviceFilter.ONLINE -> dev.isOnline
                DeviceFilter.BLOCKED -> dev.isBlocked
                DeviceFilter.GUESTS -> dev.isGuest
                DeviceFilter.UNKNOWN -> !dev.isTrusted && !dev.isRouter && !dev.isSelf
            }
            val q = bundle.query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                dev.displayName.lowercase().contains(q) ||
                dev.ipAddress.contains(q) ||
                dev.macAddress.lowercase().contains(q) ||
                dev.vendor.lowercase().contains(q)
            matchesFilter && matchesQuery
        }

        HomeUiState(
            devices = devices,
            filteredDevices = filtered,
            routerInfo = router.copy(connectedCount = devices.count { it.isOnline }),
            rootStatus = root,
            settings = settings,
            isScanning = bundle.scanning,
            scanProgress = bundle.progress,
            isProbingUpnp = bundle.probingUpnp,
            searchQuery = bundle.query,
            activeFilter = bundle.filter
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    private data class ScanFilterBundle(
        val scanning: Boolean,
        val progress: Float,
        val probingUpnp: Boolean,
        val query: String,
        val filter: DeviceFilter
    )

    init {
        viewModelScope.launch {
            _rootStatus.value = repo.detectRoot()
            _routerInfo.value = repo.getRouterInfo(includeUpnpProbe = false)
        }
    }

    fun observeDevice(mac: String): Flow<DeviceEntity?> = repo.observeDevice(mac)
    fun observeLogs(mac: String): Flow<List<ConnectionLogEntity>> = repo.observeLogsForDevice(mac)
    fun observeTraffic(mac: String): Flow<List<TrafficSampleEntity>> = repo.observeTrafficForDevice(mac)

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: DeviceFilter) {
        _activeFilter.value = filter
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            repo.preferences.setOnboardingCompleted(true)
            triggerScan()
        }
    }

    fun triggerScan() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            _scanProgress.value = 0f
            try {
                val summary = repo.runFullScan(
                    rootStatus = _rootStatus.value,
                    notifyUnknown = true,
                    onProgress = { _scanProgress.value = it }
                )
                _routerInfo.value = summary.routerInfo
            } catch (e: Exception) {
                _snackbarEvents.emit(e.message ?: "Scan error")
            } finally {
                _isScanning.value = false
                _scanProgress.value = 1f
            }
        }
    }

    fun refreshRouterAndProbeUpnp() {
        if (_isProbingUpnp.value) return
        viewModelScope.launch {
            _isProbingUpnp.value = true
            try {
                _routerInfo.value = repo.getRouterInfo(includeUpnpProbe = true)
            } finally {
                _isProbingUpnp.value = false
            }
        }
    }

    fun toggleBlock(device: DeviceEntity) {
        viewModelScope.launch {
            val result = repo.setDeviceBlocked(
                macAddress = device.macAddress,
                blocked = !device.isBlocked,
                gatewayIp = _routerInfo.value.gatewayIp,
                rootStatus = _rootStatus.value
            )
            _snackbarEvents.emit(result.message)
        }
    }

    fun setThrottleLimit(mac: String, limitKbps: Int) {
        viewModelScope.launch {
            val result = repo.setDeviceThrottle(
                macAddress = mac,
                limitKbps = limitKbps,
                gatewayIp = _routerInfo.value.gatewayIp,
                rootStatus = _rootStatus.value
            )
            _snackbarEvents.emit(result.message)
        }
    }

    fun updateDeviceIdentity(mac: String, alias: String, type: DeviceType) {
        viewModelScope.launch {
            repo.updateDeviceIdentity(mac, alias, type)
        }
    }

    fun setGuestPolicy(mac: String, isGuest: Boolean, startHour: Int?, endHour: Int?) {
        viewModelScope.launch {
            repo.setDeviceGuestPolicy(mac, isGuest, startHour, endHour)
        }
    }

    fun setTrusted(mac: String, trusted: Boolean) {
        viewModelScope.launch {
            repo.setDeviceTrusted(mac, trusted)
        }
    }

    fun updateMaxAllowedDevices(limit: Int) {
        viewModelScope.launch { repo.preferences.setMaxAllowedDevices(limit) }
    }

    fun updateAutoBlockOverLimit(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setAutoBlockOverLimit(enabled) }
    }

    fun updateUnknownAlerts(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setUnknownDeviceAlerts(enabled) }
    }

    fun updateScanInterval(minutes: Int) {
        viewModelScope.launch {
            repo.preferences.setBackgroundScanMinutes(minutes)
            NetworkScanWorker.schedule(getApplication(), minutes)
        }
    }

    fun updateGuestMode(enabled: Boolean) {
        viewModelScope.launch { repo.preferences.setGuestModeEnabled(enabled) }
    }

    fun updateGuestWindow(startHour: Int, endHour: Int) {
        viewModelScope.launch { repo.preferences.setGuestWindow(startHour, endHour) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch {
            repo.preferences.setLanguageTag(tag)
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        }
    }

    fun recheckRoot() {
        viewModelScope.launch {
            _rootStatus.value = RootStatus.CHECKING
            val status = repo.detectRoot()
            _rootStatus.value = status
            _snackbarEvents.emit(
                if (status == RootStatus.ROOTED) "Root access confirmed" else "No root access detected"
            )
        }
    }
}
