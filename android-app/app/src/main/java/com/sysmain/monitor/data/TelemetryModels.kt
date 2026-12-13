package com.sysmain.monitor.data

enum class MainTab(val title: String) {
    SUMMARY("Summary"),
    PROCESSES("Processes"),
    STORAGE("Storage"),
    BATTERY("Battery"),
    NETWORK("Network"),
    DEVICE_INFO("Device Info")
}

enum class AppRoute {
    WELCOME,
    DASHBOARD,
    SETTINGS,
    PERMISSIONS
}

enum class ThemePreference(val label: String) {
    AUTO("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class TempUnit(val label: String) {
    C("°C"),
    F("°F")
}

enum class NetUnit(val label: String) {
    KBPS("KB/s"),
    MBPS("Mbps")
}

enum class TimeWindow1m(val label: String, val points: Int) {
    S15("15s", 15),
    S30("30s", 30),
    M1("1m", 60)
}

enum class BatteryWindow(val label: String, val maxPoints: Int) {
    H6("6h", 24),
    H12("12h", 48),
    H24("24h", 96),
    W1("1w", 168)
}

data class PermissionItem(
    val id: String,
    val title: String,
    val description: String,
    val isElevated: Boolean,
    val granted: Boolean
)

data class ProcessItem(
    val id: String,
    val name: String,
    val packageName: String,
    val uid: Int,
    val isSystem: Boolean,
    val ramMb: Int,
    val statusLabel: String,
    val isActive: Boolean,
    val uptime: String,
    val version: String,
    val canForceStop: Boolean,
    val isSelf: Boolean
)

data class LargeFileItem(
    val path: String,
    val name: String,
    val sizeBytes: Long,
    val sizeLabel: String,
    val checked: Boolean = false
)

data class StorageAppItem(
    val name: String,
    val packageName: String,
    val totalBytes: Long,
    val appSize: String,
    val userData: String,
    val cache: String,
    val total: String
)

data class FloatingPrefs(
    val showCpu: Boolean = true,
    val showRam: Boolean = true,
    val showNet: Boolean = true,
    val showBattery: Boolean = true,
    val opacity: Int = 88,
    val compactPill: Boolean = false,
    val snapToEdges: Boolean = true
)

data class DeviceInfoSnapshot(
    val model: String = "",
    val manufacturer: String = "",
    val osLabel: String = "",
    val architecture: String = "",
    val logicalCores: Int = 0,
    val screenResolution: String = "",
    val densityDpi: Int = 0,
    val refreshRateHz: Int = 60,
    val uptimeText: String = "0s",
    val kernelVersion: String? = null,
    val buildId: String? = null,
    val securityPatch: String? = null,
    val selinuxStatus: String? = null,
    val socName: String? = null
)

data class TelemetrySnapshot(
    val selfRamMb: Double = 0.0,
    val cpuTotal: Int = 0,
    val cpuTempC: Double? = null,
    val logicalCores: Int = 0,
    val coreFreqsMhz: List<Int> = emptyList(),
    val coreLoadsPct: List<Int> = emptyList(),

    val ramTotalGb: Double = 0.0,
    val ramUsedGb: Double = 0.0,
    val ramPct: Int = 0,
    val ramCachedGb: Double = 0.0,
    val ramSwapText: String = "Normal",

    val storageTotalGb: Double = 0.0,
    val storageUsedGb: Double = 0.0,
    val storageFreeGb: Double = 0.0,
    val storagePct: Int = 0,
    val storageAppsGb: Double = 0.0,
    val storageSystemGb: Double = 0.0,
    val storageMediaGb: Double = 0.0,
    val storageCacheGb: Double = 0.0,

    val batteryPct: Int = 0,
    val batteryCharging: Boolean = false,
    val batteryRemainingText: String = "Monitoring",
    val batteryMa: Long? = null,
    val batteryWatts: Double? = null,
    val batteryTempC: Double? = null,
    val batteryVoltageV: Double? = null,
    val batteryHealthPct: Int? = null,
    val batteryDesignMah: Int? = null,

    val netOnline: Boolean = false,
    val netTypeLabel: String = "Offline",
    val netDownKbps: Long = 0L,
    val netUpKbps: Long = 0L,
    val netLatencyMs: Int? = null,
    val wifiSsid: String? = null,
    val wifiLinkMbps: Int? = null,
    val wifiRssiDbm: Int? = null,
    val localIp: String? = null,
    val gatewayIp: String? = null,
    val dnsServers: String? = null,

    val cpuHistory: List<Float> = emptyList(),
    val ramHistory: List<Float> = emptyList(),
    val batteryHistory: List<Float> = emptyList(),
    val netDownHistory: List<Float> = emptyList(),
    val netUpHistory: List<Float> = emptyList(),

    val deviceInfo: DeviceInfoSnapshot = DeviceInfoSnapshot()
)

enum class OperationMode(val label: String) {
    NATIVE("Native"),
    SHIZUKU_FULL("Shizuku full")
}

data class SysmainUiState(
    val route: AppRoute = AppRoute.WELCOME,
    val activeTab: MainTab = MainTab.SUMMARY,
    val themePreference: ThemePreference = ThemePreference.AUTO,
    val tempUnit: TempUnit = TempUnit.C,
    val netUnit: NetUnit = NetUnit.KBPS,
    val operationMode: OperationMode = OperationMode.NATIVE,
    val keepScreenOn: Boolean = false,
    val floatingInAppVisible: Boolean = false,
    val systemOverlayRunning: Boolean = false,
    val floatingPrefs: FloatingPrefs = FloatingPrefs(),
    val permissions: List<PermissionItem> = emptyList(),
    val processes: List<ProcessItem> = emptyList(),
    val storageApps: List<StorageAppItem> = emptyList(),
    val largeFiles: List<LargeFileItem> = emptyList(),
    val cacheClearedNotice: Boolean = false,
    val telemetry: TelemetrySnapshot = TelemetrySnapshot()
)
