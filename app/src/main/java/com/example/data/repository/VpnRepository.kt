package com.example.data.repository

import com.example.data.local.NetworkSampleDao
import com.example.data.local.NetworkSampleEntity
import com.example.data.local.ServerConfigDao
import com.example.data.local.ServerConfigEntity
import com.example.data.local.SubscriptionDao
import com.example.data.local.SubscriptionEntity
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ParsedServerConfig
import com.example.data.model.SyncSummary
import com.example.data.security.CryptoManager
import com.example.vpn.ConfigParser
import com.example.vpn.FetchResult
import com.example.vpn.NetworkProber
import com.example.vpn.SubscriptionFetcher
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class VpnRepository(
    private val serverDao: ServerConfigDao,
    private val subscriptionDao: SubscriptionDao,
    private val networkSampleDao: NetworkSampleDao,
    private val prefs: UserPreferencesRepository
) {
    val serversFlow: Flow<List<ServerConfigEntity>> = serverDao.observeAllServers()
    val subscriptionsFlow: Flow<List<SubscriptionEntity>> = subscriptionDao.observeAll()
    val networkSamplesFlow: Flow<List<NetworkSampleEntity>> = networkSampleDao.observeRecentSamples(60)

    suspend fun importParsedConfigs(
        configs: List<ParsedServerConfig>,
        subscriptionId: Long? = null
    ): Pair<Int, Int> {
        var added = 0
        var updated = 0
        configs.forEach { cfg ->
            val encrypted = CryptoManager.encrypt(cfg.rawConfig)
            val existing = serverDao.findByEndpoint(cfg.host, cfg.port, cfg.protocol.name)
            if (existing == null) {
                serverDao.insertServer(
                    ServerConfigEntity(
                        name = cfg.name,
                        protocol = cfg.protocol.name,
                        host = cfg.host,
                        port = cfg.port,
                        countryCode = cfg.countryCode,
                        countryName = cfg.countryName,
                        sniOrSecurity = cfg.sniOrSecurity,
                        encryptedPayload = encrypted,
                        subscriptionId = subscriptionId
                    )
                )
                added++
            } else {
                serverDao.updateServer(
                    existing.copy(
                        name = cfg.name,
                        countryCode = cfg.countryCode,
                        countryName = cfg.countryName,
                        sniOrSecurity = cfg.sniOrSecurity,
                        encryptedPayload = encrypted,
                        subscriptionId = subscriptionId ?: existing.subscriptionId
                    )
                )
                updated++
            }
        }
        return added to updated
    }

    suspend fun toggleFavorite(id: Long, favorite: Boolean) {
        serverDao.setFavorite(id, favorite)
    }

    suspend fun deleteServer(id: Long) {
        serverDao.deleteById(id)
    }

    suspend fun addSubscription(name: String, url: String, autoUpdate: Boolean = true): Long {
        return subscriptionDao.insert(
            SubscriptionEntity(
                name = name.trim(),
                url = url.trim(),
                isEnabled = true,
                autoUpdate = autoUpdate
            )
        )
    }

    suspend fun toggleSubscription(id: Long, enabled: Boolean) {
        subscriptionDao.setEnabled(id, enabled)
    }

    suspend fun deleteSubscription(id: Long, deleteServers: Boolean) {
        if (deleteServers) {
            serverDao.deleteBySubscription(id)
        }
        subscriptionDao.deleteById(id)
    }

    suspend fun syncSubscription(subscription: SubscriptionEntity): SyncSummary {
        val now = System.currentTimeMillis()
        return when (val result = SubscriptionFetcher.fetch(subscription.url)) {
            is FetchResult.Failure -> {
                subscriptionDao.updateSyncStatus(
                    id = subscription.id,
                    syncedAt = now,
                    error = result.reason,
                    count = serverDao.countBySubscription(subscription.id)
                )
                SyncSummary(1, 0, 0, 1, result.reason)
            }
            is FetchResult.Success -> {
                val parsed = ConfigParser.parseBulk(result.body, subscription.name)
                if (parsed.isEmpty()) {
                    val err = "No supported VPN configs found in feed."
                    subscriptionDao.updateSyncStatus(
                        id = subscription.id,
                        syncedAt = now,
                        error = err,
                        count = serverDao.countBySubscription(subscription.id)
                    )
                    SyncSummary(1, 0, 0, 1, err)
                } else {
                    val (added, updated) = importParsedConfigs(parsed, subscription.id)
                    val total = serverDao.countBySubscription(subscription.id)
                    subscriptionDao.updateSyncStatus(
                        id = subscription.id,
                        syncedAt = now,
                        error = null,
                        count = total
                    )
                    prefs.setLastGlobalSync(now)
                    SyncSummary(1, added, updated, 0, null)
                }
            }
        }
    }

    suspend fun syncAllEnabledSubscriptions(): SyncSummary {
        val subs = subscriptionDao.getAutoSyncEnabledOnce()
        if (subs.isEmpty()) {
            return SyncSummary(0, 0, 0, 0, null)
        }
        var totalAdded = 0
        var totalUpdated = 0
        var totalFailed = 0
        var lastError: String? = null
        subs.forEach { sub ->
            val s = syncSubscription(sub)
            totalAdded += s.serversAdded
            totalUpdated += s.serversUpdated
            totalFailed += s.failedSubscriptions
            if (s.lastError != null) lastError = s.lastError
        }
        prefs.setLastGlobalSync(System.currentTimeMillis())
        return SyncSummary(subs.size, totalAdded, totalUpdated, totalFailed, lastError)
    }

    suspend fun probeServer(server: ServerConfigEntity): ServerConfigEntity {
        val result = NetworkProber.probeEndpoint(server.host, server.port, attempts = 3, timeoutMs = 2400)
        serverDao.updateProbeMetrics(
            id = server.id,
            pingMs = result.pingMs,
            jitterMs = result.jitterMs,
            loss = result.packetLossPercent,
            stability = result.stabilityScore,
            reachable = result.isReachable,
            testedAt = result.testedAtMillis
        )
        return server.copy(
            pingMs = result.pingMs,
            jitterMs = result.jitterMs,
            packetLossPercent = result.packetLossPercent,
            stabilityScore = result.stabilityScore,
            isReachable = result.isReachable,
            lastTestedAt = result.testedAtMillis
        )
    }

    suspend fun probeAllServers(): Int = coroutineScope {
        val servers = serverDao.getAllServersOnce()
        if (servers.isEmpty()) return@coroutineScope 0
        val semaphore = Semaphore(6)
        servers.map { srv ->
            async {
                semaphore.withPermit {
                    probeServer(srv)
                }
            }
        }.awaitAll()
        prefs.setLastGlobalSync(System.currentTimeMillis())
        servers.size
    }

    suspend fun recordNetworkSample(
        serverId: Long?,
        pingMs: Int?,
        jitterMs: Int?,
        packetLossPercent: Int,
        downloadKbps: Float,
        uploadKbps: Float
    ) {
        networkSampleDao.insertSample(
            NetworkSampleEntity(
                timestamp = System.currentTimeMillis(),
                serverId = serverId,
                pingMs = pingMs,
                jitterMs = jitterMs,
                packetLossPercent = packetLossPercent,
                downloadKbps = downloadKbps,
                uploadKbps = uploadKbps
            )
        )
        // Prune older than 24 hours to keep DB tiny
        networkSampleDao.pruneOlderThan(System.currentTimeMillis() - 24L * 60L * 60L * 1000L)
    }

    suspend fun clearTelemetryHistory() {
        networkSampleDao.clearAll()
    }
}
