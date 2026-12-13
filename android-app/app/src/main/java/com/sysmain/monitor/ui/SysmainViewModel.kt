package com.sysmain.monitor.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sysmain.monitor.data.AppRoute
import com.sysmain.monitor.data.FloatingPrefs
import com.sysmain.monitor.data.MainTab
import com.sysmain.monitor.data.NetUnit
import com.sysmain.monitor.data.OperationMode
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.data.TelemetryRepository
import com.sysmain.monitor.data.TempUnit
import com.sysmain.monitor.data.ThemePreference
import com.sysmain.monitor.service.FloatingOverlayService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

class SysmainViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("sysmain_prefs", Context.MODE_PRIVATE)
    private val repository = TelemetryRepository(application)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<SysmainUiState> = _uiState.asStateFlow()

    private var previousRoute: AppRoute = AppRoute.DASHBOARD

    init {
        viewModelScope.launch {
            while (isActive) {
                val (snap, perms, procs, apps, files) = withContext(Dispatchers.IO) {
                    val s = repository.sampleSnapshot()
                    val p = repository.readPermissions()
                    val pr = repository.currentProcesses()
                    val sa = repository.currentStorageApps()
                    val lf = repository.currentLargeFiles()
                    SampleBundle(s, p, pr, sa, lf)
                }

                _uiState.update { cur ->
                    val checkedSet = cur.largeFiles.filter { it.checked }.map { it.path }.toSet()
                    val mergedFiles = files.map { it.copy(checked = checkedSet.contains(it.path)) }
                    cur.copy(
                        telemetry = snap,
                        permissions = perms,
                        processes = procs,
                        storageApps = apps,
                        largeFiles = mergedFiles
                    )
                }
                delay(1000L)
            }
        }
    }

    private data class SampleBundle(
        val snap: com.sysmain.monitor.data.TelemetrySnapshot,
        val perms: List<com.sysmain.monitor.data.PermissionItem>,
        val procs: List<com.sysmain.monitor.data.ProcessItem>,
        val apps: List<com.sysmain.monitor.data.StorageAppItem>,
        val files: List<com.sysmain.monitor.data.LargeFileItem>
    )

    private fun loadInitialState(): SysmainUiState {
        val onboarded = prefs.getBoolean("onboarded", false)
        val theme = ThemePreference.entries.getOrElse(prefs.getInt("theme", 0)) { ThemePreference.AUTO }
        val temp = TempUnit.entries.getOrElse(prefs.getInt("temp", 0)) { TempUnit.C }
        val net = NetUnit.entries.getOrElse(prefs.getInt("net", 0)) { NetUnit.KBPS }
        val opMode = OperationMode.entries.getOrElse(prefs.getInt("op_mode", 0)) { OperationMode.NATIVE }
        val keepScreen = prefs.getBoolean("keep_screen", false)
        val fp = FloatingPrefs(
            showCpu = prefs.getBoolean("fp_cpu", true),
            showRam = prefs.getBoolean("fp_ram", true),
            showNet = prefs.getBoolean("fp_net", true),
            showBattery = prefs.getBoolean("fp_bat", true),
            opacity = prefs.getInt("fp_opacity", 88),
            compactPill = prefs.getBoolean("fp_compact", false),
            snapToEdges = prefs.getBoolean("fp_snap", true)
        )
        return SysmainUiState(
            route = if (onboarded) AppRoute.DASHBOARD else AppRoute.WELCOME,
            themePreference = theme,
            tempUnit = temp,
            netUnit = net,
            operationMode = opMode,
            keepScreenOn = keepScreen,
            floatingPrefs = fp,
            permissions = repository.readPermissions()
        )
    }

    fun completeOnboarding() {
        prefs.edit().putBoolean("onboarded", true).apply()
        _uiState.update { it.copy(route = AppRoute.DASHBOARD, activeTab = MainTab.SUMMARY) }
    }

    fun navigateTo(route: AppRoute, tab: MainTab? = null) {
        previousRoute = _uiState.value.route
        _uiState.update {
            it.copy(route = route, activeTab = tab ?: it.activeTab)
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun goBack() {
        val cur = _uiState.value.route
        val next = when (cur) {
            AppRoute.PERMISSIONS -> if (previousRoute == AppRoute.WELCOME) AppRoute.WELCOME else AppRoute.SETTINGS
            AppRoute.SETTINGS -> AppRoute.DASHBOARD
            else -> AppRoute.DASHBOARD
        }
        _uiState.update { it.copy(route = next) }
    }

    fun setThemePreference(pref: ThemePreference) {
        prefs.edit().putInt("theme", pref.ordinal).apply()
        _uiState.update { it.copy(themePreference = pref) }
    }

    fun toggleTheme(currentlyDark: Boolean) {
        val next = if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
        setThemePreference(next)
    }

    fun setTempUnit(unit: TempUnit) {
        prefs.edit().putInt("temp", unit.ordinal).apply()
        _uiState.update { it.copy(tempUnit = unit) }
    }

    fun setNetUnit(unit: NetUnit) {
        prefs.edit().putInt("net", unit.ordinal).apply()
        _uiState.update { it.copy(netUnit = unit) }
    }

    fun setOperationMode(mode: OperationMode) {
        prefs.edit().putInt("op_mode", mode.ordinal).apply()
        _uiState.update { it.copy(operationMode = mode) }
    }

    fun toggleOperationMode() {
        val next = if (_uiState.value.operationMode == OperationMode.NATIVE) OperationMode.SHIZUKU_FULL else OperationMode.NATIVE
        setOperationMode(next)
    }

    fun setKeepScreenOn(enabled: Boolean) {
        prefs.edit().putBoolean("keep_screen", enabled).apply()
        _uiState.update { it.copy(keepScreenOn = enabled) }
    }

    fun toggleFloatingWindow(activity: Activity) {
        val ctx = getApplication<Application>()
        if (Settings.canDrawOverlays(ctx)) {
            val nextRunning = !_uiState.value.systemOverlayRunning
            if (nextRunning) {
                startSystemOverlay(ctx, _uiState.value.floatingPrefs)
            } else {
                ctx.stopService(Intent(ctx, FloatingOverlayService::class.java))
            }
            _uiState.update { it.copy(systemOverlayRunning = nextRunning, floatingInAppVisible = nextRunning) }
        } else {
            _uiState.update { it.copy(floatingInAppVisible = !it.floatingInAppVisible) }
        }
    }

    fun requestSystemOverlay(activity: Activity) {
        repository.requestPermission(activity, "overlay")
    }

    fun updateFloatingPrefs(transform: (FloatingPrefs) -> FloatingPrefs) {
        val updated = transform(_uiState.value.floatingPrefs)
        prefs.edit()
            .putBoolean("fp_cpu", updated.showCpu)
            .putBoolean("fp_ram", updated.showRam)
            .putBoolean("fp_net", updated.showNet)
            .putBoolean("fp_bat", updated.showBattery)
            .putInt("fp_opacity", updated.opacity)
            .putBoolean("fp_compact", updated.compactPill)
            .putBoolean("fp_snap", updated.snapToEdges)
            .apply()
        _uiState.update { it.copy(floatingPrefs = updated) }
        if (_uiState.value.systemOverlayRunning) {
            startSystemOverlay(getApplication(), updated)
        }
    }

    private fun startSystemOverlay(ctx: Context, fp: FloatingPrefs) {
        val intent = Intent(ctx, FloatingOverlayService::class.java).apply {
            putExtra("showCpu", fp.showCpu)
            putExtra("showRam", fp.showRam)
            putExtra("showNet", fp.showNet)
            putExtra("showBattery", fp.showBattery)
            putExtra("opacity", fp.opacity)
            putExtra("compactPill", fp.compactPill)
            putExtra("snapToEdges", fp.snapToEdges)
        }
        ctx.startService(intent)
    }

    fun resetPreferences() {
        val defaults = FloatingPrefs()
        prefs.edit()
            .putInt("theme", ThemePreference.AUTO.ordinal)
            .putInt("temp", TempUnit.C.ordinal)
            .putInt("net", NetUnit.KBPS.ordinal)
            .putBoolean("keep_screen", false)
            .putBoolean("fp_cpu", defaults.showCpu)
            .putBoolean("fp_ram", defaults.showRam)
            .putBoolean("fp_net", defaults.showNet)
            .putBoolean("fp_bat", defaults.showBattery)
            .putInt("fp_opacity", defaults.opacity)
            .putBoolean("fp_compact", defaults.compactPill)
            .putBoolean("fp_snap", defaults.snapToEdges)
            .apply()
        _uiState.update {
            it.copy(
                themePreference = ThemePreference.AUTO,
                tempUnit = TempUnit.C,
                netUnit = NetUnit.KBPS,
                keepScreenOn = false,
                floatingPrefs = defaults,
                cacheClearedNotice = false
            )
        }
    }

    fun requestPermission(activity: Activity, permId: String) {
        repository.requestPermission(activity, permId)
    }

    fun openAppInfo(activity: Activity, packageName: String) {
        repository.openAppInfo(activity, packageName)
    }

    fun forceStopProcess(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.forceStopBackground(packageName)
            _uiState.update { state ->
                state.copy(processes = state.processes.filterNot { it.packageName == packageName && !it.isSelf })
            }
        }
    }

    fun boostSelectedProcesses(packageNames: List<String>) {
        if (packageNames.isEmpty()) return
        val targets = packageNames.toSet()
        viewModelScope.launch(Dispatchers.IO) {
            targets.forEach { pkg -> repository.forceStopBackground(pkg) }
            _uiState.update { state ->
                state.copy(processes = state.processes.filterNot { targets.contains(it.packageName) && !it.isSelf })
            }
        }
    }

    fun clearAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.clearAppCache()
            _uiState.update { it.copy(cacheClearedNotice = true) }
        }
    }

    fun toggleLargeFileCheck(path: String) {
        _uiState.update { state ->
            state.copy(
                largeFiles = state.largeFiles.map { f ->
                    if (f.path == path) f.copy(checked = !f.checked) else f
                }
            )
        }
    }

    fun deleteCheckedLargeFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val targets = _uiState.value.largeFiles.filter { it.checked }
            targets.forEach { repository.deleteExternalFile(it.path) }
            val refreshed = repository.sampleSnapshot(forceRescan = true)
            _uiState.update { state ->
                state.copy(
                    telemetry = refreshed,
                    largeFiles = repository.currentLargeFiles()
                )
            }
        }
    }

    fun formatTemp(celsius: Double?): String {
        if (celsius == null) return "—"
        return if (_uiState.value.tempUnit == TempUnit.F) {
            String.format(Locale.US, "%.1f°F", (celsius * 9.0) / 5.0 + 32.0)
        } else {
            String.format(Locale.US, "%.1f°C", celsius)
        }
    }

    fun formatSpeed(kbps: Long, compact: Boolean = false): String {
        return if (_uiState.value.netUnit == NetUnit.MBPS) {
            val mbps = (kbps * 8.0) / 1000.0
            if (compact) String.format(Locale.US, "%.1fM", mbps)
            else String.format(Locale.US, "%.2f Mbps", mbps)
        } else {
            if (compact) "${kbps}K" else "$kbps KB/s"
        }
    }

    fun dismissFloatingInApp() {
        _uiState.update { it.copy(floatingInAppVisible = false) }
    }
}
