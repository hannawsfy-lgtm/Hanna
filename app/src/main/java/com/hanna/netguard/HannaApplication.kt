package com.hanna.netguard

import android.app.Application
import com.hanna.netguard.data.repository.NetworkRepository
import com.hanna.netguard.worker.NetworkScanWorker
import com.hanna.netguard.worker.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HannaApplication : Application() {

    lateinit var repository: NetworkRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        repository = NetworkRepository(this)
        NotificationHelper.ensureChannels(this)

        appScope.launch {
            val settings = repository.settingsFlow.first()
            NetworkScanWorker.schedule(this@HannaApplication, settings.backgroundScanMinutes)
        }
    }
}
