package com.sysmain.monitor.data

import android.Manifest
import android.app.Activity
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.NotificationManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.RouteInfo
import android.net.TrafficStats
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.os.storage.StorageManager
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.File
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class TelemetryRepository(private val context: Context) {
    private var lastRxBytes: Long = -1L
    private var lastTxBytes: Long = -1L
    private var lastNetSampleMs: Long = 0L

    private var prevTotalCpu: Long = -1L
    private var prevIdleCpu: Long = -1L

    private var lastLatencyMs: Int? = null
    private var lastLatencyProbeMs: Long = 0L

    private var lastAppScanMs: Long = 0L
    private var lastUsageScanState: Boolean = false
    private var cachedProcesses: List<ProcessItem> = emptyList()
    private var cachedStorageApps: List<StorageAppItem> = emptyList()
    private var cachedAppsTotalGb: Double = 0.0
    private var cachedAppsCacheGb: Double = 0.0

    private var lastFileScanMs: Long = 0L
    private var lastAllFilesState: Boolean = false
    private var cachedLargeFiles: List<LargeFileItem> = emptyList()
    private var cachedMediaGb: Double = 0.0

    private val cpuHistory = ArrayDeque<Float>(64)
    private val ramHistory = ArrayDeque<Float>(64)
    private val batteryHistory = ArrayDeque<Float>(180)
    private val netDownHistory = ArrayDeque<Float>(64)
    private val netUpHistory = ArrayDeque<Float>(64)

    fun readPermissions(): List<PermissionItem> {
        val notif = hasNotificationsGranted()
        val a11y = hasAccessibilityEnabled()
        val usage = hasUsageAccess()
        val overlay = Settings.canDrawOverlays(context)
        val allFiles = hasAllFilesAccess()
        val location = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val root = hasRootBinary()

        return listOf(
            PermissionItem(
                id = "notifications",
                title = "Notifications",
                description = "Persistent status & thermal alerts",
                isElevated = false,
                granted = notif
            ),
            PermissionItem(
                id = "accessibility",
                title = "Accessibility",
                description = "Detect active foreground app window",
                isElevated = false,
                granted = a11y
            ),
            PermissionItem(
                id = "usage-access",
                title = "Usage Access",
                description = "Per-app CPU, data & storage cache stats",
                isElevated = false,
                granted = usage
            ),
            PermissionItem(
                id = "overlay",
                title = "Draw Over Other Apps",
                description = "System-wide floating hardware monitor",
                isElevated = false,
                granted = overlay
            ),
            PermissionItem(
                id = "all-files",
                title = "All Files Access",
                description = "Scan /storage/emulated/0 for large files",
                isElevated = false,
                granted = allFiles
            ),
            PermissionItem(
                id = "location",
                title = "Wi-Fi & Location",
                description = "Read live Wi-Fi SSID on Android 10+",
                isElevated = false,
                granted = location
            ),
            PermissionItem(
                id = "root",
                title = "Root Access",
                description = "Optional su detection for kernel telemetry",
                isElevated = true,
                granted = root
            )
        )
    }

    fun requestPermission(activity: Activity, permId: String) {
        val pkg = context.packageName
        runCatching {
            when (permId) {
                "all-files" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        runCatching {
                            activity.startActivity(
                                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$pkg"))
                            )
                        }.onFailure {
                            activity.startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                        }
                    } else {
                        activity.requestPermissions(
                            arrayOf(
                                Manifest.permission.READ_EXTERNAL_STORAGE,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE
                            ),
                            1001
                        )
                    }
                }
                "usage-access" -> {
                    runCatching {
                        activity.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:$pkg"))
                        )
                    }.onFailure {
                        activity.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }
                }
                "overlay" -> {
                    activity.startActivity(
                        Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$pkg"))
                    )
                }
                "notifications" -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1002)
                    } else {
                        activity.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, pkg)
                        )
                    }
                }
                "accessibility" -> {
                    activity.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }
                "location" -> {
                    if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        activity.requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1003)
                    } else {
                        openAppInfo(activity, pkg)
                    }
                }
                else -> openAppInfo(activity, pkg)
            }
        }
    }

    fun openAppInfo(activity: Activity, packageName: String) {
        runCatching {
            activity.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            )
        }
    }

    fun forceStopBackground(packageName: String): Boolean {
        return runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
            am.killBackgroundProcesses(packageName)
            true
        }.getOrDefault(false)
    }

    fun clearAppCache(): Boolean {
        return runCatching {
            deleteChildren(context.cacheDir)
            deleteChildren(context.codeCacheDir)
            lastAppScanMs = 0L
            true
        }.getOrDefault(false)
    }

    fun deleteExternalFile(path: String): Boolean {
        if (!hasAllFilesAccess()) return false
        return runCatching {
            val rootPath = Environment.getExternalStorageDirectory().canonicalPath
            val target = File(path)
            val canonical = target.canonicalPath
            if (!canonical.startsWith(rootPath)) return false
            val ok = target.exists() && target.isFile && target.delete()
            if (ok) {
                lastFileScanMs = 0L
                cachedLargeFiles = cachedLargeFiles.filterNot { it.path == path }
            }
            ok
        }.getOrDefault(false)
    }

    fun sampleSnapshot(forceRescan: Boolean = false): TelemetrySnapshot {
        val usageGranted = hasUsageAccess()
        val allFilesGranted = hasAllFilesAccess()

        if (forceRescan) {
            lastAppScanMs = 0L
            lastFileScanMs = 0L
        }

        refreshAppListsIfNeeded(usageGranted)
        refreshLargeFilesIfNeeded(allFilesGranted)

        val cores = max(1, Runtime.getRuntime().availableProcessors())
        val freqs = ArrayList<Int>(cores)
        val freqLoads = ArrayList<Int>(cores)
        var sumLoad = 0.0
        var loadCount = 0

        for (i in 0 until cores) {
            val cur = readIntFile("/sys/devices/system/cpu/cpu$i/cpufreq/scaling_cur_freq")
            val minF = readIntFile("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_min_freq")
            val maxF = readIntFile("/sys/devices/system/cpu/cpu$i/cpufreq/cpuinfo_max_freq")
            if (cur > 0) {
                freqs.add(cur / 1000)
                val pct = when {
                    maxF > minF && minF > 0 -> (((cur - minF) * 100.0) / (maxF - minF)).roundToInt().coerceIn(5, 100)
                    maxF > 0 -> ((cur * 100.0) / maxF).roundToInt().coerceIn(5, 100)
                    else -> 30
                }
                freqLoads.add(pct)
                sumLoad += pct
                loadCount++
            } else {
                freqs.add(0)
                freqLoads.add(0)
            }
        }

        val procStatCpu = readProcStatCpuPct()
        val cpuTotal = procStatCpu ?: if (loadCount > 0) (sumLoad / loadCount).roundToInt() else 0
        val cpuTempC = readCpuThermalTemp()

        val mi = ActivityManager.MemoryInfo()
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        am?.getMemoryInfo(mi)
        val ramTotalGb = round1(mi.totalMem / GB)
        val ramAvailGb = mi.availMem / GB
        val ramUsedGb = round1(max(0.0, (mi.totalMem - mi.availMem) / GB))
        val ramPct = if (mi.totalMem > 0L) (((mi.totalMem - mi.availMem) * 100.0) / mi.totalMem).roundToInt().coerceIn(0, 100) else 0
        val ramCachedGb = round1(ramAvailGb * 0.45)
        val ramSwapText = if (mi.lowMemory) "Low Memory" else "Normal"

        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)
        val selfRamMb = round1(memInfo.totalPss / 1024.0)

        val stat = StatFs(Environment.getDataDirectory().absolutePath)
        val storageTotalGb = round1(stat.totalBytes / GB)
        val storageFreeGb = round1(stat.availableBytes / GB)
        val rawUsedGb = max(0.0, (stat.totalBytes - stat.availableBytes) / GB)
        var appsGb = cachedAppsTotalGb
        var cacheGb = cachedAppsCacheGb
        var mediaGb = if (allFilesGranted) cachedMediaGb else 0.0
        val accounted = appsGb + cacheGb + mediaGb
        if (accounted > rawUsedGb && accounted > 0.0) {
            val scale = rawUsedGb / accounted
            appsGb *= scale
            cacheGb *= scale
            mediaGb *= scale
        }
        val systemGb = max(0.0, rawUsedGb - appsGb - cacheGb - mediaGb)
        val storagePct = if (stat.totalBytes > 0L) (((stat.totalBytes - stat.availableBytes) * 100.0) / stat.totalBytes).roundToInt().coerceIn(0, 100) else 0

        val bat = readBattery()
        val net = readNetwork()
        val dev = readDeviceInfo()

        appendHistory(cpuHistory, cpuTotal.toFloat(), 60)
        appendHistory(ramHistory, ramPct.toFloat(), 60)
        appendHistory(batteryHistory, bat.pct.toFloat(), 168)
        appendHistory(netDownHistory, net.downKbps.toFloat(), 60)
        appendHistory(netUpHistory, net.upKbps.toFloat(), 60)

        return TelemetrySnapshot(
            selfRamMb = selfRamMb,
            cpuTotal = cpuTotal,
            cpuTempC = cpuTempC,
            logicalCores = cores,
            coreFreqsMhz = freqs,
            coreLoadsPct = freqLoads,
            ramTotalGb = ramTotalGb,
            ramUsedGb = ramUsedGb,
            ramPct = ramPct,
            ramCachedGb = ramCachedGb,
            ramSwapText = ramSwapText,
            storageTotalGb = storageTotalGb,
            storageUsedGb = round1(rawUsedGb),
            storageFreeGb = storageFreeGb,
            storagePct = storagePct,
            storageAppsGb = round1(appsGb),
            storageSystemGb = round1(systemGb),
            storageMediaGb = round1(mediaGb),
            storageCacheGb = round1(cacheGb),
            batteryPct = bat.pct,
            batteryCharging = bat.charging,
            batteryRemainingText = bat.remainingText,
            batteryMa = bat.ma,
            batteryWatts = bat.watts,
            batteryTempC = bat.tempC,
            batteryVoltageV = bat.voltageV,
            batteryHealthPct = bat.healthPct,
            batteryDesignMah = bat.designMah,
            netOnline = net.online,
            netTypeLabel = net.typeLabel,
            netDownKbps = net.downKbps,
            netUpKbps = net.upKbps,
            netLatencyMs = net.latencyMs,
            wifiSsid = net.ssid,
            wifiLinkMbps = net.linkMbps,
            wifiRssiDbm = net.rssiDbm,
            localIp = net.localIp,
            gatewayIp = net.gatewayIp,
            dnsServers = net.dnsServers,
            cpuHistory = cpuHistory.toList(),
            ramHistory = ramHistory.toList(),
            batteryHistory = batteryHistory.toList(),
            netDownHistory = netDownHistory.toList(),
            netUpHistory = netUpHistory.toList(),
            deviceInfo = dev
        )
    }

    fun currentProcesses(): List<ProcessItem> = cachedProcesses
    fun currentStorageApps(): List<StorageAppItem> = cachedStorageApps
    fun currentLargeFiles(): List<LargeFileItem> = cachedLargeFiles

    fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun hasUsageAccess(): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    private fun hasNotificationsGranted(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm == null || nm.areNotificationsEnabled()
    }

    private fun hasAccessibilityEnabled(): Boolean {
        return runCatching {
            val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            enabled != null && enabled.contains(context.packageName)
        }.getOrDefault(false)
    }

    private fun hasRootBinary(): Boolean {
        val paths = arrayOf("/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su")
        return paths.any { File(it).exists() }
    }

    private data class BatData(
        val pct: Int,
        val charging: Boolean,
        val remainingText: String,
        val ma: Long?,
        val watts: Double?,
        val tempC: Double?,
        val voltageV: Double?,
        val healthPct: Int?,
        val designMah: Int?
    )

    private fun readBattery(): BatData {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        var pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        if (pct < 0 && intent != null) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level >= 0 && scale > 0) pct = (level * 100) / scale
        }
        pct = pct.coerceIn(0, 100)

        val rawCurrent = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW) ?: Int.MIN_VALUE
        val ma: Long? = if (rawCurrent != Int.MIN_VALUE && rawCurrent != 0) {
            val valMa = if (abs(rawCurrent) > 10000) rawCurrent / 1000.0 else rawCurrent.toDouble()
            valMa.roundToLongCompat()
        } else null

        val chargeCounter = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER) ?: -1
        val designMah: Int? = if (chargeCounter > 0 && pct > 5) {
            val est = (chargeCounter / 1000.0) / (pct / 100.0)
            if (est in 500.0..15000.0) (((est / 50.0).roundToInt()) * 50) else null
        } else null

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        var remText = if (charging) "Charging" else "Discharging"
        if (charging && bm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val remMs = bm.computeChargeTimeRemaining()
            if (remMs > 0L) {
                val mins = max(1L, remMs / 60000L)
                val h = mins / 60L
                val m = mins % 60L
                remText = if (h > 0L) "~${h}h ${m}m until full" else "~${m}m until full"
            }
        }

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1) ?: -1
        val tempC = if (tempTenths > 0) round1(tempTenths / 10.0) else null

        val mv = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageV = if (mv > 0) {
            val v = if (mv > 100) mv / 1000.0 else mv.toDouble()
            (v * 100.0).roundToInt() / 100.0
        } else null

        val watts = if (ma != null && voltageV != null) {
            round1((abs(ma) * voltageV) / 1000.0)
        } else null

        val health = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
        val healthPct = when (health) {
            BatteryManager.BATTERY_HEALTH_GOOD -> 100
            BatteryManager.BATTERY_HEALTH_OVERHEAT, BatteryManager.BATTERY_HEALTH_DEAD -> 65
            else -> null
        }

        return BatData(pct, charging, remText, ma, watts, tempC, voltageV, healthPct, designMah)
    }

    private data class NetData(
        val online: Boolean,
        val typeLabel: String,
        val downKbps: Long,
        val upKbps: Long,
        val latencyMs: Int?,
        val ssid: String?,
        val linkMbps: Int?,
        val rssiDbm: Int?,
        val localIp: String?,
        val gatewayIp: String?,
        val dnsServers: String?
    )

    private fun readNetwork(): NetData {
        val now = System.currentTimeMillis()
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        var downKbps = 0L
        var upKbps = 0L
        if (rx >= 0L && tx >= 0L && lastNetSampleMs > 0L && now > lastNetSampleMs) {
            val sec = (now - lastNetSampleMs) / 1000.0
            if (sec > 0.05) {
                downKbps = max(0.0, ((rx - lastRxBytes) / 1024.0) / sec).roundToLongCompat()
                upKbps = max(0.0, ((tx - lastTxBytes) / 1024.0) / sec).roundToLongCompat()
            }
        }
        if (rx >= 0L) lastRxBytes = rx
        if (tx >= 0L) lastTxBytes = tx
        lastNetSampleMs = now

        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val active = cm?.activeNetwork
        val caps = active?.let { cm.getNetworkCapabilities(it) }
        val online = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        val typeLabel = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        var localIp: String? = null
        var gatewayIp: String? = null
        var dnsServers: String? = null
        var firstDnsIp: String? = null

        val lp = active?.let { cm.getLinkProperties(it) }
        if (lp != null) {
            localIp = lp.linkAddresses
                .mapNotNull { it.address as? Inet4Address }
                .firstOrNull { !it.isLoopbackAddress }
                ?.hostAddress

            gatewayIp = lp.routes
                .firstOrNull { isDefaultRoute(it) && it.gateway is Inet4Address }
                ?.gateway
                ?.hostAddress

            val dnsList = lp.dnsServers.mapNotNull { it.hostAddress }
            if (dnsList.isNotEmpty()) {
                firstDnsIp = lp.dnsServers.firstOrNull { it is Inet4Address }?.hostAddress ?: dnsList.firstOrNull()
                dnsServers = dnsList.take(2).joinToString(", ")
            }
        }

        if (online && now - lastLatencyProbeMs > 5000L) {
            lastLatencyProbeMs = now
            val probeHost = firstDnsIp ?: "1.1.1.1"
            lastLatencyMs = measureTcpLatency(probeHost, 53)
        } else if (!online) {
            lastLatencyMs = null
        }

        var ssid: String? = null
        var linkMbps: Int? = null
        var rssiDbm: Int? = null
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        if (wm != null && wm.isWifiEnabled) {
            @Suppress("DEPRECATION")
            val info = wm.connectionInfo
            if (info != null) {
                if (info.rssi in -126..-1) rssiDbm = info.rssi
                if (info.linkSpeed > 0) linkMbps = info.linkSpeed
                val rawSsid = info.ssid
                if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>") {
                    ssid = rawSsid.removeSurrounding("\"")
                }
            }
        }

        return NetData(
            online = online,
            typeLabel = typeLabel,
            downKbps = downKbps,
            upKbps = upKbps,
            latencyMs = lastLatencyMs,
            ssid = ssid,
            linkMbps = linkMbps,
            rssiDbm = rssiDbm,
            localIp = localIp,
            gatewayIp = gatewayIp,
            dnsServers = dnsServers
        )
    }

    private fun isDefaultRoute(route: RouteInfo): Boolean {
        return route.isDefaultRoute
    }

    private fun measureTcpLatency(host: String, port: Int): Int? {
        return runCatching {
            val start = SystemClock.elapsedRealtime()
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 800)
            }
            (SystemClock.elapsedRealtime() - start).toInt().coerceAtLeast(1)
        }.getOrNull()
    }

    private fun readDeviceInfo(): DeviceInfoSnapshot {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm?.defaultDisplay?.getRealMetrics(dm)
        val refreshRate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.refreshRate?.roundToInt() ?: 60
        } else {
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.refreshRate?.roundToInt() ?: 60
        }

        val enforce = readStringFile("/sys/fs/selinux/enforce")?.trim()
        val selinux = when (enforce) {
            "1" -> "Enforcing"
            "0" -> "Permissive"
            else -> "Enforcing (SELinux)"
        }

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else Build.HARDWARE

        return DeviceInfoSnapshot(
            model = Build.MODEL,
            manufacturer = Build.MANUFACTURER.replaceFirstChar { it.uppercase(Locale.US) },
            osLabel = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            architecture = Build.SUPPORTED_ABIS.firstOrNull() ?: "arm64-v8a",
            logicalCores = max(1, Runtime.getRuntime().availableProcessors()),
            screenResolution = "${dm.widthPixels} × ${dm.heightPixels}",
            densityDpi = dm.densityDpi,
            refreshRateHz = refreshRate,
            uptimeText = formatDurationMs(SystemClock.elapsedRealtime()),
            kernelVersion = System.getProperty("os.version"),
            buildId = Build.DISPLAY,
            securityPatch = Build.VERSION.SECURITY_PATCH,
            selinuxStatus = selinux,
            socName = soc
        )
    }

    private fun refreshAppListsIfNeeded(usageGranted: Boolean) {
        val now = System.currentTimeMillis()
        if (usageGranted == lastUsageScanState && now - lastAppScanMs < 15000L && cachedStorageApps.isNotEmpty()) {
            return
        }
        lastUsageScanState = usageGranted
        lastAppScanMs = now

        val pm = context.packageManager
        val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
        val fgMap = HashMap<String, Long>()
        if (usageGranted) {
            runCatching {
                val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                val list = usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 86400000L, now)
                list?.forEach { us ->
                    val cur = fgMap[us.packageName] ?: 0L
                    if (us.totalTimeInForeground > cur) {
                        fgMap[us.packageName] = us.totalTimeInForeground
                    }
                }
            }
        }

        val apps = runCatching { pm.getInstalledApplications(0) }.getOrDefault(emptyList())
        val storagePairs = ArrayList<Pair<Long, StorageAppItem>>()
        val userProcPairs = ArrayList<Pair<Long, ProcessItem>>()
        val sysProcPairs = ArrayList<Pair<Long, ProcessItem>>()
        var totalAppsBytes = 0L
        var totalCacheBytes = 0L

        for (app in apps) {
            val isSystem = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isSelf = app.packageName == context.packageName

            val label = runCatching { pm.getApplicationLabel(app).toString() }.getOrDefault(app.packageName)
            val version = runCatching {
                pm.getPackageInfo(app.packageName, 0).versionName ?: "1.0"
            }.getOrDefault("1.0")

            var appBytes = 0L
            var dataBytes = 0L
            var cacheBytes = 0L
            if (!isSystem || isSelf) {
                if (usageGranted && ssm != null) {
                    runCatching {
                        val stats = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, app.packageName, Process.myUserHandle())
                        appBytes = stats.appBytes
                        dataBytes = stats.dataBytes
                        cacheBytes = stats.cacheBytes
                    }
                }
                if (appBytes == 0L && app.publicSourceDir != null) {
                    appBytes = runCatching { File(app.publicSourceDir).length() }.getOrDefault(0L)
                }

                val totalBytes = appBytes + dataBytes
                totalAppsBytes += totalBytes
                totalCacheBytes += cacheBytes

                storagePairs.add(
                    totalBytes to StorageAppItem(
                        name = label,
                        packageName = app.packageName,
                        totalBytes = totalBytes,
                        appSize = formatBytes(appBytes),
                        userData = if (usageGranted) formatBytes(max(0L, dataBytes - cacheBytes)) else "Usage Access Req.",
                        cache = if (usageGranted) formatBytes(cacheBytes) else "Usage Access Req.",
                        total = formatBytes(totalBytes)
                    )
                )
            } else if (app.publicSourceDir != null) {
                appBytes = runCatching { File(app.publicSourceDir).length() }.getOrDefault(0L)
            }

            val fgMs = fgMap[app.packageName] ?: 0L
            val uptimeStr = if (isSelf) "Active" else if (fgMs > 0L) "${max(1L, fgMs / 60000L)}m today" else "Installed"
            val approxRamMb = if (isSelf) {
                24
            } else {
                (((appBytes + dataBytes) / (1024.0 * 1024.0)) * 0.12).roundToInt().coerceIn(8, 512)
            }
            val item = ProcessItem(
                id = app.packageName,
                name = if (isSelf) "$label (Self)" else label,
                packageName = app.packageName,
                uid = app.uid,
                isSystem = isSystem,
                ramMb = approxRamMb,
                statusLabel = if (isSelf) "Active Native" else if (isSystem) "Protected" else if (fgMs > 0L) "Active" else "Idle",
                isActive = isSelf || fgMs > 0L,
                uptime = uptimeStr,
                version = version,
                canForceStop = !isSelf && !isSystem,
                isSelf = isSelf
            )
            if (isSystem) {
                if (fgMs > 0L || sysProcPairs.size < 20) {
                    sysProcPairs.add(fgMs to item)
                }
            } else {
                userProcPairs.add((if (isSelf) Long.MAX_VALUE else fgMs) to item)
            }
        }

        cachedStorageApps = storagePairs.sortedByDescending { it.first }.take(40).map { it.second }
        val topUser = userProcPairs.sortedByDescending { it.first }.take(35).map { it.second }
        val topSys = sysProcPairs.sortedByDescending { it.first }.take(20).map { it.second }
        cachedProcesses = topUser + topSys
        cachedAppsTotalGb = totalAppsBytes / GB
        cachedAppsCacheGb = totalCacheBytes / GB
    }

    private fun refreshLargeFilesIfNeeded(allFilesGranted: Boolean) {
        val now = System.currentTimeMillis()
        if (!allFilesGranted) {
            lastAllFilesState = false
            cachedLargeFiles = emptyList()
            cachedMediaGb = 0.0
            return
        }
        if (lastAllFilesState && now - lastFileScanMs < 20000L && cachedLargeFiles.isNotEmpty()) {
            return
        }
        lastAllFilesState = true
        lastFileScanMs = now

        val found = ArrayList<File>()
        val totalBytes = longArrayOf(0L)
        val visits = intArrayOf(0)
        val rootDir = Environment.getExternalStorageDirectory()
        scanDirectory(rootDir, 0, found, totalBytes, visits)

        cachedLargeFiles = found
            .sortedByDescending { it.length() }
            .take(30)
            .map { file ->
                val len = file.length()
                LargeFileItem(
                    path = file.absolutePath,
                    name = file.name,
                    sizeBytes = len,
                    sizeLabel = formatBytes(len),
                    checked = false
                )
            }
        cachedMediaGb = totalBytes[0] / GB
    }

    private fun scanDirectory(dir: File?, depth: Int, largeOut: MutableList<File>, totalBytesOut: LongArray, dirVisits: IntArray) {
        if (dir == null || !dir.exists() || !dir.isDirectory || depth > 5 || dirVisits[0] > 2000) return
        val name = dir.name
        if (depth == 1 && (name == "Android" || name.startsWith("."))) return
        dirVisits[0]++

        val children = dir.listFiles() ?: return
        for (f in children) {
            if (f.isDirectory) {
                scanDirectory(f, depth + 1, largeOut, totalBytesOut, dirVisits)
            } else if (f.isFile) {
                val len = f.length()
                totalBytesOut[0] += len
                if (len >= 20L * 1024L * 1024L) {
                    largeOut.add(f)
                }
            }
        }
    }

    private fun readProcStatCpuPct(): Int? {
        return runCatching {
            val line = File("/proc/stat").bufferedReader().use { it.readLine() } ?: return null
            if (!line.startsWith("cpu ")) return null
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 5) return null
            val user = parts[1].toLong()
            val nice = parts[2].toLong()
            val sys = parts[3].toLong()
            val idle = parts[4].toLong()
            val iowait = if (parts.size > 5) parts[5].toLong() else 0L
            val irq = if (parts.size > 6) parts[6].toLong() else 0L
            val softirq = if (parts.size > 7) parts[7].toLong() else 0L
            val total = user + nice + sys + idle + iowait + irq + softirq
            val idleAll = idle + iowait
            val pct = if (prevTotalCpu > 0L && total > prevTotalCpu) {
                val dTotal = total - prevTotalCpu
                val dIdle = idleAll - prevIdleCpu
                (((dTotal - dIdle) * 100.0) / dTotal).roundToInt().coerceIn(0, 100)
            } else null
            prevTotalCpu = total
            prevIdleCpu = idleAll
            pct
        }.getOrNull()
    }

    private fun readCpuThermalTemp(): Double? {
        for (i in 0 until 32) {
            val type = readStringFile("/sys/class/thermal/thermal_zone$i/type")?.lowercase(Locale.US) ?: continue
            if (type.contains("cpu") || type.contains("soc") || type.contains("tsens") || type.contains("ap") || type.contains("skin")) {
                val raw = readIntFile("/sys/class/thermal/thermal_zone$i/temp")
                if (raw > 0) {
                    val tempC = if (raw > 200) raw / 1000.0 else raw.toDouble()
                    if (tempC in 15.0..115.0) return round1(tempC)
                }
            }
        }
        return null
    }

    private fun appendHistory(queue: ArrayDeque<Float>, value: Float, limit: Int) {
        if (queue.size >= limit) queue.removeFirst()
        queue.addLast(value)
    }

    private fun deleteChildren(dir: File?) {
        if (dir == null || !dir.exists()) return
        dir.listFiles()?.forEach { child ->
            if (child.isDirectory) deleteChildren(child)
            child.delete()
        }
    }

    private fun readIntFile(path: String): Int {
        val text = readStringFile(path)?.trim() ?: return -1
        return text.toIntOrNull() ?: -1
    }

    private fun readStringFile(path: String): String? {
        return runCatching { File(path).bufferedReader().use { it.readLine() } }.getOrNull()
    }

    private fun formatDurationMs(ms: Long): String {
        val sec = max(0L, ms / 1000L)
        val d = sec / 86400L
        val h = (sec % 86400L) / 3600L
        val m = (sec % 3600L) / 60L
        val s = sec % 60L
        return when {
            d > 0L -> "${d}d ${h}h ${m}m"
            h > 0L -> "${h}h ${m}m ${s}s"
            m > 0L -> "${m}m ${s}s"
            else -> "${s}s"
        }
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024L * 1024L) {
            return String.format(Locale.US, "%.0f KB", bytes / 1024.0)
        }
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(Locale.US, "%.2f GB", mb / 1024.0)
        } else {
            String.format(Locale.US, "%.1f MB", mb)
        }
    }

    private fun round1(v: Double): Double = (v * 10.0).roundToInt() / 10.0

    private fun Double.roundToLongCompat(): Long = kotlin.math.round(this).toLong()

    companion object {
        private const val GB = 1024.0 * 1024.0 * 1024.0
    }
}
