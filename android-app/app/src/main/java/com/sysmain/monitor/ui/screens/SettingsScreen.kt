package com.sysmain.monitor.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.FloatingPrefs
import com.sysmain.monitor.data.NetUnit
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.data.TempUnit
import com.sysmain.monitor.data.ThemePreference
import com.sysmain.monitor.ui.components.SegmentedButtonRow
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.MonoTextStyle
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: SysmainUiState,
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetNetUnit: (NetUnit) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onUpdateFloating: ((FloatingPrefs) -> FloatingPrefs) -> Unit,
    onReset: () -> Unit
) {
    val grantedCount = state.permissions.count { it.granted }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    Text("Settings", style = MaterialTheme.typography.headlineLarge)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SysmainCard {
                    Text("Display & Units", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    SettingControlRow("Theme") {
                        SegmentedButtonRow(
                            options = ThemePreference.entries.map { it.label },
                            selectedIndex = ThemePreference.entries.indexOf(state.themePreference),
                            onSelect = { onSetTheme(ThemePreference.entries[it]) }
                        )
                    }
                    SettingControlRow("Temperature") {
                        SegmentedButtonRow(
                            options = TempUnit.entries.map { it.label },
                            selectedIndex = TempUnit.entries.indexOf(state.tempUnit),
                            onSelect = { onSetTempUnit(TempUnit.entries[it]) }
                        )
                    }
                    SettingControlRow("Network Speed") {
                        SegmentedButtonRow(
                            options = NetUnit.entries.map { it.label },
                            selectedIndex = NetUnit.entries.indexOf(state.netUnit),
                            onSelect = { onSetNetUnit(NetUnit.entries[it]) }
                        )
                    }
                    SettingControlRow("Keep Screen On") {
                        Switch(checked = state.keepScreenOn, onCheckedChange = onSetKeepScreenOn)
                    }
                }

                SysmainCard {
                    Text("Floating Overlay", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    SettingControlRow("Show CPU") {
                        Switch(checked = state.floatingPrefs.showCpu, onCheckedChange = { v -> onUpdateFloating { it.copy(showCpu = v) } })
                    }
                    SettingControlRow("Show RAM") {
                        Switch(checked = state.floatingPrefs.showRam, onCheckedChange = { v -> onUpdateFloating { it.copy(showRam = v) } })
                    }
                    SettingControlRow("Show Network") {
                        Switch(checked = state.floatingPrefs.showNet, onCheckedChange = { v -> onUpdateFloating { it.copy(showNet = v) } })
                    }
                    SettingControlRow("Show Battery") {
                        Switch(checked = state.floatingPrefs.showBattery, onCheckedChange = { v -> onUpdateFloating { it.copy(showBattery = v) } })
                    }
                    SettingControlRow("Compact Pill Mode") {
                        Switch(checked = state.floatingPrefs.compactPill, onCheckedChange = { v -> onUpdateFloating { it.copy(compactPill = v) } })
                    }
                    SettingControlRow("Snap to Screen Edges") {
                        Switch(checked = state.floatingPrefs.snapToEdges, onCheckedChange = { v -> onUpdateFloating { it.copy(snapToEdges = v) } })
                    }
                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Overlay Opacity", style = MaterialTheme.typography.bodyMedium)
                            Text("${state.floatingPrefs.opacity}%", style = MonoTextStyle)
                        }
                        Slider(
                            value = state.floatingPrefs.opacity.toFloat(),
                            onValueChange = { v -> onUpdateFloating { it.copy(opacity = v.roundToInt()) } },
                            valueRange = 45f..100f
                        )
                    }
                }

                SysmainCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPermissions),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Android Permissions", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "$grantedCount / ${state.permissions.size} granted",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null)
                    }
                }

                SysmainCard {
                    Text(
                        text = "SYSMAIN Native Android • ${state.telemetry.deviceInfo.osLabel}",
                        style = MonoTextStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Reset Preferences")
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingControlRow(label: String, control: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        control()
    }
}
