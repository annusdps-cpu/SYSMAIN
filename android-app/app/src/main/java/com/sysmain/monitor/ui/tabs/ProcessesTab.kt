package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.sysmain.monitor.data.ProcessItem
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoTextStyle

@Composable
fun ProcessesTab(
    state: SysmainUiState,
    onForceStop: (String) -> Unit,
    onOpenSystemAppInfo: (String) -> Unit,
    onRequestUsageAccess: () -> Unit
) {
    val semantic = LocalSysmainColors.current
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf<ProcessItem?>(null) }
    val usageGranted = state.permissions.find { it.id == "usage-access" }?.granted == true

    val filtered = remember(state.processes, query) {
        if (query.isBlank()) state.processes
        else state.processes.filter {
            it.name.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter installed apps or packages") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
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
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Button(onClick = onRequestUsageAccess, shape = RoundedCornerShape(999.dp)) {
                            Text("Allow")
                        }
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { proc ->
            SysmainCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(proc.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${proc.packageName} • UID ${proc.uid}",
                            style = MonoTextStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = if (proc.isActive) semantic.successContainer else MaterialTheme.colorScheme.surfaceContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${proc.statusLabel} • ${proc.uptime}",
                                    style = MonoTextStyle,
                                    color = if (proc.isActive) semantic.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { selected = proc }) {
                            Icon(Icons.Rounded.Info, contentDescription = "App Info")
                        }
                        if (proc.canForceStop) {
                            OutlinedButton(
                                onClick = { onForceStop(proc.packageName) },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text("Stop Bg")
                            }
                        }
                    }
                }
            }
        }
    }

    selected?.let { proc ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(proc.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    KeyValueRow("Package", proc.packageName)
                    KeyValueRow("Version", proc.version)
                    KeyValueRow("UID", proc.uid.toString())
                    KeyValueRow("Status", proc.statusLabel)
                    KeyValueRow("Foreground", proc.uptime)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onOpenSystemAppInfo(proc.packageName)
                    selected = null
                }) {
                    Text("System App Info")
                }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) {
                    Text("Close")
                }
            }
        )
    }
}
