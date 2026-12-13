package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.BatteryWindow
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.SegmentedButtonRow
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.components.TelemetryLineChart
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoTextStyle

@Composable
fun BatteryTab(
    state: SysmainUiState,
    formatTemp: (Double?) -> String
) {
    val t = state.telemetry
    val semantic = LocalSysmainColors.current
    var window by rememberSaveable { mutableStateOf(BatteryWindow.H24) }
    var detailsOpen by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("${t.batteryPct}%", style = MaterialTheme.typography.headlineLarge, color = semantic.success)
                    Text(t.batteryRemainingText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = t.batteryWatts?.let { "${it} W" } ?: if (t.batteryCharging) "Charging" else "Discharging",
                    style = MonoTextStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                KeyValueRow("Temperature", formatTemp(t.batteryTempC))
            }
            KeyValueRow("Voltage", t.batteryVoltageV?.let { "$it V" } ?: "—")
            KeyValueRow("Current Draw", t.batteryMa?.let { "$it mA" } ?: "—")
            KeyValueRow("Health", t.batteryHealthPct?.let { "$it%" } ?: "—")
        }

        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Charge Level History", style = MaterialTheme.typography.titleMedium)
                SegmentedButtonRow(
                    options = BatteryWindow.entries.map { it.label },
                    selectedIndex = BatteryWindow.entries.indexOf(window),
                    onSelect = { window = BatteryWindow.entries[it] }
                )
            }
            TelemetryLineChart(
                values = t.batteryHistory.takeLast(window.maxPoints),
                lineColor = semantic.success,
                maxValue = 100f,
                unitSuffix = "%"
            )
        }

        ExpandableSection(
            title = "Battery Hardware Details",
            trailingSummary = t.batteryDesignMah?.let { "$it mAh" } ?: "BatteryManager",
            expanded = detailsOpen,
            onToggle = { detailsOpen = !detailsOpen },
            accentColor = semantic.success
        ) {
            KeyValueRow("Estimated Capacity", t.batteryDesignMah?.let { "$it mAh" } ?: "Unavailable")
            KeyValueRow("State", if (t.batteryCharging) "Charging / Full" else "On Battery")
            KeyValueRow("SoC Thermal", formatTemp(t.cpuTempC))
        }
    }
}
