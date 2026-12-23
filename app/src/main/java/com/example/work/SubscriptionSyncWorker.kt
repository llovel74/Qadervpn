package com.example.work

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.local.QaderDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.VpnRepository
import java.util.concurrent.TimeUnit

class SubscriptionSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val db = QaderDatabase.getInstance(applicationContext)
            val prefs = UserPreferencesRepository(applicationContext)
            val repo = VpnRepository(
                serverDao = db.serverConfigDao(),
                subscriptionDao = db.subscriptionDao(),
                networkSampleDao = db.networkSampleDao(),
                prefs = prefs
            )
            repo.syncAllEnabledSubscriptions()
            repo.probeAllServers()
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_PERIODIC_WORK = "qadervpn_daily_subscription_sync"
        private const val UNIQUE_IMMEDIATE_WORK = "qadervpn_immediate_subscription_sync"

        fun schedulePeriodicSync(context: Context, enabled: Boolean, intervalHours: Int) {
            val wm = WorkManager.getInstance(context)
            if (!enabled) {
                wm.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
                return
            }
            val safeHours = intervalHours.coerceIn(6, 72).toLong()
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<SubscriptionSyncWorker>(safeHours, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()
            wm.enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun triggerImmediateSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = OneTimeWorkRequestBuilder<SubscriptionSyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_IMMEDIATE_WORK,
                androidx.work.ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
