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
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.SysmainCard

@Composable
fun DeviceInfoTab(state: SysmainUiState) {
    val d = state.telemetry.deviceInfo
    val t = state.telemetry

    var socOpen by rememberSaveable { mutableStateOf(false) }
    var displayOpen by rememberSaveable { mutableStateOf(false) }
    var osOpen by rememberSaveable { mutableStateOf(false) }
    val anyOpen = socOpen || displayOpen || osOpen

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SysmainCard {
            Text(d.model, style = MaterialTheme.typography.headlineLarge)
            Text("${d.manufacturer} • ${d.osLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            KeyValueRow("Architecture", d.architecture)
            KeyValueRow("Device Uptime", d.uptimeText)
            KeyValueRow("Security Patch", d.securityPatch ?: "—")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Hardware & Build", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton(onClick = {
                val target = !anyOpen
                socOpen = target
                displayOpen = target
                osOpen = target
            }) {
                Text(if (anyOpen) "Collapse All" else "Expand All")
            }
        }

        ExpandableSection(
            title = "SoC & Memory",
            trailingSummary = "${d.logicalCores} Cores",
            expanded = socOpen,
            onToggle = { socOpen = !socOpen }
        ) {
            KeyValueRow("SoC / Hardware", d.socName ?: "—")
            KeyValueRow("Logical Cores", d.logicalCores.toString())
            KeyValueRow("Total RAM", "${t.ramTotalGb} GB")
            KeyValueRow("Internal Storage", "${t.storageTotalGb} GB")
        }

        ExpandableSection(
            title = "Display",
            trailingSummary = "${d.refreshRateHz} Hz",
            expanded = displayOpen,
            onToggle = { displayOpen = !displayOpen }
        ) {
            KeyValueRow("Resolution", d.screenResolution)
            KeyValueRow("Density", "${d.densityDpi} dpi")
            KeyValueRow("Refresh Rate", "${d.refreshRateHz} Hz")
        }

        ExpandableSection(
            title = "OS & Kernel",
            trailingSummary = d.selinuxStatus ?: "Android",
            expanded = osOpen,
            onToggle = { osOpen = !osOpen }
        ) {
            KeyValueRow("Android Version", d.osLabel)
            KeyValueRow("Build ID", d.buildId ?: "—")
            KeyValueRow("Kernel Version", d.kernelVersion ?: "—")
            KeyValueRow("SELinux", d.selinuxStatus ?: "—")
        }
    }
}
