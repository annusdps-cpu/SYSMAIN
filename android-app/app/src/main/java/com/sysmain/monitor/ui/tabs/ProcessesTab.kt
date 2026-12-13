package com.sysmain.monitor.ui.tabs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sysmain.monitor.data.ProcessItem
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.MetricSubCard
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoMdStyle
import com.sysmain.monitor.ui.theme.MonoSmStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private enum class ProcessFilter { ALL, USER, SYSTEM }

@Composable
fun ProcessesTab(
    state: SysmainUiState,
    onForceStop: (String) -> Unit,
    onBoostSelected: (List<String>) -> Unit,
    onOpenSystemAppInfo: (String) -> Unit,
    onRequestUsageAccess: () -> Unit
) {
    val t = state.telemetry
    val semantic = LocalSysmainColors.current
    val scope = rememberCoroutineScope()

    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(ProcessFilter.ALL) }
    var sortIdx by rememberSaveable { mutableIntStateOf(0) } // 0=RAM↓, 1=UID↑, 2=Name A-Z
    val sortLabels = listOf("RAM ↓", "UID ↑", "A–Z")

    val selectedIds = remember { mutableStateListOf<String>() }
    var boostedBanner by remember { mutableStateOf(false) }
    var inspectingProc by remember { mutableStateOf<ProcessItem?>(null) }

    val usageGranted = state.permissions.find { it.id == "usage-access" }?.granted == true

    val filtered = remember(state.processes, search, filter, sortIdx) {
        val q = search.trim()
        state.processes
            .filter { p ->
                val matchesCat = when (filter) {
                    ProcessFilter.ALL -> true
                    ProcessFilter.USER -> !p.isSystem
                    ProcessFilter.SYSTEM -> p.isSystem
                }
                val matchesQ = q.isBlank() ||
                    p.name.contains(q, ignoreCase = true) ||
                    p.packageName.contains(q, ignoreCase = true) ||
                    p.uid.toString().contains(q)
                matchesCat && matchesQ
            }
            .sortedWith { a, b ->
                when (sortIdx) {
                    1 -> a.uid.compareTo(b.uid)
                    2 -> a.name.compareTo(b.name, ignoreCase = true)
                    else -> b.ramMb.compareTo(a.ramMb)
                }
            }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = if (selectedIds.isNotEmpty() || boostedBanner) 84.dp else 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 3-Column Overview Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MetricSubCard(
                        label = "Visible",
                        value = "${state.processes.size}",
                        insideLowestContainer = true,
                        modifier = Modifier.weight(1f)
                    )
                    MetricSubCard(
                        label = "CPU Load",
                        value = "${t.cpuTotal}%",
                        valueColor = MaterialTheme.colorScheme.primary,
                        insideLowestContainer = true,
                        modifier = Modifier.weight(1f)
                    )
                    MetricSubCard(
                        label = "RAM Used",
                        value = String.format(Locale.US, "%.1f GB", t.ramUsedGb),
                        insideLowestContainer = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Search Pill + Sort Cycle Pill
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (search.isEmpty()) {
                                        Text(
                                            text = "Search app, package, or UID...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = search,
                                        onValueChange = { search = it },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                if (search.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { search = "" }
                                    )
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.clickable { sortIdx = (sortIdx + 1) % sortLabels.size }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = sortLabels[sortIdx],
                                    style = MonoSmStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Category Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChipPill(
                            label = "All (${state.processes.size})",
                            selected = filter == ProcessFilter.ALL,
                            onClick = { filter = ProcessFilter.ALL }
                        )
                        FilterChipPill(
                            label = "User Apps",
                            selected = filter == ProcessFilter.USER,
                            onClick = { filter = ProcessFilter.USER }
                        )
                        FilterChipPill(
                            label = "System",
                            selected = filter == ProcessFilter.SYSTEM,
                            onClick = { filter = ProcessFilter.SYSTEM }
                        )
                    }
                }
            }

            if (!usageGranted) {
                item {
                    SysmainCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Allow Usage Access for live foreground app activity.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f).padding(end = 10.dp)
                            )
                            Button(
                                onClick = onRequestUsageAccess,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Allow", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    SysmainCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "No matching processes in current filter.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                color = semantic.primaryTint,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable {
                                    search = ""
                                    filter = ProcessFilter.ALL
                                }
                            ) {
                                Text(
                                    text = "Reset Filter",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                items(filtered, key = { it.id }) { proc ->
                    ProcessAccordionRow(
                        proc = proc,
                        selfRamMb = t.selfRamMb.toInt(),
                        checked = selectedIds.contains(proc.id),
                        onToggleCheck = {
                            if (selectedIds.contains(proc.id)) selectedIds.remove(proc.id)
                            else selectedIds.add(proc.id)
                        },
                        onAppInfo = { inspectingProc = proc },
                        onForceStop = { onForceStop(proc.packageName) }
                    )
                }
            }
        }

        // Sticky Floating Boost Action Button
        if (selectedIds.isNotEmpty() || boostedBanner) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .clickable {
                        if (selectedIds.isNotEmpty()) {
                            onBoostSelected(selectedIds.toList())
                            selectedIds.clear()
                            boostedBanner = true
                            scope.launch {
                                delay(1500L)
                                boostedBanner = false
                            }
                        }
                    },
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RocketLaunch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (boostedBanner) "Boosted" else "Boost (${selectedIds.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }

    inspectingProc?.let { proc ->
        ProcessAppInfoDialog(
            proc = proc,
            selfRamMb = t.selfRamMb.toInt(),
            onOpenSystemSettings = {
                onOpenSystemAppInfo(proc.packageName)
                inspectingProc = null
            },
            onForceStop = {
                onForceStop(proc.packageName)
                inspectingProc = null
            },
            onDismiss = { inspectingProc = null }
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(999.dp),
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun ProcessAccordionRow(
    proc: ProcessItem,
    selfRamMb: Int,
    checked: Boolean,
    onToggleCheck: () -> Unit,
    onAppInfo: () -> Unit,
    onForceStop: () -> Unit
) {
    val semantic = LocalSysmainColors.current
    var expanded by rememberSaveable(proc.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "procChevron")
    val canBoost = !proc.isSystem && !proc.isSelf && proc.canForceStop
    val displayRam = if (proc.isSelf && selfRamMb > 0) selfRamMb else proc.ramMb

    val (icon, iconBg, iconFg) = processBadgeStyle(proc)

    val (statusBg, statusFg) = when {
        proc.isSelf || proc.isActive -> semantic.successContainer to semantic.onSuccessContainer
        proc.isSystem -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurface
        else -> semantic.primaryTint to MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Checkbox(
                    checked = if (canBoost) checked else false,
                    onCheckedChange = { if (canBoost) onToggleCheck() },
                    enabled = canBoost,
                    modifier = Modifier
                        .size(24.dp)
                        .alpha(if (canBoost) 1f else 0.35f)
                )

                Surface(
                    color = iconBg,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(20.dp))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = proc.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = "$displayRam MB",
                            style = MonoMdStyle,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = proc.packageName,
                            style = MonoSmStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Text(
                            text = proc.uptime,
                            style = MonoSmStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp).rotate(rotation)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = statusBg, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    text = proc.statusLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusFg,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Text(
                                text = "UID ${proc.uid} • ${proc.uptime}",
                                style = MonoSmStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                shape = RoundedCornerShape(999.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable(onClick = onAppInfo)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "App Info",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            if (proc.canForceStop) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(999.dp),
                                    modifier = Modifier.clickable(onClick = onForceStop)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.StopCircle,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Force Stop",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProcessAppInfoDialog(
    proc: ProcessItem,
    selfRamMb: Int,
    onOpenSystemSettings: () -> Unit,
    onForceStop: () -> Unit,
    onDismiss: () -> Unit
) {
    val (icon, iconBg, iconFg) = processBadgeStyle(proc)
    val displayRam = if (proc.isSelf && selfRamMb > 0) selfRamMb else proc.ramMb

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = iconBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = iconFg, modifier = Modifier.size(22.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = proc.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = proc.packageName,
                                style = MonoSmStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        KeyValueRow("UID", "${proc.uid}")
                        KeyValueRow("Version", proc.version)
                        KeyValueRow("Memory Est.", "$displayRam MB")
                        KeyValueRow("Status", "${proc.statusLabel} (${proc.uptime})", showDivider = false)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.clickable(onClick = onOpenSystemSettings)
                    ) {
                        Text(
                            text = "System Info",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                    if (proc.canForceStop) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable(onClick = onForceStop)
                        ) {
                            Text(
                                text = "Force Stop",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Done", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun processBadgeStyle(proc: ProcessItem) = when {
    proc.isSelf -> Triple(Icons.Rounded.Memory, LocalSysmainColors.current.primaryTint, MaterialTheme.colorScheme.primary)
    proc.isSystem -> Triple(Icons.Rounded.Settings, MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
    proc.isActive -> Triple(Icons.Rounded.Apps, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
    else -> Triple(Icons.Rounded.Apps, LocalSysmainColors.current.primaryTint, MaterialTheme.colorScheme.primary)
}
