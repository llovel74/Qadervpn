package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.TrafficStats
import android.net.VpnService
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.QaderApplication
import com.example.data.local.NetworkSampleEntity
import com.example.data.local.ServerConfigEntity
import com.example.data.local.SubscriptionEntity
import com.example.data.local.UserPreferences
import com.example.data.model.ActiveNetworkInfo
import com.example.data.model.AppLanguage
import com.example.data.model.CodmGraphicsAdvice
import com.example.data.model.ConnectionState
import com.example.data.model.DeviceHardwareInfo
import com.example.data.model.DnsPreset
import com.example.data.model.GamingProfile
import com.example.data.model.LiveTunnelMetrics
import com.example.data.model.ParsedServerConfig
import com.example.data.model.SyncSummary
import com.example.data.model.VpnProtocol
import com.example.telemetry.DeviceTelemetryManager
import com.example.telemetry.FpsTelemetry
import com.example.vpn.NetworkProber
import com.example.vpn.QaderVpnService
import com.example.work.SubscriptionSyncWorker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class QaderViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as QaderApplication
    private val repo = app.vpnRepository
    private val prefsRepo = app.preferencesRepository
    private val telemetry = DeviceTelemetryManager(application)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val servers: StateFlow<List<ServerConfigEntity>> = repo.serversFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val subscriptions: StateFlow<List<SubscriptionEntity>> = repo.subscriptionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val networkSamples: StateFlow<List<NetworkSampleEntity>> = repo.networkSamplesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val connectionState: StateFlow<ConnectionState> = QaderVpnService.connectionState
    val liveTunnelMetrics: StateFlow<LiveTunnelMetrics> = QaderVpnService.liveMetrics
    val fpsTelemetry: StateFlow<FpsTelemetry> = telemetry.fpsFlow

    val selectedServer: StateFlow<ServerConfigEntity?> = combine(servers, preferences) { list, pref ->
        list.firstOrNull { it.id == pref.selectedServerId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val bestGamingServer: StateFlow<ServerConfigEntity?> = servers.combine(MutableStateFlow(Unit)) { list, _ ->
        list.filter { it.isReachable != false }
            .sortedWith(
                compareBy<ServerConfigEntity> {
                    if (it.protocol == VpnProtocol.WIREGUARD.name) 0 else 1
                }.thenBy { it.pingMs ?: Int.MAX_VALUE }
                    .thenByDescending { it.stabilityScore }
            )
            .firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _isProbing = MutableStateFlow(false)
    val isProbing: StateFlow<Boolean> = _isProbing.asStateFlow()

    private val _hardwareInfo = MutableStateFlow(telemetry.readHardwareInfo())
    val hardwareInfo: StateFlow<DeviceHardwareInfo> = _hardwareInfo.asStateFlow()

    val codmGraphicsAdvice: StateFlow<CodmGraphicsAdvice> = _hardwareInfo.combine(MutableStateFlow(Unit)) { hw, _ ->
        telemetry.recommendCodmGraphics(hw)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), telemetry.recommendCodmGraphics(_hardwareInfo.value))

    private val _installedCodmPackage = MutableStateFlow(telemetry.detectInstalledCodmPackage())
    val installedCodmPackage: StateFlow<String?> = _installedCodmPackage.asStateFlow()

    private val _activeNetworkInfo = MutableStateFlow(NetworkProber.getActiveNetworkInfo(application))
    val activeNetworkInfo: StateFlow<ActiveNetworkInfo> = _activeNetworkInfo.asStateFlow()

    private val _isNetworkMonitorLoopActive = MutableStateFlow(false)
    val isNetworkMonitorLoopActive: StateFlow<Boolean> = _isNetworkMonitorLoopActive.asStateFlow()

    private val _speedDownHistory = MutableStateFlow<List<Float>>(emptyList())
    val speedDownHistory: StateFlow<List<Float>> = _speedDownHistory.asStateFlow()

    private val _speedUpHistory = MutableStateFlow<List<Float>>(emptyList())
    val speedUpHistory: StateFlow<List<Float>> = _speedUpHistory.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private var hardwareRefreshJob: Job? = null
    private var networkLoopJob: Job? = null
    private var pendingConnectServer: ServerConfigEntity? = null

    init {
        refreshDeviceSnapshot()
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showMessage(msg: String) {
        _toastMessage.value = msg
    }

    fun refreshDeviceSnapshot() {
        _hardwareInfo.value = telemetry.readHardwareInfo()
        _installedCodmPackage.value = telemetry.detectInstalledCodmPackage()
        _activeNetworkInfo.value = NetworkProber.getActiveNetworkInfo(app)
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun selectServer(server: ServerConfigEntity) {
        viewModelScope.launch { prefsRepo.setSelectedServerId(server.id) }
    }

    fun toggleFavorite(server: ServerConfigEntity) {
        viewModelScope.launch { repo.toggleFavorite(server.id, !server.isFavorite) }
    }

    fun deleteServer(server: ServerConfigEntity) {
        viewModelScope.launch {
            repo.deleteServer(server.id)
            if (preferences.value.selectedServerId == server.id) {
                prefsRepo.setSelectedServerId(null)
            }
        }
    }

    fun importParsedConfigs(configs: List<ParsedServerConfig>, onDone: (Int, Int) -> Unit) {
        viewModelScope.launch {
            val (added, updated) = repo.importParsedConfigs(configs)
            onDone(added, updated)
        }
    }

    fun addSubscription(name: String, url: String, autoSyncNow: Boolean = true, onResult: (SyncSummary?) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.addSubscription(name, url, autoUpdate = true)
            if (autoSyncNow && id > 0L) {
                val sub = SubscriptionEntity(id = id, name = name.trim(), url = url.trim())
                _isSyncing.value = true
                val summary = repo.syncSubscription(sub)
                _isSyncing.value = false
                onResult(summary)
            } else {
                onResult(null)
            }
        }
    }

    fun toggleSubscription(sub: SubscriptionEntity) {
        viewModelScope.launch { repo.toggleSubscription(sub.id, !sub.isEnabled) }
    }

    fun deleteSubscription(sub: SubscriptionEntity, deleteServers: Boolean) {
        viewModelScope.launch { repo.deleteSubscription(sub.id, deleteServers) }
    }

    fun syncSingleSubscription(sub: SubscriptionEntity, onDone: (SyncSummary) -> Unit = {}) {
        viewModelScope.launch {
            _isSyncing.value = true
            val summary = repo.syncSubscription(sub)
            _isSyncing.value = false
            onDone(summary)
        }
    }

    fun syncAllSubscriptions(onDone: (SyncSummary) -> Unit = {}) {
        viewModelScope.launch {
            _isSyncing.value = true
            val summary = repo.syncAllEnabledSubscriptions()
            if (summary.serversAdded > 0 || summary.serversUpdated > 0) {
                repo.probeAllServers()
            }
            _isSyncing.value = false
            onDone(summary)
        }
    }

    fun probeAllServers() {
        if (_isProbing.value) return
        viewModelScope.launch {
            _isProbing.value = true
            repo.probeAllServers()
            _isProbing.value = false
        }
    }

    fun probeSingleServer(server: ServerConfigEntity, onDone: ((ServerConfigEntity) -> Unit)? = null) {
        viewModelScope.launch {
            _isProbing.value = true
            val updated = repo.probeServer(server)
            repo.recordNetworkSample(
                serverId = updated.id,
                pingMs = updated.pingMs,
                jitterMs = updated.jitterMs,
                packetLossPercent = updated.packetLossPercent,
                downloadKbps = liveTunnelMetrics.value.downloadBps / 1024f,
                uploadKbps = liveTunnelMetrics.value.uploadBps / 1024f
            )
            _isProbing.value = false
            onDone?.invoke(updated)
        }
    }

    fun prepareAndConnect(
        server: ServerConfigEntity,
        launchVpnConsent: (Intent) -> Unit
    ) {
        selectServer(server)
        val prepareIntent = VpnService.prepare(app)
        if (prepareIntent != null) {
            pendingConnectServer = server
            launchVpnConsent(prepareIntent)
        } else {
            startVpnService(server)
        }
    }

    fun onVpnConsentGranted() {
        val server = pendingConnectServer ?: selectedServer.value ?: return
        pendingConnectServer = null
        startVpnService(server)
    }

    fun onVpnConsentDenied() {
        pendingConnectServer = null
    }

    private fun startVpnService(server: ServerConfigEntity) {
        val pref = preferences.value
        val activeDns = pref.customDnsIp.takeIf { it.isNotBlank() } ?: pref.dnsPreset.primaryIp
        val intent = Intent(app, QaderVpnService::class.java).apply {
            action = QaderVpnService.ACTION_CONNECT
            putExtra(QaderVpnService.EXTRA_SERVER_ID, server.id)
            putExtra(QaderVpnService.EXTRA_SERVER_NAME, server.name)
            putExtra(QaderVpnService.EXTRA_PROTOCOL, server.protocol)
            putExtra(QaderVpnService.EXTRA_HOST, server.host)
            putExtra(QaderVpnService.EXTRA_PORT, server.port)
            putExtra(QaderVpnService.EXTRA_DNS_IP, activeDns)
            putExtra(QaderVpnService.EXTRA_MTU, pref.mtu)
            putExtra(QaderVpnService.EXTRA_SPLIT_CODM, pref.splitTunnelCodm)
            putExtra(QaderVpnService.EXTRA_CODM_PACKAGE, _installedCodmPackage.value ?: pref.preferredCodmPackage)
        }
        ContextCompat.startForegroundService(app, intent)
    }

    fun disconnectVpn() {
        val intent = Intent(app, QaderVpnService::class.java).apply {
            action = QaderVpnService.ACTION_DISCONNECT
        }
        app.startService(intent)
    }

    fun setAutoSync(enabled: Boolean, intervalHours: Int) {
        viewModelScope.launch {
            prefsRepo.setAutoSync(enabled, intervalHours)
            SubscriptionSyncWorker.schedulePeriodicSync(app, enabled, intervalHours)
        }
    }

    fun setDns(preset: DnsPreset, customIp: String = "") {
        viewModelScope.launch { prefsRepo.setDns(preset, customIp) }
    }

    fun setMtu(mtu: Int) {
        viewModelScope.launch { prefsRepo.setMtu(mtu) }
    }

    fun setSplitTunnelCodm(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSplitTunnelCodm(enabled) }
    }

    fun setAutoReconnect(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoReconnect(enabled) }
    }

    fun setGamingMode(active: Boolean) {
        viewModelScope.launch { prefsRepo.setGamingModeActive(active) }
    }

    fun applyGamingProfile(profile: GamingProfile) {
        viewModelScope.launch { prefsRepo.setGamingProfile(profile) }
    }

    fun optimizeMemory(): Long {
        val freed = telemetry.optimizeMemorySafely()
        _hardwareInfo.value = telemetry.readHardwareInfo()
        return freed
    }

    fun launchCodm(): Boolean = telemetry.launchCodm(_installedCodmPackage.value)

    fun startFpsMonitoring() {
        telemetry.startFpsSampling()
        hardwareRefreshJob?.cancel()
        hardwareRefreshJob = viewModelScope.launch {
            while (isActive) {
                _hardwareInfo.value = telemetry.readHardwareInfo()
                delay(1500L)
            }
        }
    }

    fun pauseFpsMonitoring() {
        telemetry.pauseFpsSampling()
        hardwareRefreshJob?.cancel()
    }

    fun resetFpsStats() {
        telemetry.resetFpsStats()
    }

    fun toggleNetworkMonitorLoop() {
        if (_isNetworkMonitorLoopActive.value) {
            stopNetworkMonitorLoop()
        } else {
            startNetworkMonitorLoop()
        }
    }

    fun startNetworkMonitorLoop() {
        if (networkLoopJob?.isActive == true) return
        _isNetworkMonitorLoopActive.value = true
        networkLoopJob = viewModelScope.launch {
            var prevRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            var prevTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            var tick = 0
            while (isActive) {
                delay(1200L)
                val nowRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
                val nowTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
                val downKbps = ((nowRx - prevRx).coerceAtLeast(0L) / 1024f) / 1.2f
                val upKbps = ((nowTx - prevTx).coerceAtLeast(0L) / 1024f) / 1.2f
                prevRx = nowRx
                prevTx = nowTx

                _speedDownHistory.value = (_speedDownHistory.value + downKbps).takeLast(36)
                _speedUpHistory.value = (_speedUpHistory.value + upKbps).takeLast(36)
                _activeNetworkInfo.value = NetworkProber.getActiveNetworkInfo(app)

                tick++
                if (tick % 3 == 0) {
                    val srv = selectedServer.value
                    if (srv != null) {
                        val res = NetworkProber.probeEndpoint(srv.host, srv.port, attempts = 2, timeoutMs = 2000)
                        repo.recordNetworkSample(
                            serverId = srv.id,
                            pingMs = res.pingMs,
                            jitterMs = res.jitterMs,
                            packetLossPercent = res.packetLossPercent,
                            downloadKbps = downKbps,
                            uploadKbps = upKbps
                        )
                    } else {
                        repo.recordNetworkSample(null, null, null, 0, downKbps, upKbps)
                    }
                }
            }
        }
    }

    fun stopNetworkMonitorLoop() {
        _isNetworkMonitorLoopActive.value = false
        networkLoopJob?.cancel()
    }

    fun clearNetworkHistory() {
        viewModelScope.launch {
            repo.clearTelemetryHistory()
            _speedDownHistory.value = emptyList()
            _speedUpHistory.value = emptyList()
        }
    }

    fun resetPreferences() {
        viewModelScope.launch { prefsRepo.resetAll() }
    }

    override fun onCleared() {
        telemetry.pauseFpsSampling()
        hardwareRefreshJob?.cancel()
        networkLoopJob?.cancel()
        super.onCleared()
    }
}
