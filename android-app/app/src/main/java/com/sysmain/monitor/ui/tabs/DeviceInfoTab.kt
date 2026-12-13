package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Smartphone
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.MetricSubCard
import com.sysmain.monitor.ui.components.SectionExpandControlsRow
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoSmStyle
import java.util.Locale

@Composable
fun DeviceInfoTab(state: SysmainUiState) {
    val d = state.telemetry.deviceInfo
    val t = state.telemetry
    val semantic = LocalSysmainColors.current

    var socOpen by rememberSaveable { mutableStateOf(false) }
    var memoryOpen by rememberSaveable { mutableStateOf(false) }
    var displayOpen by rememberSaveable { mutableStateOf(false) }
    var osOpen by rememberSaveable { mutableStateOf(false) }

    val allOpen = socOpen && memoryOpen && displayOpen && osOpen
    val anyOpen = socOpen || memoryOpen || displayOpen || osOpen

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live Device Identity Card
        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = semantic.primaryTint,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = d.model,
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${d.manufacturer} • ${d.architecture}",
                            style = MonoSmStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    color = semantic.successContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = d.osLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.onSuccessContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricSubCard(
                    label = "Device Uptime",
                    value = d.uptimeText,
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
                MetricSubCard(
                    label = "Security Patch",
                    value = d.securityPatch ?: "—",
                    insideLowestContainer = false,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        SectionExpandControlsRow(
            title = "Hardware Specifications",
            allOpen = allOpen,
            anyOpen = anyOpen,
            onExpandAll = {
                socOpen = true
                memoryOpen = true
                displayOpen = true
                osOpen = true
            },
            onCollapseAll = {
                socOpen = false
                memoryOpen = false
                displayOpen = false
                osOpen = false
            }
        )

        // 1. SoC & Compute Accordion
        ExpandableSection(
            title = "SoC & Compute",
            trailingSummary = "${d.logicalCores} Logical Cores",
            expanded = socOpen,
            onToggle = { socOpen = !socOpen },
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            KeyValueRow("Hardware Concurrency", "${d.logicalCores} Threads")
            KeyValueRow("Architecture", d.architecture)
            KeyValueRow("SoC Model", d.socName ?: "Unknown", showDivider = false)
        }

        // 2. Memory & Storage Accordion
        ExpandableSection(
            title = "Memory & Storage",
            trailingSummary = String.format(Locale.US, "%.1f GB RAM", t.ramTotalGb),
            expanded = memoryOpen,
            onToggle = { memoryOpen = !memoryOpen }
        ) {
            KeyValueRow("Device RAM", String.format(Locale.US, "%.1f GB", t.ramTotalGb))
            KeyValueRow("App PSS Used", String.format(Locale.US, "%.1f MB", t.selfRamMb))
            KeyValueRow("Internal Partition", String.format(Locale.US, "%.1f GB", t.storageTotalGb), showDivider = false)
        }

        // 3. Display & Refresh Accordion
        ExpandableSection(
            title = "Display & Refresh",
            trailingSummary = "${d.refreshRateHz} Hz • ${d.densityDpi} dpi",
            expanded = displayOpen,
            onToggle = { displayOpen = !displayOpen },
            accentColor = MaterialTheme.colorScheme.primary
        ) {
            KeyValueRow("Physical Pixels", d.screenResolution)
            KeyValueRow("Screen Density", "${d.densityDpi} dpi")
            KeyValueRow("Display Refresh", "${d.refreshRateHz} Hz", valueColor = semantic.success, showDivider = false)
        }

        // 4. OS & Runtime Accordion
        ExpandableSection(
            title = "OS & Runtime",
            trailingSummary = d.selinuxStatus ?: "Android",
            expanded = osOpen,
            onToggle = { osOpen = !osOpen }
        ) {
            KeyValueRow("Platform OS", d.osLabel)
            KeyValueRow("Build ID", d.buildId ?: "—")
            KeyValueRow("Kernel Version", d.kernelVersion ?: "—")
            KeyValueRow("SELinux", d.selinuxStatus ?: "—", showDivider = false)
        }
    }
}
