package com.sysmain.monitor.ui.tabs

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.StorageAppItem
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoTextStyle

@Composable
fun StorageTab(
    state: SysmainUiState,
    onClearCache: () -> Unit,
    onToggleFileCheck: (String) -> Unit,
    onDeleteCheckedFiles: () -> Unit,
    onRequestPermission: (String) -> Unit
) {
    val t = state.telemetry
    val semantic = LocalSysmainColors.current
    val allFilesGranted = state.permissions.find { it.id == "all-files" }?.granted == true
    val usageGranted = state.permissions.find { it.id == "usage-access" }?.granted == true

    var appsOpen by rememberSaveable { mutableStateOf(false) }
    var filesOpen by rememberSaveable { mutableStateOf(false) }
    var selectedApp by remember { mutableStateOf<StorageAppItem?>(null) }

    val checkedCount = state.largeFiles.count { it.checked }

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
                    Text("Internal Storage", style = MaterialTheme.typography.headlineMedium)
                    Text("Live Android StatFs Partition", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${t.storagePct}% Used", style = MonoTextStyle, color = MaterialTheme.colorScheme.primary)
            }

            val total = t.storageTotalGb.coerceAtLeast(0.1)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Box(modifier = Modifier.fillMaxHeight().weight((t.storageAppsGb / total).toFloat().coerceAtLeast(0.01f)).background(MaterialTheme.colorScheme.primary))
                Box(modifier = Modifier.fillMaxHeight().weight((t.storageSystemGb / total).toFloat().coerceAtLeast(0.01f)).background(MaterialTheme.colorScheme.secondary))
                Box(modifier = Modifier.fillMaxHeight().weight((t.storageMediaGb / total).toFloat().coerceAtLeast(0.001f)).background(MaterialTheme.colorScheme.tertiary))
                Box(modifier = Modifier.fillMaxHeight().weight((t.storageCacheGb / total).toFloat().coerceAtLeast(0.001f)).background(semantic.warning))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${t.storageUsedGb} GB used", style = MonoTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${t.storageFreeGb} GB free of ${t.storageTotalGb} GB", style = MonoTextStyle, color = semantic.success)
            }

            KeyValueRow("Apps & User Data", "${t.storageAppsGb} GB")
            KeyValueRow("System Partition", "${t.storageSystemGb} GB")
            KeyValueRow("Media & Files", if (allFilesGranted) "${t.storageMediaGb} GB" else "All Files Access Req.")
            KeyValueRow("App Cache", if (usageGranted) "${t.storageCacheGb} GB" else "Usage Access Req.")
        }

        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reclaimable App Cache", style = MaterialTheme.typography.titleMedium)
                    Text(
                        if (state.cacheClearedNotice) "Local app cache cleared" else "${t.storageCacheGb} GB across apps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(onClick = onClearCache, shape = RoundedCornerShape(999.dp)) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null)
                    Text("  Clear Cache")
                }
            }
        }

        ExpandableSection(
            title = "Apps",
            trailingSummary = if (state.storageApps.isNotEmpty()) "${state.storageApps.size} apps" else "Scanning...",
            expanded = appsOpen,
            onToggle = { appsOpen = !appsOpen }
        ) {
            if (!usageGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow Usage Access for real user data & cache sizes.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Button(onClick = { onRequestPermission("usage-access") }, shape = RoundedCornerShape(999.dp)) {
                        Text("Allow")
                    }
                }
            }
            state.storageApps.forEach { app ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { selectedApp = app }.padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.name, style = MaterialTheme.typography.titleMedium)
                        Text(app.total, style = MonoTextStyle, color = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = { selectedApp = app }) {
                        Icon(Icons.Rounded.Info, contentDescription = "Details")
                    }
                }
            }
        }

        ExpandableSection(
            title = "Large Files",
            trailingSummary = if (!allFilesGranted) "Grant Access" else "${state.largeFiles.size} items",
            expanded = filesOpen,
            onToggle = { filesOpen = !filesOpen }
        ) {
            if (!allFilesGranted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Grant All Files Access in Android Settings to scan /storage/emulated/0 for files over 20 MB.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Button(onClick = { onRequestPermission("all-files") }, shape = RoundedCornerShape(999.dp)) {
                        Text("Allow")
                    }
                }
            } else if (state.largeFiles.isEmpty()) {
                Text("No files over 20 MB found in /storage/emulated/0.", style = MaterialTheme.typography.bodySmall)
            } else {
                state.largeFiles.forEach { file ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onToggleFileCheck(file.path) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = file.checked, onCheckedChange = { onToggleFileCheck(file.path) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.bodyMedium)
                            Text(file.path, style = MonoTextStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(file.sizeLabel, style = MonoTextStyle, color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (checkedCount > 0) {
                    Button(
                        onClick = onDeleteCheckedFiles,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Text("  Delete Selected ($checkedCount)")
                    }
                }
            }
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(app.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    KeyValueRow("Package", app.packageName)
                    KeyValueRow("App Size", app.appSize)
                    KeyValueRow("User Data", app.userData)
                    KeyValueRow("Cache", app.cache)
                    KeyValueRow("Total", app.total)
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedApp = null }) {
                    Text("Close")
                }
            }
        )
    }
}
