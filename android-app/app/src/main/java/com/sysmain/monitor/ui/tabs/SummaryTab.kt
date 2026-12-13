package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.MainTab
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.data.TimeWindow1m
import com.sysmain.monitor.ui.components.DualTelemetryChart
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.SegmentedButtonRow
import com.sysmain.monitor.ui.components.TelemetryLineChart
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoTextStyle
import java.util.Locale

@Composable
fun SummaryTab(
    state: SysmainUiState,
    formatTemp: (Double?) -> String,
    formatSpeed: (Long) -> String,
    onNavigateTab: (MainTab) -> Unit
) {
    val t = state.telemetry
    val semantic = LocalSysmainColors.current

    var cpuWindow by rememberSaveable { mutableStateOf(TimeWindow1m.S30) }
    var ramWindow by rememberSaveable { mutableStateOf(TimeWindow1m.S30) }
    var netWindow by rememberSaveable { mutableStateOf(TimeWindow1m.S30) }

    var cpuOpen by rememberSaveable { mutableStateOf(false) }
    var ramOpen by rememberSaveable { mutableStateOf(false) }
    var storageOpen by rememberSaveable { mutableStateOf(false) }
    var batteryOpen by rememberSaveable { mutableStateOf(false) }
    var netOpen by rememberSaveable { mutableStateOf(false) }

    val anyOpen = cpuOpen || ramOpen || storageOpen || batteryOpen || netOpen

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "System Overview",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            TextButton(onClick = {
                val target = !anyOpen
                cpuOpen = target
                ramOpen = target
                storageOpen = target
                batteryOpen = target
                netOpen = target
            }) {
                Text(if (anyOpen) "Collapse All" else "Expand All")
            }
        }

        // CPU Accordion (collapsed by default)
        ExpandableSection(
            title = "CPU",
            trailingSummary = "${t.cpuTotal}%",
            expanded = cpuOpen,
            onToggle = { cpuOpen = !cpuOpen }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Cores: ${t.logicalCores} • Temp: ${formatTemp(t.cpuTempC)}", style = MonoTextStyle)
                SegmentedButtonRow(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(cpuWindow),
                    onSelect = { cpuWindow = TimeWindow1m.entries[it] }
                )
            }
            TelemetryLineChart(
                values = t.cpuHistory.takeLast(cpuWindow.points),
                lineColor = MaterialTheme.colorScheme.primary,
                maxValue = 100f,
                unitSuffix = "%"
            )
            t.coreFreqsMhz.forEachIndexed { idx, mhz ->
                val load = t.coreLoadsPct.getOrElse(idx) { 0 }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("CPU $idx", style = MonoTextStyle, modifier = Modifier.weight(0.22f))
                    Box(
                        modifier = Modifier
                            .weight(0.48f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth((load / 100f).coerceIn(0.02f, 1f))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Text(
                        text = if (mhz > 0) "${mhz}MHz ($load%)" else "N/A",
                        style = MonoTextStyle,
                        modifier = Modifier.weight(0.30f)
                    )
                }
            }
        }

        // RAM Accordion (collapsed by default)
        ExpandableSection(
            title = "Memory",
            trailingSummary = String.format(Locale.US, "%.1f / %.1f GB (%d%%)", t.ramUsedGb, t.ramTotalGb, t.ramPct),
            expanded = ramOpen,
            onToggle = { ramOpen = !ramOpen },
            accentColor = MaterialTheme.colorScheme.secondary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("App PSS: ${t.selfRamMb} MB", style = MonoTextStyle)
                SegmentedButtonRow(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(ramWindow),
                    onSelect = { ramWindow = TimeWindow1m.entries[it] }
                )
            }
            TelemetryLineChart(
                values = t.ramHistory.takeLast(ramWindow.points),
                lineColor = MaterialTheme.colorScheme.secondary,
                maxValue = 100f,
                unitSuffix = "%"
            )
            KeyValueRow("Used / Total", String.format(Locale.US, "%.1f GB / %.1f GB", t.ramUsedGb, t.ramTotalGb))
            KeyValueRow("Available Cache Est.", String.format(Locale.US, "%.1f GB", t.ramCachedGb))
            KeyValueRow("Memory Pressure", t.ramSwapText)
        }

        // Storage Accordion (collapsed by default)
        ExpandableSection(
            title = "Storage",
            trailingSummary = "${t.storageFreeGb} GB free",
            expanded = storageOpen,
            onToggle = { storageOpen = !storageOpen },
            accentColor = MaterialTheme.colorScheme.tertiary
        ) {
            LinearProgressIndicator(
                progress = { (t.storagePct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
            )
            KeyValueRow("Used", "${t.storageUsedGb} GB of ${t.storageTotalGb} GB (${t.storagePct}%)")
            KeyValueRow("Apps & Data", "${t.storageAppsGb} GB")
            KeyValueRow("System & OS", "${t.storageSystemGb} GB")
            TextButton(onClick = { onNavigateTab(MainTab.STORAGE) }) {
                Text("Open Storage & Large Files ->")
            }
        }

        // Battery Accordion (collapsed by default)
        ExpandableSection(
            title = "Battery",
            trailingSummary = "${t.batteryPct}% • ${if (t.batteryCharging) "Charging" else "Discharging"}",
            expanded = batteryOpen,
            onToggle = { batteryOpen = !batteryOpen },
            accentColor = semantic.success
        ) {
            KeyValueRow("Status", t.batteryRemainingText)
            KeyValueRow("Temperature", formatTemp(t.batteryTempC))
            KeyValueRow("Current", t.batteryMa?.let { "$it mA" } ?: "—")
            KeyValueRow("Voltage / Power", "${t.batteryVoltageV ?: "—"} V • ${t.batteryWatts ?: "—"} W")
            TextButton(onClick = { onNavigateTab(MainTab.BATTERY) }) {
                Text("Open Battery Details ->")
            }
        }

        // Network Accordion (collapsed by default)
        ExpandableSection(
            title = "Network",
            trailingSummary = "${t.netTypeLabel} • ${formatSpeed(t.netDownKbps)}",
            expanded = netOpen,
            onToggle = { netOpen = !netOpen },
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ping: ${t.netLatencyMs?.let { "${it}ms" } ?: "—"}", style = MonoTextStyle)
                SegmentedButtonRow(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(netWindow),
                    onSelect = { netWindow = TimeWindow1m.entries[it] }
                )
            }
            DualTelemetryChart(
                downValues = t.netDownHistory.takeLast(netWindow.points),
                upValues = t.netUpHistory.takeLast(netWindow.points),
                downColor = MaterialTheme.colorScheme.primary,
                upColor = MaterialTheme.colorScheme.secondary,
                unitLabel = "KB/s"
            )
            KeyValueRow("Local IP", t.localIp ?: "Unavailable")
            KeyValueRow("Download / Upload", "${formatSpeed(t.netDownKbps)} / ${formatSpeed(t.netUpKbps)}")
        }
    }
}
