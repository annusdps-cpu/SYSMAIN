package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.data.TimeWindow1m
import com.sysmain.monitor.ui.components.DualTelemetryChart
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.SegmentedButtonRow
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoTextStyle

@Composable
fun NetworkTab(
    state: SysmainUiState,
    formatSpeed: (Long) -> String,
    onRequestLocation: () -> Unit
) {
    val t = state.telemetry
    val semantic = LocalSysmainColors.current
    var window by rememberSaveable { mutableStateOf(TimeWindow1m.S30) }
    var ipOpen by rememberSaveable { mutableStateOf(false) }
    var wifiOpen by rememberSaveable { mutableStateOf(false) }
    val anyOpen = ipOpen || wifiOpen
    val locGranted = state.permissions.find { it.id == "location" }?.granted == true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SysmainCard {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(t.netTypeLabel, style = MaterialTheme.typography.headlineMedium)
                    Text(
                        if (t.netOnline) "Connected • Ping ${t.netLatencyMs?.let { "${it}ms" } ?: "—"}" else "Offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (t.netOnline) semantic.success else MaterialTheme.colorScheme.error
                    )
                }
                SegmentedButtonRow(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(window),
                    onSelect = { window = TimeWindow1m.entries[it] }
                )
            }

            DualTelemetryChart(
                downValues = t.netDownHistory.takeLast(window.points),
                upValues = t.netUpHistory.takeLast(window.points),
                downColor = MaterialTheme.colorScheme.primary,
                upColor = MaterialTheme.colorScheme.secondary,
                unitLabel = "KB/s"
            )

            KeyValueRow("Download Speed", formatSpeed(t.netDownKbps), MaterialTheme.colorScheme.primary)
            KeyValueRow("Upload Speed", formatSpeed(t.netUpKbps), MaterialTheme.colorScheme.secondary)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Interface Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = {
                val target = !anyOpen
                ipOpen = target
                wifiOpen = target
            }) {
                Text(if (anyOpen) "Collapse All" else "Expand All")
            }
        }

        ExpandableSection(
            title = "IP & Routing",
            trailingSummary = t.localIp ?: "Unavailable",
            expanded = ipOpen,
            onToggle = { ipOpen = !ipOpen }
        ) {
            KeyValueRow("Local IPv4", t.localIp ?: "Unavailable")
            KeyValueRow("Gateway", t.gatewayIp ?: "Unavailable")
            KeyValueRow("DNS Servers", t.dnsServers ?: "Unavailable")
        }

        ExpandableSection(
            title = "Wi-Fi Radio",
            trailingSummary = t.wifiLinkMbps?.let { "$it Mbps" } ?: "Inactive",
            expanded = wifiOpen,
            onToggle = { wifiOpen = !wifiOpen }
        ) {
            if (!locGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Wi-Fi & Location to reveal SSID.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Button(onClick = onRequestLocation, shape = RoundedCornerShape(999.dp)) {
                        Text("Allow")
                    }
                }
            }
            KeyValueRow("SSID", t.wifiSsid ?: if (locGranted) "Unavailable" else "Location Req.")
            KeyValueRow("Link Speed", t.wifiLinkMbps?.let { "$it Mbps" } ?: "—")
            KeyValueRow("Signal RSSI", t.wifiRssiDbm?.let { "$it dBm" } ?: "—")
        }
    }
}
