package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "server_configs",
    indices = [
        Index(value = ["host", "port", "protocol"], unique = true),
        Index(value = ["subscriptionId"])
    ]
)
data class ServerConfigEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val protocol: String,
    val host: String,
    val port: Int,
    val countryCode: String,
    val countryName: String,
    val sniOrSecurity: String = "",
    val encryptedPayload: String,
    val subscriptionId: Long? = null,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val packetLossPercent: Int = 100,
    val stabilityScore: Int = 0,
    val isReachable: Boolean? = null,
    val isFavorite: Boolean = false,
    val lastTestedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subscriptions",
    indices = [Index(value = ["url"], unique = true)]
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val isEnabled: Boolean = true,
    val autoUpdate: Boolean = true,
    val lastSyncedAt: Long? = null,
    val lastError: String? = null,
    val serverCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "network_samples",
    indices = [Index(value = ["timestamp"])]
)
data class NetworkSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val serverId: Long? = null,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val packetLossPercent: Int = 0,
    val downloadKbps: Float = 0f,
    val uploadKbps: Float = 0f
)
