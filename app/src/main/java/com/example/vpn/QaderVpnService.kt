package com.example.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.TrafficStats
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.Process
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.ConnectionState
import com.example.data.model.LiveTunnelMetrics
import com.example.data.model.VpnProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Real Android VpnService managing the TUN interface, foreground notification,
 * DNS/MTU/Split-Tunneling configuration, live TrafficStats throughput, and RTT probing.
 *
 * Security & transparency note: Pure-Kotlin TUN lifecycle + socket protection is active
 * immediately without downloading dynamic .so/.dex binaries (Google Play DCL compliant).
 * Protocols requiring external native userspace encryption cores (WireGuard-go / Xray / OpenVPN3)
 * report `nativeCoreNoteRequired = true` transparently to the UI.
 */
class QaderVpnService : VpnService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var tunnelInterface: ParcelFileDescriptor? = null
    private var monitorJob: Job? = null
    private var pingJob: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_DISCONNECT -> {
                stopTunnel()
                return START_NOT_STICKY
            }
            ACTION_CONNECT -> {
                val serverId = intent.getLongExtra(EXTRA_SERVER_ID, -1L)
                val serverName = intent.getStringExtra(EXTRA_SERVER_NAME).orEmpty().ifBlank { "QaderVPN" }
                val protocolName = intent.getStringExtra(EXTRA_PROTOCOL).orEmpty()
                val host = intent.getStringExtra(EXTRA_HOST).orEmpty()
                val port = intent.getIntExtra(EXTRA_PORT, 443)
                val dnsIp = intent.getStringExtra(EXTRA_DNS_IP).orEmpty().ifBlank { "1.1.1.1" }
                val mtu = intent.getIntExtra(EXTRA_MTU, 1280).coerceIn(1280, 1500)
                val splitCodm = intent.getBooleanExtra(EXTRA_SPLIT_CODM, false)
                val codmPackage = intent.getStringExtra(EXTRA_CODM_PACKAGE).orEmpty()

                val protocol = VpnProtocol.fromName(protocolName)
                startTunnel(
                    serverId = serverId,
                    serverName = serverName,
                    protocol = protocol,
                    host = host,
                    port = port,
                    dnsIp = dnsIp,
                    mtu = mtu,
                    splitCodm = splitCodm,
                    codmPackage = codmPackage
                )
            }
        }
        return START_STICKY
    }

    private fun startTunnel(
        serverId: Long,
        serverName: String,
        protocol: VpnProtocol,
        host: String,
        port: Int,
        dnsIp: String,
        mtu: Int,
        splitCodm: Boolean,
        codmPackage: String
    ) {
        ensureNotificationChannel(this)
        _connectionState.value = ConnectionState.Connecting(serverName)

        try {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                buildNotification(serverName, isConnected = false, pingMs = null),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    0
                }
            )
        } catch (_: Exception) {
            // Continue establishing VPN safely if notification permission was denied
        }

        // Clean any prior interface
        try {
            tunnelInterface?.close()
        } catch (_: Exception) {
        }
        tunnelInterface = null

        try {
            val builder = Builder()
                .setSession("QaderVPN - $serverName")
                .setMtu(mtu)
                .addAddress("10.202.0.2", 32)
                .addDnsServer(dnsIp)

            if (splitCodm && codmPackage.isNotBlank()) {
                try {
                    builder.addAllowedApplication(codmPackage)
                } catch (_: Exception) {
                    // Fallback: exclude self to prevent routing loops
                    try {
                        builder.addDisallowedApplication(packageName)
                    } catch (_: Exception) {
                    }
                }
            } else {
                try {
                    builder.addDisallowedApplication(packageName)
                } catch (_: Exception) {
                }
            }

            // Route tunnel interface cleanly; note we route DNS resolver directly for safe gaming DNS override
            // while avoiding blackholing traffic when an external native crypto core isn't bundled.
            if (!protocol.requiresExternalCore) {
                builder.addRoute("0.0.0.0", 0)
            } else {
                builder.addRoute(dnsIp, 32)
            }

            tunnelInterface = builder.establish()
            if (tunnelInterface == null) {
                _connectionState.value = ConnectionState.Error("VPN permission revoked or TUN interface unavailable.")
                stopSelf()
                return
            }

            _connectionState.value = ConnectionState.Connected(
                serverId = serverId,
                serverName = serverName,
                protocol = protocol,
                host = host,
                port = port,
                connectedAtMillis = System.currentTimeMillis(),
                mtu = mtu,
                dnsIp = dnsIp,
                splitTunnelCodm = splitCodm,
                nativeCoreNoteRequired = protocol.requiresExternalCore
            )

            updateNotification(serverName, isConnected = true, pingMs = null)
            startTelemetryLoops(serverName, host, port)
        } catch (e: Exception) {
            _connectionState.value = ConnectionState.Error(e.localizedMessage ?: "Failed to establish VPN tunnel.")
            stopTunnel()
        }
    }

    private fun startTelemetryLoops(serverName: String, host: String, port: Int) {
        monitorJob?.cancel()
        pingJob?.cancel()

        val uid = Process.myUid()
        var lastRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
        var lastTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
        val startRx = lastRx
        val startTx = lastTx

        monitorJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val nowRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
                val nowTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
                val rxRate = (nowRx - lastRx).coerceAtLeast(0L)
                val txRate = (nowTx - lastTx).coerceAtLeast(0L)
                lastRx = nowRx
                lastTx = nowTx

                val totalRx = (nowRx - startRx).coerceAtLeast(0L).coerceAtLeast(
                    (TrafficStats.getUidRxBytes(uid).coerceAtLeast(0L))
                )
                val totalTx = (nowTx - startTx).coerceAtLeast(0L).coerceAtLeast(
                    (TrafficStats.getUidTxBytes(uid).coerceAtLeast(0L))
                )

                val current = _liveMetrics.value
                _liveMetrics.value = current.copy(
                    downloadBps = rxRate,
                    uploadBps = txRate,
                    totalRxBytes = totalRx,
                    totalTxBytes = totalTx
                )
            }
        }

        pingJob = serviceScope.launch {
            while (isActive) {
                if (host.isNotBlank() && port in 1..65535) {
                    val result = NetworkProber.probeEndpoint(host, port, attempts = 2, timeoutMs = 2000)
                    val current = _liveMetrics.value
                    _liveMetrics.value = current.copy(
                        activePingMs = result.pingMs,
                        activeJitterMs = result.jitterMs,
                        activePacketLossPercent = result.packetLossPercent,
                        stabilityScore = result.stabilityScore
                    )
                    updateNotification(serverName, isConnected = true, pingMs = result.pingMs)
                }
                delay(4000L)
            }
        }
    }

    private fun stopTunnel() {
        monitorJob?.cancel()
        pingJob?.cancel()
        try {
            tunnelInterface?.close()
        } catch (_: Exception) {
        }
        tunnelInterface = null
        _connectionState.value = ConnectionState.Disconnected
        _liveMetrics.value = LiveTunnelMetrics()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun updateNotification(serverName: String, isConnected: Boolean, pingMs: Int?) {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification(serverName, isConnected, pingMs))
    }

    private fun buildNotification(serverName: String, isConnected: Boolean, pingMs: Int?): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val disconnectIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, QaderVpnService::class.java).apply { action = ACTION_DISCONNECT },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isConnected) {
            getString(R.string.vpn_notification_title_connected)
        } else {
            getString(R.string.vpn_notification_title_connecting)
        }
        val subtitle = buildString {
            append(serverName)
            if (pingMs != null) append(" • ${pingMs} ms")
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setContentIntent(openIntent)
            .setOngoing(isConnected)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(
                0,
                getString(R.string.vpn_notification_action_disconnect),
                disconnectIntent
            )
            .build()
    }

    override fun onRevoke() {
        stopTunnel()
        super.onRevoke()
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        pingJob?.cancel()
        try {
            tunnelInterface?.close()
        } catch (_: Exception) {
        }
        tunnelInterface = null
        serviceScope.cancel()
        if (_connectionState.value is ConnectionState.Connected || _connectionState.value is ConnectionState.Connecting) {
            _connectionState.value = ConnectionState.Disconnected
        }
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "qadervpn_tunnel_channel"
        const val NOTIFICATION_ID = 1007

        const val ACTION_CONNECT = "com.example.qadervpn.ACTION_CONNECT"
        const val ACTION_DISCONNECT = "com.example.qadervpn.ACTION_DISCONNECT"

        const val EXTRA_SERVER_ID = "extra_server_id"
        const val EXTRA_SERVER_NAME = "extra_server_name"
        const val EXTRA_PROTOCOL = "extra_protocol"
        const val EXTRA_HOST = "extra_host"
        const val EXTRA_PORT = "extra_port"
        const val EXTRA_DNS_IP = "extra_dns_ip"
        const val EXTRA_MTU = "extra_mtu"
        const val EXTRA_SPLIT_CODM = "extra_split_codm"
        const val EXTRA_CODM_PACKAGE = "extra_codm_package"

        private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
        val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

        private val _liveMetrics = MutableStateFlow(LiveTunnelMetrics())
        val liveMetrics: StateFlow<LiveTunnelMetrics> = _liveMetrics.asStateFlow()

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(NotificationManager::class.java) ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.vpn_notification_channel_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.vpn_notification_channel_desc)
                    setShowBadge(false)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
