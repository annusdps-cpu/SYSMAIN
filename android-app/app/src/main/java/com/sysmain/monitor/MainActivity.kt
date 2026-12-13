package com.sysmain.monitor

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.AppRoute
import com.sysmain.monitor.data.MainTab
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
import com.sysmain.monitor.ui.theme.MonoTextStyle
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
                Box(modifier = Modifier.fillMaxSize()) {
                    when (state.route) {
                        AppRoute.WELCOME -> WelcomeScreen(
                            onGetStarted = { viewModel.completeOnboarding() },
                            onOpenPermissions = { viewModel.navigateTo(AppRoute.PERMISSIONS) }
                        )
                        AppRoute.SETTINGS -> SettingsScreen(
                            state = state,
                            onBack = { viewModel.goBack() },
                            onOpenPermissions = { viewModel.navigateTo(AppRoute.PERMISSIONS) },
                            onSetTheme = { viewModel.setThemePreference(it) },
                            onSetTempUnit = { viewModel.setTempUnit(it) },
                            onSetNetUnit = { viewModel.setNetUnit(it) },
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
                                    SysmainHeader(
                                        activeTab = state.activeTab,
                                        telemetry = state.telemetry,
                                        speedText = viewModel.formatSpeed(state.telemetry.netDownKbps, compact = true),
                                        floatingActive = state.floatingInAppVisible || state.systemOverlayRunning,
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
                                                onRequestLocation = { viewModel.requestPermission(this@MainActivity, "location") }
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
                            cpu = state.telemetry.cpuTotal,
                            ramGb = state.telemetry.ramUsedGb,
                            netText = viewModel.formatSpeed(state.telemetry.netDownKbps, compact = true),
                            batPct = state.telemetry.batteryPct,
                            onEnableSystemOverlay = { viewModel.requestSystemOverlay(this@MainActivity) },
                            onClose = { viewModel.dismissFloatingInApp() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InAppFloatingMonitor(
    cpu: Int,
    ramGb: Double,
    netText: String,
    batPct: Int,
    onEnableSystemOverlay: () -> Unit,
    onClose: () -> Unit
) {
    var offsetX by remember { mutableFloatStateOf(24f) }
    var offsetY by remember { mutableFloatStateOf(260f) }

    Surface(
        modifier = Modifier
            .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    offsetX += dragAmount.x
                    offsetY += dragAmount.y
                }
            },
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.94f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("SYSMAIN OVERLAY", style = MonoTextStyle, color = MaterialTheme.colorScheme.primary)
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close overlay")
                }
            }
            Text(
                text = String.format(Locale.US, "CPU %d%% • RAM %.1fG • NET %s • BAT %d%%", cpu, ramGb, netText, batPct),
                style = MonoTextStyle
            )
            TextButton(onClick = onEnableSystemOverlay) {
                Text("Enable Over Other Apps")
            }
        }
    }
}
