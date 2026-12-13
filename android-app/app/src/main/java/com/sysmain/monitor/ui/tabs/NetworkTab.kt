package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.NetUnit
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.data.TimeWindow1m
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.MetricSubCard
import com.sysmain.monitor.ui.components.SectionExpandControlsRow
import com.sysmain.monitor.ui.components.StitchDualGridChart
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.components.TimeframePills
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoSmStyle

@Composable
fun NetworkTab(
    state: SysmainUiState,
    formatSpeed: (Long) -> String,
    onRequestLocation: () -> Unit,
    onRequestUsageAccess: () -> Unit
) {
    val t = state.telemetry
    val semantic = LocalSysmainColors.current

    var throughputOpen by rememberSaveable { mutableStateOf(false) }
    var interfaceOpen by rememberSaveable { mutableStateOf(false) }
    var appsOpen by rememberSaveable { mutableStateOf(false) }
    var tf by rememberSaveable { mutableStateOf(TimeWindow1m.S15) }

    val allOpen = throughputOpen && interfaceOpen && appsOpen
    val anyOpen = throughputOpen || interfaceOpen || appsOpen

    val locGranted = state.permissions.find { it.id == "location" }?.granted == true
    val usageGranted = state.permissions.find { it.id == "usage-access" }?.granted == true
    val totalKbps = t.netDownKbps + t.netUpKbps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Active Connection Card
        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = semantic.primaryTint,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (t.netOnline) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = t.wifiSsid ?: t.netTypeLabel,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = if (t.netOnline) semantic.successContainer else MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (t.netOnline) "Connected" else "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (t.netOnline) semantic.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = buildString {
                            append("Type: ${t.netTypeLabel}")
                            t.wifiLinkMbps?.let { append(" • $it Mbps link") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Compact 3-Column Throughput Strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MetricSubCard(
                    label = "Downlink",
                    value = formatSpeed(t.netDownKbps),
                    valueColor = MaterialTheme.colorScheme.primary,
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Upload",
                    value = formatSpeed(t.netUpKbps),
                    valueColor = MaterialTheme.colorScheme.secondary,
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "RTT Ping",
                    value = t.netLatencyMs?.let { "$it ms" } ?: "—",
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SectionExpandControlsRow(
            title = "Network Diagnostics",
            allOpen = allOpen,
            anyOpen = anyOpen,
            onExpandAll = {
                throughputOpen = true
                interfaceOpen = true
                appsOpen = true
            },
            onCollapseAll = {
                throughputOpen = false
                interfaceOpen = false
                appsOpen = false
            }
        )

        // Live Throughput History Accordion (collapsed by default)
        ExpandableSection(
            title = "Throughput",
            trailingSummary = "${formatSpeed(totalKbps)} total",
            expanded = throughputOpen,
            onToggle = { throughputOpen = !throughputOpen },
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                        Text("Down", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                        Text("Up", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                TimeframePills(
                    options = TimeWindow1m.entries.map { it.label },
                    selectedIndex = TimeWindow1m.entries.indexOf(tf),
                    onSelect = { tf = TimeWindow1m.entries[it] }
                )
            }

            val scaleLabel = if (state.netUnit == NetUnit.MBPS) "10 Mbps" to "5 Mbps" else "1.2 MB/s" to "600 KB/s"
            StitchDualGridChart(
                downValues = t.netDownHistory.takeLast(tf.points),
                upValues = t.netUpHistory.takeLast(tf.points),
                downColor = MaterialTheme.colorScheme.primary,
                upColor = MaterialTheme.colorScheme.secondary,
                topLabel = scaleLabel.first,
                midLabel = scaleLabel.second
            )
        }

        // Interface & IP Details Accordion (collapsed by default)
        ExpandableSection(
            title = "Connection & Interface",
            trailingSummary = t.wifiRssiDbm?.let { "$it dBm" } ?: t.netTypeLabel,
            expanded = interfaceOpen,
            onToggle = { interfaceOpen = !interfaceOpen }
        ) {
            if (!locGranted) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Allow Wi-Fi & Location to reveal live SSID.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        Button(onClick = onRequestLocation, shape = RoundedCornerShape(999.dp)) {
                            Text("Allow", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            KeyValueRow("Wi-Fi SSID", t.wifiSsid ?: if (locGranted) "Unavailable" else "Location Req.")
            KeyValueRow("Link Speed", t.wifiLinkMbps?.let { "$it Mbps" } ?: "—")
            KeyValueRow("IPv4 Address", t.localIp ?: "Unavailable")
            KeyValueRow("Gateway", t.gatewayIp ?: "Unavailable")
            KeyValueRow("DNS Servers", t.dnsServers ?: "Unavailable", showDivider = false)
        }

        // Per-App Data Usage Accordion (collapsed by default)
        ExpandableSection(
            title = "App Data Usage",
            trailingSummary = if (usageGranted) "TrafficStats Active" else "Usage Access Req.",
            expanded = appsOpen,
            onToggle = { appsOpen = !appsOpen }
        ) {
            if (!usageGranted) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Allow Usage Access for per-app Wi-Fi & mobile byte counters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(end = 10.dp)
                        )
                        Button(onClick = onRequestUsageAccess, shape = RoundedCornerShape(999.dp)) {
                            Text("Allow", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            } else {
                Text(
                    text = "Live device-wide TrafficStats Rx/Tx deltas (${formatSpeed(t.netDownKbps)} ↓ / ${formatSpeed(t.netUpKbps)} ↑) and active NetworkCapabilities are streaming directly from Android ConnectivityManager.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
