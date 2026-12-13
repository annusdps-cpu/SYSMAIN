package com.sysmain.monitor.ui.tabs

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.BatteryWindow
import com.sysmain.monitor.data.MainTab
import com.sysmain.monitor.data.NetUnit
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.data.TimeWindow1m
import com.sysmain.monitor.ui.components.MetricSubCard
import com.sysmain.monitor.ui.components.SectionExpandControlsRow
import com.sysmain.monitor.ui.components.StitchDualGridChart
import com.sysmain.monitor.ui.components.StitchGridChart
import com.sysmain.monitor.ui.components.SummaryMetricAccordion
import com.sysmain.monitor.ui.components.TimeframePills
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoMdStyle
import com.sysmain.monitor.ui.theme.MonoSmStyle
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

    var cpuOpen by rememberSaveable { mutableStateOf(false) }
    var ramOpen by rememberSaveable { mutableStateOf(false) }
    var storageOpen by rememberSaveable { mutableStateOf(false) }
    var batteryOpen by rememberSaveable { mutableStateOf(false) }
    var networkOpen by rememberSaveable { mutableStateOf(false) }

    var cpuTf by rememberSaveable { mutableStateOf(TimeWindow1m.S15) }
    var ramTf by rememberSaveable { mutableStateOf(TimeWindow1m.S15) }
    var batTf by rememberSaveable { mutableStateOf(BatteryWindow.H6) }
    var netTf by rememberSaveable { mutableStateOf(TimeWindow1m.S15) }

    val allOpen = cpuOpen && ramOpen && storageOpen && batteryOpen && networkOpen
    val anyOpen = cpuOpen || ramOpen || storageOpen || batteryOpen || networkOpen

    val totalNet = t.netDownKbps + t.netUpKbps
    val cpuSubtitle = t.deviceInfo.socName?.takeIf { it.isNotBlank() }
        ?: "${t.logicalCores} LOGICAL CORES (${t.deviceInfo.architecture})"
    val ramSubtitle = String.format(Locale.US, "%.1f / %.1f GB • System", t.ramUsedGb, t.ramTotalGb)
    val storageSubtitle = String.format(Locale.US, "%.1f / %.1f GB • Device", t.storageUsedGb, t.storageTotalGb)
    val batterySubtitle = "${if (t.batteryCharging) "Charging" else "Discharging"} • ${t.batteryRemainingText}"
    val netSubtitle = if (t.netOnline) "${t.netTypeLabel}${t.wifiLinkMbps?.let { " • $it Mbps" } ?: ""}" else "Offline"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionExpandControlsRow(
            title = "Live Device Telemetry",
            allOpen = allOpen,
            anyOpen = anyOpen,
            onExpandAll = {
                cpuOpen = true
                ramOpen = true
                storageOpen = true
                batteryOpen = true
                networkOpen = true
            },
            onCollapseAll = {
                cpuOpen = false
                ramOpen = false
                storageOpen = false
                batteryOpen = false
                networkOpen = false
            }
        )

        // 1. CPU ACCORDION
        SummaryMetricAccordion(
            title = "CPU",
            subtitle = cpuSubtitle,
            rightValue = "${t.cpuTotal}%",
            rightValueColor = MaterialTheme.colorScheme.primary,
            progressFraction = t.cpuTotal / 100f,
            progressColor = MaterialTheme.colorScheme.primaryContainer,
            expanded = cpuOpen,
            onToggle = { cpuOpen = !cpuOpen }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("CPU Load History", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                TimeframePills(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(cpuTf),
                    onSelect = { cpuTf = TimeWindow1m.entries[it] }
                )
            }

            StitchGridChart(
                values = t.cpuHistory.takeLast(cpuTf.points),
                lineColor = MaterialTheme.colorScheme.primary,
                areaColor = semantic.chartCpuArea,
                maxValue = 100f,
                topLabel = "100%",
                midLabel = "50%",
                bottomLabel = "0%"
            )

            // 2-Column Core Frequencies Grid
            if (t.coreFreqsMhz.isNotEmpty()) {
                val rows = t.coreFreqsMhz.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    rows.forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            pair.forEachIndexed { colIdx, mhz ->
                                val coreIdx = rowIdx * 2 + colIdx
                                val load = t.coreLoadsPct.getOrElse(coreIdx) { 0 }
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Core $coreIdx", style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurface)
                                        Text(
                                            text = if (mhz > 0) "$mhz MHz" else "—",
                                            style = MonoSmStyle,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text("$load%", style = MonoSmStyle, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Thermal Status Row
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Thermostat,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("SoC Temperature", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = formatTemp(t.cpuTempC),
                        style = MonoMdStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SummaryActionPill(
                    icon = Icons.Rounded.Memory,
                    label = "Show Processes",
                    onClick = { onNavigateTab(MainTab.PROCESSES) }
                )
            }
        }

        // 2. RAM ACCORDION
        SummaryMetricAccordion(
            title = "RAM",
            subtitle = ramSubtitle,
            rightValue = "${t.ramPct}%",
            rightValueColor = MaterialTheme.colorScheme.primary,
            progressFraction = t.ramPct / 100f,
            progressColor = MaterialTheme.colorScheme.primaryContainer,
            expanded = ramOpen,
            onToggle = { ramOpen = !ramOpen }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("RAM Usage History", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                TimeframePills(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(ramTf),
                    onSelect = { ramTf = TimeWindow1m.entries[it] }
                )
            }

            StitchGridChart(
                values = t.ramHistory.takeLast(ramTf.points),
                lineColor = MaterialTheme.colorScheme.primary,
                areaColor = semantic.chartCpuArea,
                maxValue = 100f,
                topLabel = "100%",
                midLabel = "50%",
                bottomLabel = "0%"
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricSubCard(
                        label = "Device RAM",
                        value = String.format(Locale.US, "%.1f GB", t.ramTotalGb),
                        modifier = Modifier.weight(1f)
                    )
                    MetricSubCard(
                        label = "App PSS Used",
                        value = String.format(Locale.US, "%.1f MB", t.selfRamMb),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricSubCard(
                        label = "Cached Est.",
                        value = String.format(Locale.US, "%.1f GB", t.ramCachedGb),
                        modifier = Modifier.weight(1f)
                    )
                    MetricSubCard(
                        label = "Memory Pressure",
                        value = t.ramSwapText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. STORAGE ACCORDION
        SummaryMetricAccordion(
            title = "STORAGE",
            subtitle = storageSubtitle,
            rightValue = "${t.storagePct}%",
            rightValueColor = MaterialTheme.colorScheme.primary,
            progressFraction = t.storagePct / 100f,
            progressColor = MaterialTheme.colorScheme.primaryContainer,
            expanded = storageOpen,
            onToggle = { storageOpen = !storageOpen }
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricSubCard(
                    label = "Device Used",
                    value = String.format(Locale.US, "%.1f GB", t.storageUsedGb),
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Device Total",
                    value = String.format(Locale.US, "%.1f GB", t.storageTotalGb),
                    valueColor = semantic.success,
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.cacheClearedNotice) {
                Text(
                    text = "Local app cache cleared and storage estimate refreshed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.success
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SummaryActionPill(
                    icon = Icons.Rounded.Storage,
                    label = "Show Storage Usage",
                    onClick = { onNavigateTab(MainTab.STORAGE) }
                )
            }
        }

        // 4. BATTERY ACCORDION
        SummaryMetricAccordion(
            title = "BATTERY",
            subtitle = batterySubtitle,
            rightValue = "${t.batteryPct}%",
            rightValueColor = semantic.success,
            progressFraction = t.batteryPct / 100f,
            progressColor = semantic.success,
            expanded = batteryOpen,
            onToggle = { batteryOpen = !batteryOpen }
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f).padding(end = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Surface(
                            color = if (t.batteryCharging) semantic.successContainer else semantic.warningContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (t.batteryCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                                    contentDescription = null,
                                    tint = if (t.batteryCharging) semantic.onSuccessContainer else semantic.onWarningContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (t.batteryCharging) "Charging" else "Discharging",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (t.batteryCharging) semantic.onSuccessContainer else semantic.onWarningContainer
                                )
                            }
                        }
                        Text(
                            text = t.batteryRemainingText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = t.batteryMa?.let { "$it mA" } ?: "— mA",
                            style = MonoMdStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = t.batteryWatts?.let { String.format(Locale.US, "%.1f W draw", it) } ?: "—",
                            style = MonoSmStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recorded Level History", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                TimeframePills(
                    options = BatteryWindow.entries.map { it.label },
                    selectedIndex = BatteryWindow.entries.indexOf(batTf),
                    onSelect = { batTf = BatteryWindow.entries[it] }
                )
            }

            StitchGridChart(
                values = t.batteryHistory.takeLast(batTf.maxPoints),
                lineColor = semantic.success,
                areaColor = semantic.chartBatArea,
                maxValue = 100f,
                topLabel = "100%",
                midLabel = "50%",
                bottomLabel = "0%"
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricSubCard(
                    label = "Temp",
                    value = formatTemp(t.batteryTempC),
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Voltage",
                    value = t.batteryVoltageV?.let { String.format(Locale.US, "%.2f V", it) } ?: "—",
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Uptime",
                    value = t.deviceInfo.uptimeText,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SummaryActionPill(
                    icon = Icons.Rounded.BatteryChargingFull,
                    label = "Show Battery Usage",
                    onClick = { onNavigateTab(MainTab.BATTERY) }
                )
            }
        }

        // 5. NETWORK ACCORDION
        SummaryMetricAccordion(
            title = "NETWORK",
            subtitle = netSubtitle,
            rightValue = formatSpeed(totalNet),
            rightValueColor = MaterialTheme.colorScheme.primary,
            progressFraction = (totalNet / 1500f).coerceIn(0f, 1f),
            progressColor = MaterialTheme.colorScheme.secondary,
            expanded = networkOpen,
            onToggle = { networkOpen = !networkOpen }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Throughput History", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                TimeframePills(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(netTf),
                    onSelect = { netTf = TimeWindow1m.entries[it] }
                )
            }

            val netScaleLabel = if (state.netUnit == NetUnit.MBPS) "10 Mbps" to "5 Mbps" else "1.2 MB/s" to "600 KB/s"
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StitchDualGridChart(
                    downValues = t.netDownHistory.takeLast(netTf.points),
                    upValues = t.netUpHistory.takeLast(netTf.points),
                    downColor = MaterialTheme.colorScheme.secondary,
                    upColor = semantic.warning,
                    topLabel = netScaleLabel.first,
                    midLabel = netScaleLabel.second
                )

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendSwatch(color = MaterialTheme.colorScheme.primary, text = "Total ${formatSpeed(totalNet)}")
                        LegendSwatch(color = MaterialTheme.colorScheme.secondary, text = "↓ ${formatSpeed(t.netDownKbps)}")
                        LegendSwatch(color = semantic.warning, text = "↑ ${formatSpeed(t.netUpKbps)}")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricSubCard(
                        label = "Status",
                        value = if (t.netOnline) "Online (${t.netTypeLabel})" else "Offline",
                        modifier = Modifier.weight(1f)
                    )
                    MetricSubCard(
                        label = "Measured RTT",
                        value = t.netLatencyMs?.let { "$it ms" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricSubCard(
                        label = "Link Speed",
                        value = t.wifiLinkMbps?.let { "$it Mbps" } ?: "—",
                        modifier = Modifier.weight(1f)
                    )
                    MetricSubCard(
                        label = "Local IP",
                        value = t.localIp ?: "Unavailable",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                SummaryActionPill(
                    icon = Icons.Rounded.Analytics,
                    label = "Network Usage",
                    onClick = { onNavigateTab(MainTab.NETWORK) }
                )
            }
        }
    }
}

@Composable
private fun SummaryActionPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val semantic = LocalSysmainColors.current
    Surface(
        color = semantic.primaryTint,
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun LegendSwatch(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .width(10.dp)
                .height(2.dp)
                .background(color)
        )
        Text(text = text, style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurface)
    }
}
