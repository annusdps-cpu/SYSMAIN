package com.sysmain.monitor

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.AppRoute
import com.sysmain.monitor.data.FloatingPrefs
import com.sysmain.monitor.data.MainTab
import com.sysmain.monitor.data.TelemetrySnapshot
import com.sysmain.monitor.ui.SysmainViewModel
import com.sysmain.monitor.ui.components.SysmainHeader
import com.sysmain.monitor.ui.screens.PermissionsScreen
import com.sysmain.monitor.ui.screens.SettingsScreen
import com.sysmain.monitor.ui.screens.WelcomeScreen
import com.sysmain.monitor.ui.tabs.BatteryTab
import com.sysmain.monitor.ui.tabs.DeviceInfoTab
import com.sysmain.monitor.ui.tabs.NetworkTab
import com.sysmain.monitor.ui.tabs.ProcessesTab
import com.sysmain.monitor.ui.tabs.StorageTab
import com.sysmain.monitor.ui.tabs.SummaryTab
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoMdStyle
import com.sysmain.monitor.ui.theme.MonoSmStyle
import com.sysmain.monitor.ui.theme.SysmainTheme
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private val viewModel: SysmainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val state by viewModel.uiState.collectAsState()

            DisposableEffect(state.keepScreenOn) {
                if (state.keepScreenOn) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                onDispose { }
            }

            BackHandler(enabled = state.route != AppRoute.DASHBOARD && state.route != AppRoute.WELCOME) {
                viewModel.goBack()
            }

            SysmainTheme(preference = state.themePreference) {
                val semantic = LocalSysmainColors.current

                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.route) {
                        AppRoute.WELCOME -> WelcomeScreen(
                            permissions = state.permissions,
                            onToggleTheme = { viewModel.toggleTheme(semantic.isDark) },
                            onRequestPermission = { viewModel.requestPermission(this@MainActivity, it) },
                            onGetStarted = { viewModel.completeOnboarding() }
                        )
                        AppRoute.SETTINGS -> SettingsScreen(
                            state = state,
                            onBack = { viewModel.goBack() },
                            onOpenPermissions = { viewModel.navigateTo(AppRoute.PERMISSIONS) },
                            onSetTheme = { viewModel.setThemePreference(it) },
                            onSetTempUnit = { viewModel.setTempUnit(it) },
                            onSetNetUnit = { viewModel.setNetUnit(it) },
                            onSetOperationMode = { viewModel.setOperationMode(it) },
                            onSetKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                            onUpdateFloating = { viewModel.updateFloatingPrefs(it) },
                            onReset = { viewModel.resetPreferences() }
                        )
                        AppRoute.PERMISSIONS -> PermissionsScreen(
                            permissions = state.permissions,
                            onBack = { viewModel.goBack() },
                            onRequestPermission = { viewModel.requestPermission(this@MainActivity, it) }
                        )
                        AppRoute.DASHBOARD -> {
                            Surface(
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.background
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .navigationBarsPadding()
                                ) {
                                    val totalKbps = state.telemetry.netDownKbps + state.telemetry.netUpKbps
                                    SysmainHeader(
                                        activeTab = state.activeTab,
                                        operationMode = state.operationMode,
                                        telemetry = state.telemetry,
                                        speedText = viewModel.formatSpeed(totalKbps, compact = true),
                                        floatingActive = state.floatingInAppVisible || state.systemOverlayRunning,
                                        onOpenWelcome = { viewModel.navigateTo(AppRoute.WELCOME) },
                                        onToggleMode = { viewModel.toggleOperationMode() },
                                        onToggleTheme = { viewModel.toggleTheme(semantic.isDark) },
                                        onSelectTab = { viewModel.selectTab(it) },
                                        onToggleFloating = { viewModel.toggleFloatingWindow(this@MainActivity) },
                                        onOpenSettings = { viewModel.navigateTo(AppRoute.SETTINGS) }
                                    )

                                    Box(modifier = Modifier.weight(1f)) {
                                        when (state.activeTab) {
                                            MainTab.SUMMARY -> SummaryTab(
                                                state = state,
                                                formatTemp = { viewModel.formatTemp(it) },
                                                formatSpeed = { viewModel.formatSpeed(it) },
                                                onNavigateTab = { viewModel.selectTab(it) }
                                            )
                                            MainTab.PROCESSES -> ProcessesTab(
                                                state = state,
                                                onForceStop = { viewModel.forceStopProcess(it) },
                                                onBoostSelected = { viewModel.boostSelectedProcesses(it) },
                                                onOpenSystemAppInfo = { viewModel.openAppInfo(this@MainActivity, it) },
                                                onRequestUsageAccess = { viewModel.requestPermission(this@MainActivity, "usage-access") }
                                            )
                                            MainTab.STORAGE -> StorageTab(
                                                state = state,
                                                onClearCache = { viewModel.clearAppCache() },
                                                onToggleFileCheck = { viewModel.toggleLargeFileCheck(it) },
                                                onDeleteCheckedFiles = { viewModel.deleteCheckedLargeFiles() },
                                                onRequestPermission = { viewModel.requestPermission(this@MainActivity, it) }
                                            )
                                            MainTab.BATTERY -> BatteryTab(
                                                state = state,
                                                formatTemp = { viewModel.formatTemp(it) }
                                            )
                                            MainTab.NETWORK -> NetworkTab(
                                                state = state,
                                                formatSpeed = { viewModel.formatSpeed(it) },
                                                onRequestLocation = { viewModel.requestPermission(this@MainActivity, "location") },
                                                onRequestUsageAccess = { viewModel.requestPermission(this@MainActivity, "usage-access") }
                                            )
                                            MainTab.DEVICE_INFO -> DeviceInfoTab(state = state)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.floatingInAppVisible && !state.systemOverlayRunning) {
                        InAppFloatingMonitor(
                            telemetry = state.telemetry,
                            prefs = state.floatingPrefs,
                            tempText = viewModel.formatTemp(state.telemetry.batteryTempC ?: state.telemetry.cpuTempC),
                            netText = viewModel.formatSpeed(state.telemetry.netDownKbps + state.telemetry.netUpKbps),
                            compactNetText = viewModel.formatSpeed(state.telemetry.netDownKbps + state.telemetry.netUpKbps, compact = true),
                            onToggleCompact = { compact ->
                                viewModel.updateFloatingPrefs { it.copy(compactPill = compact) }
                            },
                            onOpenApp = { viewModel.navigateTo(AppRoute.DASHBOARD, MainTab.SUMMARY) },
                            onEnableSystemOverlay = { viewModel.requestSystemOverlay(this@MainActivity) },
                            onClose = { viewModel.dismissFloatingInApp() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InAppFloatingMonitor(
    telemetry: TelemetrySnapshot,
    prefs: FloatingPrefs,
    tempText: String,
    netText: String,
    compactNetText: String,
    onToggleCompact: (Boolean) -> Unit,
    onOpenApp: () -> Unit,
    onEnableSystemOverlay: () -> Unit,
    onClose: () -> Unit
) {
    val semantic = LocalSysmainColors.current
    val density = LocalDensity.current
    val alpha = (prefs.opacity.coerceIn(20, 100) / 100f)

    val containerBg = if (semantic.isDark) {
        Color(0xFF0D0F14).copy(alpha = alpha)
    } else {
        Color.White.copy(alpha = alpha)
    }
    val headerBg = if (semantic.isDark) {
        Color(0xFF0D0F14).copy(alpha = (alpha * 0.6f).coerceAtMost(1f))
    } else {
        Color(0xFF0040A8).copy(alpha = 0.05f)
    }
    val rowBg = if (semantic.isDark) {
        Color(0xFF0D0F14).copy(alpha = (alpha * 0.45f).coerceAtMost(1f))
    } else {
        Color(0xFF0040A8).copy(alpha = 0.05f)
    }

    var offsetX by remember { mutableFloatStateOf(with(density) { 16.dp.toPx() }) }
    var offsetY by remember { mutableFloatStateOf(with(density) { 140.dp.toPx() }) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val winWidthDp = if (prefs.compactPill) 260.dp else 230.dp
        val winWidthPx = with(density) { winWidthDp.toPx() }
        val edgePadPx = with(density) { 12.dp.toPx() }

        Surface(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .then(
                    if (prefs.compactPill) {
                        Modifier.widthIn(min = 210.dp, max = 310.dp)
                    } else {
                        Modifier.width(230.dp)
                    }
                )
                .pointerInput(prefs.snapToEdges, prefs.compactPill, maxWidthPx) {
                    detectDragGestures(
                        onDragEnd = {
                            if (prefs.snapToEdges) {
                                val mid = maxWidthPx / 2f
                                offsetX = if (offsetX + winWidthPx / 2f < mid) {
                                    edgePadPx
                                } else {
                                    (maxWidthPx - winWidthPx - edgePadPx).coerceAtLeast(edgePadPx)
                                }
                            }
                        }
                    ) { change, dragAmount ->
                        change.consume()
                        val maxX = (maxWidthPx - winWidthPx - edgePadPx).coerceAtLeast(edgePadPx)
                        val maxY = (maxHeightPx - with(density) { 160.dp.toPx() }).coerceAtLeast(edgePadPx)
                        offsetX = (offsetX + dragAmount.x).coerceIn(edgePadPx, maxX)
                        offsetY = (offsetY + dragAmount.y).coerceIn(edgePadPx, maxY)
                    }
                },
            color = containerBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 12.dp
        ) {
            if (!prefs.compactPill) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerBg)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragIndicator,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(14.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(semantic.success)
                            )
                            Text(
                                text = "SYSMAIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable { onToggleCompact(true) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Compress,
                                    contentDescription = "Shrink to minimal bar",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenApp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInNew,
                                    contentDescription = "Open full SYSMAIN app",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onClose),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close floating window",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (prefs.showCpu) {
                            OverlayMetricRow("CPU", "${telemetry.cpuTotal}%", MaterialTheme.colorScheme.primary, rowBg)
                        }
                        if (prefs.showRam) {
                            OverlayMetricRow(
                                label = "RAM",
                                value = String.format(Locale.US, "%.1f GB", telemetry.ramUsedGb),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                rowBg = rowBg
                            )
                        }
                        if (prefs.showNet) {
                            OverlayMetricRow("NET", netText, MaterialTheme.colorScheme.secondary, rowBg)
                        }
                        OverlayMetricRow("TEMP", tempText, MaterialTheme.colorScheme.onSurface, rowBg)
                        if (prefs.showBattery) {
                            val pwrText = telemetry.batteryWatts?.let {
                                String.format(Locale.US, "%.1fW", it)
                            } ?: "${telemetry.batteryPct}%"
                            OverlayMetricRow(
                                label = if (telemetry.batteryWatts != null) "PWR" else "BAT",
                                value = pwrText,
                                valueColor = semantic.warning,
                                rowBg = rowBg
                            )
                        }

                        Surface(
                            color = semantic.primaryTint,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp)
                                .clickable(onClick = onEnableSystemOverlay)
                        ) {
                            Text(
                                text = "Enable Over Other Apps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f, fill = false),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        var hasPrev = false
                        if (prefs.showCpu) {
                            Text("${telemetry.cpuTotal}%", style = MonoSmStyle, color = MaterialTheme.colorScheme.primary)
                            hasPrev = true
                        }
                        if (prefs.showRam) {
                            if (hasPrev) Text("|", style = MonoSmStyle, color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                String.format(Locale.US, "%.0fGB", telemetry.ramUsedGb),
                                style = MonoSmStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            hasPrev = true
                        }
                        if (prefs.showNet) {
                            if (hasPrev) Text("|", style = MonoSmStyle, color = MaterialTheme.colorScheme.outlineVariant)
                            Text(compactNetText, style = MonoSmStyle, color = MaterialTheme.colorScheme.secondary)
                            hasPrev = true
                        }
                        if (hasPrev) Text("|", style = MonoSmStyle, color = MaterialTheme.colorScheme.outlineVariant)
                        Text(tempText, style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurface)
                        if (prefs.showBattery) {
                            Text("|", style = MonoSmStyle, color = MaterialTheme.colorScheme.outlineVariant)
                            val pwrText = telemetry.batteryWatts?.let {
                                String.format(Locale.US, "%.1fW", it)
                            } ?: "${telemetry.batteryPct}%"
                            Text(pwrText, style = MonoSmStyle, color = semantic.warning)
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { onToggleCompact(false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInFull,
                            contentDescription = "Expand floating window",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayMetricRow(
    label: String,
    value: String,
    valueColor: Color,
    rowBg: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(rowBg)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoMdStyle,
            color = valueColor
        )
    }
}
