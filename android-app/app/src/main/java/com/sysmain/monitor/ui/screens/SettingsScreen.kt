package com.sysmain.monitor.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.FloatingPrefs
import com.sysmain.monitor.data.NetUnit
import com.sysmain.monitor.data.OperationMode
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.data.TempUnit
import com.sysmain.monitor.data.ThemePreference
import com.sysmain.monitor.ui.components.TimeframePills
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoMdStyle
import com.sysmain.monitor.ui.theme.MonoSmStyle
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    state: SysmainUiState,
    onBack: () -> Unit,
    onOpenPermissions: () -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetTempUnit: (TempUnit) -> Unit,
    onSetNetUnit: (NetUnit) -> Unit,
    onSetOperationMode: (OperationMode) -> Unit,
    onSetKeepScreenOn: (Boolean) -> Unit,
    onUpdateFloating: ((FloatingPrefs) -> FloatingPrefs) -> Unit,
    onReset: () -> Unit
) {
    val semantic = LocalSysmainColors.current
    val grantedCount = state.permissions.count { it.granted }
    val activeMetricsCount = listOf(
        state.floatingPrefs.showCpu,
        state.floatingPrefs.showRam,
        state.floatingPrefs.showNet,
        state.floatingPrefs.showBattery
    ).count { it }
    var metricsOpen by rememberSaveable { mutableStateOf(false) }
    var resetDone by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Contextual Settings Header
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to SYSMAIN")
                            }
                            Text("Settings", style = MaterialTheme.typography.headlineLarge)
                        }
                        Surface(color = semantic.primaryTint, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "v2.4.0 • API 37",
                                style = MonoSmStyle,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // App Identity & Service Status Card
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.QueryStats, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimary)
                                }
                            }
                            Column {
                                Text("SYSMAIN Telemetry", style = MaterialTheme.typography.titleMedium)
                                Text("Native Android • Live", style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Surface(color = semantic.successContainer, shape = RoundedCornerShape(999.dp)) {
                            Text(
                                text = "Healthy",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.onSuccessContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                // Section 1: Theme
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Appearance", style = MaterialTheme.typography.titleMedium)
                                Text("Follow system or lock mode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TimeframePills(
                                options = ThemePreference.entries.map { it.label },
                                selectedIndex = ThemePreference.entries.indexOf(state.themePreference),
                                onSelect = { onSetTheme(ThemePreference.entries[it]) }
                            )
                        }
                    }
                }

                // Section 2: Units & Display
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Units & Display", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Temperature Unit", style = MaterialTheme.typography.titleMedium)
                                    Text("SoC & battery thermal readouts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TimeframePills(
                                    options = TempUnit.entries.map { it.label },
                                    selectedIndex = TempUnit.entries.indexOf(state.tempUnit),
                                    onSelect = { onSetTempUnit(TempUnit.entries[it]) }
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Throughput Unit", style = MaterialTheme.typography.titleMedium)
                                    Text("Bytes vs. bits per second", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                TimeframePills(
                                    options = NetUnit.entries.map { it.label },
                                    selectedIndex = NetUnit.entries.indexOf(state.netUnit),
                                    onSelect = { onSetNetUnit(NetUnit.entries[it]) }
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Keep Screen On", style = MaterialTheme.typography.titleMedium)
                                    Text("Prevent sleep while monitoring", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(checked = state.keepScreenOn, onCheckedChange = onSetKeepScreenOn)
                            }
                        }
                    }
                }

                // Section 3: Floating Window
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Floating Window", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column {
                            val chevronRot by animateFloatAsState(if (metricsOpen) 180f else 0f, label = "metrics")
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { metricsOpen = !metricsOpen }.padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Displayed Metrics", style = MaterialTheme.typography.titleMedium)
                                    Text("Data shown in overlay box", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Surface(color = semantic.primaryTint, shape = RoundedCornerShape(999.dp)) {
                                        Text("$activeMetricsCount active", style = MonoSmStyle, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.rotate(chevronRot))
                                }
                            }
                            AnimatedVisibility(visible = metricsOpen) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MetricCheckRow("CPU Usage", state.floatingPrefs.showCpu) { v -> onUpdateFloating { it.copy(showCpu = v) } }
                                    MetricCheckRow("RAM Usage", state.floatingPrefs.showRam) { v -> onUpdateFloating { it.copy(showRam = v) } }
                                    MetricCheckRow("Network Speed", state.floatingPrefs.showNet) { v -> onUpdateFloating { it.copy(showNet = v) } }
                                    MetricCheckRow("Battery Charge / Drain", state.floatingPrefs.showBattery) { v -> onUpdateFloating { it.copy(showBattery = v) } }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Window Opacity", style = MaterialTheme.typography.titleMedium)
                                        Text("Overlay background transparency", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Surface(color = semantic.primaryTint, shape = RoundedCornerShape(999.dp)) {
                                        Text("${state.floatingPrefs.opacity}%", style = MonoMdStyle, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("20%", style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Slider(
                                        value = state.floatingPrefs.opacity.toFloat(),
                                        onValueChange = { v -> onUpdateFloating { it.copy(opacity = v.roundToInt()) } },
                                        valueRange = 20f..100f,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("100%", style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Compact Pill Mode", style = MaterialTheme.typography.titleMedium)
                                    Text("Single-line floating telemetry bar", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = state.floatingPrefs.compactPill,
                                    onCheckedChange = { v -> onUpdateFloating { it.copy(compactPill = v) } }
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Snap to Screen Edges", style = MaterialTheme.typography.titleMedium)
                                    Text("Auto-dock when released after drag", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Switch(
                                    checked = state.floatingPrefs.snapToEdges,
                                    onCheckedChange = { v -> onUpdateFloating { it.copy(snapToEdges = v) } }
                                )
                            }
                        }
                    }
                }

                // Section 4: Permissions
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Permissions", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable(onClick = onOpenPermissions)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Surface(color = semantic.primaryTint, shape = RoundedCornerShape(12.dp), modifier = Modifier.size(40.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Column {
                                    Text("App Permissions", style = MaterialTheme.typography.titleMedium)
                                    Text("Overlay, Usage, Files & Root", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Surface(color = semantic.successContainer, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "$grantedCount / ${state.permissions.size}",
                                        style = MonoSmStyle,
                                        color = semantic.onSuccessContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                // Section 5: Operation Mode
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("App Operation Mode", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 4.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Operation Mode", style = MaterialTheme.typography.titleMedium)
                                Text("Telemetry & process control backend", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TimeframePills(
                                options = OperationMode.entries.map { it.label },
                                selectedIndex = OperationMode.entries.indexOf(state.operationMode),
                                onSelect = { onSetOperationMode(OperationMode.entries[it]) }
                            )
                        }
                    }
                }

                // Reset Button
                Button(
                    onClick = {
                        onReset()
                        resetDone = true
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (resetDone) "Preferences Reset" else "Reset Preferences & Clear Logs",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCheckRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth().clickable { onToggle(!checked) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Checkbox(checked = checked, onCheckedChange = onToggle)
        }
    }
}
