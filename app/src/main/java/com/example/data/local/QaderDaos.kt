package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ServerConfigDao {
    @Query("SELECT * FROM server_configs ORDER BY isFavorite DESC, CASE WHEN pingMs IS NULL THEN 1 ELSE 0 END, pingMs ASC, name ASC")
    fun observeAllServers(): Flow<List<ServerConfigEntity>>

    @Query("SELECT * FROM server_configs")
    suspend fun getAllServersOnce(): List<ServerConfigEntity>

    @Query("SELECT * FROM server_configs WHERE id = :id LIMIT 1")
    suspend fun getServerById(id: Long): ServerConfigEntity?

    @Query("SELECT * FROM server_configs WHERE host = :host AND port = :port AND protocol = :protocol LIMIT 1")
    suspend fun findByEndpoint(host: String, port: Int, protocol: String): ServerConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServer(server: ServerConfigEntity): Long

    @Update
    suspend fun updateServer(server: ServerConfigEntity)

    @Query("UPDATE server_configs SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query(
        "UPDATE server_configs SET pingMs = :pingMs, jitterMs = :jitterMs, " +
            "packetLossPercent = :loss, stabilityScore = :stability, " +
            "isReachable = :reachable, lastTestedAt = :testedAt WHERE id = :id"
    )
    suspend fun updateProbeMetrics(
        id: Long,
        pingMs: Int?,
        jitterMs: Int?,
        loss: Int,
        stability: Int,
        reachable: Boolean,
        testedAt: Long
    )

    @Query("DELETE FROM server_configs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM server_configs WHERE subscriptionId = :subscriptionId")
    suspend fun deleteBySubscription(subscriptionId: Long)

    @Query("SELECT COUNT(*) FROM server_configs WHERE subscriptionId = :subscriptionId")
    suspend fun countBySubscription(subscriptionId: Long): Int
}

@Dao
interface SubscriptionDao {
    @Query("SELECT * FROM subscriptions ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions WHERE isEnabled = 1 AND autoUpdate = 1")
    suspend fun getAutoSyncEnabledOnce(): List<SubscriptionEntity>

    @Query("SELECT * FROM subscriptions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SubscriptionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(subscription: SubscriptionEntity): Long

    @Update
    suspend fun update(subscription: SubscriptionEntity)

    @Query("UPDATE subscriptions SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE subscriptions SET lastSyncedAt = :syncedAt, lastError = :error, serverCount = :count WHERE id = :id")
    suspend fun updateSyncStatus(id: Long, syncedAt: Long, error: String?, count: Int)

    @Query("DELETE FROM subscriptions WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface NetworkSampleDao {
    @Query("SELECT * FROM network_samples ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentSamples(limit: Int = 60): Flow<List<NetworkSampleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSample(sample: NetworkSampleEntity)

    @Query("DELETE FROM network_samples WHERE timestamp < :olderThan")
    suspend fun pruneOlderThan(olderThan: Long)

    @Query("DELETE FROM network_samples")
    suspend fun clearAll()
}
