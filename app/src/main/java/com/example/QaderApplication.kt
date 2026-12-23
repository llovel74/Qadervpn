package com.example

import android.app.Application
import com.example.data.local.QaderDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.VpnRepository
import com.example.vpn.QaderVpnService
import com.example.work.SubscriptionSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class QaderApplication : Application() {
    lateinit var database: QaderDatabase
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var vpnRepository: VpnRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        database = QaderDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        vpnRepository = VpnRepository(
            serverDao = database.serverConfigDao(),
            subscriptionDao = database.subscriptionDao(),
            networkSampleDao = database.networkSampleDao(),
            prefs = preferencesRepository
        )
        QaderVpnService.ensureNotificationChannel(this)

        // Ensure periodic background sync worker matches saved user preferences
        appScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            SubscriptionSyncWorker.schedulePeriodicSync(
                context = this@QaderApplication,
                enabled = prefs.autoSyncEnabled,
                intervalHours = prefs.autoSyncIntervalHours
            )
        }
    }
}
