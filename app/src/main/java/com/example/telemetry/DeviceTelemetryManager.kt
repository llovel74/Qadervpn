package com.example.telemetry

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.view.Choreographer
import android.view.Display
import com.example.data.model.CodmGraphicsAdvice
import com.example.data.model.DeviceHardwareInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.RandomAccessFile
import kotlin.math.roundToInt

data class FpsTelemetry(
    val currentFps: Float = 0f,
    val averageFps: Float = 0f,
    val minFps: Float = 0f,
    val maxFps: Float = 0f,
    val history: List<Float> = emptyList(),
    val isSampling: Boolean = false
)

/**
 * Measures real FPS via Choreographer frame callbacks (standard permissionless Android API),
 * real RAM via ActivityManager.getMemoryInfo, real battery temperature via ACTION_BATTERY_CHANGED,
 * real display refresh rate via DisplayManager, and handles honest CPU utilization fallback.
 */
class DeviceTelemetryManager(private val context: Context) {

    private val _fpsFlow = MutableStateFlow(FpsTelemetry())
    val fpsFlow: StateFlow<FpsTelemetry> = _fpsFlow.asStateFlow()

    private val choreographer: Choreographer by lazy { Choreographer.getInstance() }
    private var lastFrameNs = 0L
    private var framesInWindow = 0
    private var windowStartNs = 0L
    private val fpsHistory = ArrayDeque<Float>(60)
    private var isRunning = false
    private var totalSamples = 0L
    private var sumFps = 0.0
    private var minFps = Float.MAX_VALUE
    private var maxFps = 0f

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isRunning) return
            if (windowStartNs == 0L) {
                windowStartNs = frameTimeNanos
                lastFrameNs = frameTimeNanos
                framesInWindow = 0
            } else {
                framesInWindow++
                val elapsedNs = frameTimeNanos - windowStartNs
                if (elapsedNs >= 500_000_000L) { // Every 0.5s compute real FPS
                    val fps = (framesInWindow * 1_000_000_000f / elapsedNs).coerceIn(1f, 240f)
                    val rounded = (fps * 10f).roundToInt() / 10f
                    totalSamples++
                    sumFps += rounded
                    if (rounded < minFps) minFps = rounded
                    if (rounded > maxFps) maxFps = rounded
                    if (fpsHistory.size >= 48) fpsHistory.removeFirst()
                    fpsHistory.addLast(rounded)

                    _fpsFlow.value = FpsTelemetry(
                        currentFps = rounded,
                        averageFps = ((sumFps / totalSamples) * 10.0).roundToInt() / 10f,
                        minFps = if (minFps == Float.MAX_VALUE) rounded else minFps,
                        maxFps = maxFps,
                        history = fpsHistory.toList(),
                        isSampling = true
                    )
                    windowStartNs = frameTimeNanos
                    framesInWindow = 0
                }
                lastFrameNs = frameTimeNanos
            }
            choreographer.postFrameCallback(this)
        }
    }

    fun startFpsSampling() {
        if (isRunning) return
        isRunning = true
        windowStartNs = 0L
        framesInWindow = 0
        _fpsFlow.value = _fpsFlow.value.copy(isSampling = true)
        choreographer.postFrameCallback(frameCallback)
    }

    fun pauseFpsSampling() {
        isRunning = false
        choreographer.removeFrameCallback(frameCallback)
        _fpsFlow.value = _fpsFlow.value.copy(isSampling = false)
    }

    fun resetFpsStats() {
        fpsHistory.clear()
        totalSamples = 0L
        sumFps = 0.0
        minFps = Float.MAX_VALUE
        maxFps = 0f
        _fpsFlow.value = FpsTelemetry(isSampling = isRunning)
    }

    fun readHardwareInfo(): DeviceHardwareInfo {
        val am = context.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(1L)
        val availMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(0L)
        val usedMb = (totalMb - availMb).coerceAtLeast(0L)

        val batteryIntent = try {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        } catch (_: Exception) {
            null
        }
        val rawTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempC = if (rawTemp != Int.MIN_VALUE && rawTemp > -200 && rawTemp < 1200) {
            rawTemp / 10f
        } else {
            null
        }

        val dm = context.getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshHz = (display?.refreshRate ?: 60f).roundToInt().coerceAtLeast(30)

        return DeviceHardwareInfo(
            model = Build.MODEL.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            androidVersion = Build.VERSION.RELEASE.orEmpty(),
            sdkInt = Build.VERSION.SDK_INT,
            socHardware = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Build.SOC_MODEL.takeIf { it.isNotBlank() && it != Build.UNKNOWN } ?: Build.HARDWARE
            } else {
                Build.HARDWARE
            },
            cpuCores = Runtime.getRuntime().availableProcessors(),
            supportedAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "arm64-v8a" },
            totalRamMb = totalMb,
            availableRamMb = availMb,
            usedRamMb = usedMb,
            isLowMemory = memInfo.lowMemory,
            batteryTempCelsius = tempC,
            displayRefreshRateHz = refreshHz,
            cpuUsagePercent = tryReadCpuPercent()
        )
    }

    private fun tryReadCpuPercent(): Float? {
        return try {
            RandomAccessFile("/proc/stat", "r").use { reader ->
                val firstLine = reader.readLine()?.split(Regex("\\s+")) ?: return null
                if (firstLine.size < 5) return null
                val user = firstLine[1].toLong()
                val nice = firstLine[2].toLong()
                val sys = firstLine[3].toLong()
                val idle = firstLine[4].toLong()
                val total = user + nice + sys + idle
                if (total <= 0L) null else ((total - idle).toFloat() / total.toFloat()) * 100f
            }
        } catch (_: Exception) {
            // Android 8+ SELinux restricts /proc/stat for regular apps — report null honestly
            null
        }
    }

    fun recommendCodmGraphics(info: DeviceHardwareInfo): CodmGraphicsAdvice {
        val ramGb = info.totalRamMb / 1024f
        val hz = info.displayRefreshRateHz
        return when {
            ramGb >= 7.5f && info.cpuCores >= 8 -> CodmGraphicsAdvice(
                graphicQuality = if (hz >= 90) "High / Very High" else "High",
                frameRateTarget = if (hz >= 120) "Ultra (120 FPS)" else if (hz >= 90) "Max (90 FPS)" else "Max (60 FPS)",
                tierCode = "flagship",
                antiAliasing = hz <= 60,
                realTimeShadows = false,
                noteKey = "tier_flagship"
            )
            ramGb >= 5f -> CodmGraphicsAdvice(
                graphicQuality = "Medium",
                frameRateTarget = if (hz >= 90) "Max (60–90 FPS)" else "Very High (60 FPS)",
                tierCode = "midrange",
                antiAliasing = false,
                realTimeShadows = false,
                noteKey = "tier_midrange"
            )
            else -> CodmGraphicsAdvice(
                graphicQuality = "Low",
                frameRateTarget = "High / Very High (stable)",
                tierCode = "entry",
                antiAliasing = false,
                realTimeShadows = false,
                noteKey = "tier_entry"
            )
        }
    }

    /**
     * Releases unused memory held by our app process and requests Android to trim cached background
     * packages within non-root OS permissions. Returns RAM reclaimed in MB (>= 0).
     */
    fun optimizeMemorySafely(): Long {
        val am = context.getSystemService(ActivityManager::class.java) ?: return 0L
        val before = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem
        try {
            val running = am.runningAppProcesses.orEmpty()
            running.forEach { proc ->
                if (proc.processName != context.packageName &&
                    proc.importance > ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
                ) {
                    val pkg = proc.pkgList?.firstOrNull() ?: proc.processName
                    if (pkg !in CODM_PACKAGES) {
                        am.killBackgroundProcesses(pkg)
                    }
                }
            }
        } catch (_: Exception) {
        }
        System.gc()
        val after = ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.availMem
        return ((after - before) / (1024L * 1024L)).coerceAtLeast(0L)
    }

    fun detectInstalledCodmPackage(): String? {
        val pm = context.packageManager
        return CODM_PACKAGES.firstOrNull { pkg ->
            pm.getLaunchIntentForPackage(pkg) != null
        }
    }

    fun launchCodm(preferredPackage: String? = null): Boolean {
        val pm = context.packageManager
        val target = preferredPackage?.takeIf { pm.getLaunchIntentForPackage(it) != null }
            ?: detectInstalledCodmPackage()
            ?: return false
        val intent = pm.getLaunchIntentForPackage(target) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        return true
    }

    companion object {
        val CODM_PACKAGES = listOf(
            "com.activision.callofduty.shooter",
            "com.garena.game.codm",
            "com.vng.codmvn"
        )
    }
}
