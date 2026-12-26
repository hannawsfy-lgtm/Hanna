package com.hanna.netguard.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.hanna.netguard.data.repository.NetworkRepository
import java.util.concurrent.TimeUnit

/**
 * WorkManager periodic scanner that monitors the home Wi-Fi in the background,
 * emits Unknown Device Alerts, enforces Max Device limits, and updates Guest Mode schedules.
 */
class NetworkScanWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            val repo = NetworkRepository(applicationContext)
            val rootStatus = repo.detectRoot()
            repo.runFullScan(rootStatus = rootStatus, notifyUnknown = true)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "hanna_periodic_network_scan"

        fun schedule(context: Context, intervalMinutes: Int) {
            val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.UNMETERED) // Only run on Wi-Fi
                .build()

            val request = PeriodicWorkRequestBuilder<NetworkScanWorker>(
                safeMinutes,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}
