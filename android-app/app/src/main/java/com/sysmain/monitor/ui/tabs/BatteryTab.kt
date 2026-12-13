package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.BatteryWindow
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.MetricSubCard
import com.sysmain.monitor.ui.components.StitchGridChart
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoMdStyle
import com.sysmain.monitor.ui.theme.MonoSmStyle
import java.util.Locale

@Composable
fun BatteryTab(
    state: SysmainUiState,
    formatTemp: (Double?) -> String
) {
    val t = state.telemetry
    val semantic = LocalSysmainColors.current
    var rangeIdx by rememberSaveable { mutableIntStateOf(0) } // 0=6h, 1=12h, 2=24h, 3=current session icon
    var cellOpen by rememberSaveable { mutableStateOf(false) }

    val selectedWindow = when (rangeIdx) {
        1 -> BatteryWindow.H12
        2 -> BatteryWindow.H24
        else -> BatteryWindow.H6
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Battery Charge & Power Overview Card
        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${t.batteryPct}%",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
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
                    }
                    Text(
                        text = t.batteryRemainingText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = semantic.successContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (t.batteryCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                            contentDescription = null,
                            tint = semantic.onSuccessContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Charge Level Track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth((t.batteryPct / 100f).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(999.dp))
                        .background(semantic.success)
                )
            }

            // Live Current & Power Draw Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = semantic.warning,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Live Power Draw", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Text(
                        text = if (t.batteryMa != null && t.batteryWatts != null) {
                            String.format(Locale.US, "%d mA • %.1f W", t.batteryMa, t.batteryWatts)
                        } else {
                            t.batteryMa?.let { "$it mA" } ?: "Monitoring"
                        },
                        style = MonoMdStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // 3-Column Metrics Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricSubCard(
                    label = "Temp",
                    value = formatTemp(t.batteryTempC),
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Voltage",
                    value = t.batteryVoltageV?.let { String.format(Locale.US, "%.2f V", it) } ?: "—",
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Health",
                    value = t.batteryHealthPct?.let { "$it%" } ?: "Good",
                    valueColor = semantic.success,
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Live Recorded Battery History Card
        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Battery History", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                Text("BatteryManager", style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (t.batteryCharging) semantic.success else semantic.warning)
                    )
                    Text(
                        text = if (t.batteryCharging) "Charging" else "Level",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf("6h", "12h", "24h").forEachIndexed { idx, label ->
                        val selected = rangeIdx == idx
                        Surface(
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(999.dp),
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { rangeIdx = idx }
                        ) {
                            Text(
                                text = label,
                                style = MonoSmStyle,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    val lastSelected = rangeIdx == 3
                    Surface(
                        color = if (lastSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(999.dp),
                        border = if (lastSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable { rangeIdx = 3 }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.BatteryChargingFull,
                                contentDescription = "Current session",
                                tint = if (lastSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            StitchGridChart(
                values = t.batteryHistory.takeLast(selectedWindow.maxPoints),
                lineColor = if (t.batteryCharging) semantic.success else semantic.warning,
                areaColor = if (t.batteryCharging) semantic.chartBatArea else semantic.chartBatDischargeArea,
                maxValue = 100f,
                topLabel = "100%",
                midLabel = "50%",
                bottomLabel = "0%",
                insideLowestContainer = false
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricSubCard(
                    label = "Session Active",
                    value = t.deviceInfo.uptimeText,
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Design Capacity",
                    value = t.batteryDesignMah?.let { String.format(Locale.US, "%,d mAh", it) } ?: "—",
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Cell Specifications Accordion (collapsed by default)
        ExpandableSection(
            title = "Cell Specifications",
            trailingSummary = t.batteryDesignMah?.let { "$it mAh" } ?: "Live Hardware",
            expanded = cellOpen,
            onToggle = { cellOpen = !cellOpen },
            accentColor = semantic.success
        ) {
            KeyValueRow("Battery Service", "Active (Android BatteryManager)")
            KeyValueRow("Design Capacity", t.batteryDesignMah?.let { String.format(Locale.US, "%,d mAh", it) } ?: "Unavailable")
            KeyValueRow("Instant Current", t.batteryMa?.let { "$it mA" } ?: "—")
            KeyValueRow("SoC Thermal", formatTemp(t.cpuTempC), showDivider = false)
        }
    }
}
