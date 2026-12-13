package com.sysmain.monitor.ui.tabs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Info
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sysmain.monitor.data.StorageAppItem
import com.sysmain.monitor.data.SysmainUiState
import com.sysmain.monitor.ui.components.ExpandableSection
import com.sysmain.monitor.ui.components.KeyValueRow
import com.sysmain.monitor.ui.components.SysmainCard
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoMdStyle
import com.sysmain.monitor.ui.theme.MonoSmStyle
import java.util.Locale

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
        // Live Storage Overview Card
        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Internal Storage", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text("Live Android StatFs Partition", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(
                    text = "${t.storagePct}% Used",
                    style = MonoMdStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val total = t.storageTotalGb.coerceAtLeast(0.1)
                val appsW = (t.storageAppsGb / total).toFloat().coerceAtLeast(0.01f)
                val sysW = (t.storageSystemGb / total).toFloat().coerceAtLeast(0.01f)
                val mediaW = (t.storageMediaGb / total).toFloat().coerceAtLeast(0.005f)
                val cacheW = (t.storageCacheGb / total).toFloat().coerceAtLeast(0.005f)
                val usedFraction = (t.storagePct / 100f).coerceIn(0.02f, 1f)
                val freeW = ((1f - usedFraction) / usedFraction) * (appsW + sysW + mediaW + cacheW)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Box(modifier = Modifier.fillMaxHeight().weight(appsW).background(MaterialTheme.colorScheme.primary))
                    Box(modifier = Modifier.fillMaxHeight().weight(sysW).background(MaterialTheme.colorScheme.secondary))
                    Box(modifier = Modifier.fillMaxHeight().weight(mediaW).background(MaterialTheme.colorScheme.tertiary))
                    Box(modifier = Modifier.fillMaxHeight().weight(cacheW).background(semantic.warning))
                    if (freeW > 0.001f) {
                        Spacer(modifier = Modifier.weight(freeW))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f GB used", t.storageUsedGb),
                        style = MonoSmStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f GB free of %.1f GB", t.storageFreeGb, t.storageTotalGb),
                        style = MonoSmStyle,
                        color = semantic.success
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StorageBreakdownRow(
                    dotColor = MaterialTheme.colorScheme.primary,
                    label = "Apps & User Data",
                    value = String.format(Locale.US, "%.1f GB", t.storageAppsGb)
                )
                StorageBreakdownRow(
                    dotColor = MaterialTheme.colorScheme.secondary,
                    label = "System Partition",
                    value = String.format(Locale.US, "%.1f GB", t.storageSystemGb)
                )
                StorageBreakdownRow(
                    dotColor = MaterialTheme.colorScheme.tertiary,
                    label = "Media & Files",
                    value = if (allFilesGranted) String.format(Locale.US, "%.1f GB", t.storageMediaGb) else "All Files Req."
                )
                StorageBreakdownRow(
                    dotColor = semantic.warning,
                    label = "App Cache",
                    value = if (usageGranted) String.format(Locale.US, "%.1f GB", t.storageCacheGb) else "Usage Req."
                )
            }
        }

        // Reclaimable Cache Cleanup Card
        SysmainCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = semantic.warningContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.CleaningServices,
                            contentDescription = null,
                            tint = semantic.onWarningContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Reclaimable App Cache", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        text = if (state.cacheClearedNotice) {
                            "Cache storage cleared"
                        } else {
                            String.format(Locale.US, "%.1f GB reclaimable", t.storageCacheGb)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onClearCache,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.cacheClearedNotice) "Cleared — Tap to Re-scan" else "Clear Cache Storage",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Apps Accordion (collapsed by default)
        ExpandableSection(
            title = "Apps",
            trailingSummary = when {
                state.storageApps.isNotEmpty() -> "${state.storageApps.size} apps"
                !usageGranted -> "Grant Usage Access"
                else -> "Scanning..."
            },
            expanded = appsOpen,
            onToggle = { appsOpen = !appsOpen }
        ) {
            if (!usageGranted) {
                PermissionInlinePrompt(
                    message = "Allow Usage Access for real per-app data & cache sizes.",
                    onAllow = { onRequestPermission("usage-access") }
                )
            }

            state.storageApps.forEachIndexed { idx, app ->
                val iconStyle = when (idx % 3) {
                    0 -> semantic.primaryTint to MaterialTheme.colorScheme.primary
                    1 -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
                    else -> semantic.warningContainer to semantic.onWarningContainer
                }
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth().clickable { selectedApp = app }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = iconStyle.first,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Apps, contentDescription = null, tint = iconStyle.second, modifier = Modifier.size(18.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(app.total, style = MonoSmStyle, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { selectedApp = app },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "${app.name} app info",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Large Files Accordion (collapsed by default)
        ExpandableSection(
            title = "Large Files",
            trailingSummary = when {
                state.largeFiles.isNotEmpty() -> "${state.largeFiles.size} items"
                !allFilesGranted -> "Grant Access"
                else -> "0 large files"
            },
            expanded = filesOpen,
            onToggle = { filesOpen = !filesOpen }
        ) {
            if (!allFilesGranted) {
                PermissionInlinePrompt(
                    message = "Allow All Files Access in Android Settings to scan /storage/emulated/0 for large files.",
                    onAllow = { onRequestPermission("all-files") }
                )
            } else if (state.largeFiles.isEmpty()) {
                Text(
                    text = "No files over 20 MB found under /storage/emulated/0.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                state.largeFiles.forEach { file ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth().clickable { onToggleFileCheck(file.path) }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Checkbox(
                                checked = file.checked,
                                onCheckedChange = { onToggleFileCheck(file.path) },
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = file.path,
                                    style = MonoSmStyle,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(file.sizeLabel, style = MonoSmStyle, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                if (checkedCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable(onClick = onDeleteCheckedFiles)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Delete Selected ($checkedCount)",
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

    selectedApp?.let { app ->
        StorageAppInfoDialog(app = app, onDismiss = { selectedApp = null })
    }
}

@Composable
private fun StorageBreakdownRow(
    dotColor: Color,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Text(value, style = MonoSmStyle, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
private fun PermissionInlinePrompt(
    message: String,
    onAllow: () -> Unit
) {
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
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            )
            Button(
                onClick = onAllow,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text("Allow", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun StorageAppInfoDialog(
    app: StorageAppItem,
    onDismiss: () -> Unit
) {
    val semantic = LocalSysmainColors.current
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
                            color = semantic.primaryTint,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Apps, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.name,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = app.packageName,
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
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        KeyValueRow("App Size", app.appSize)
                        KeyValueRow("User Data", app.userData)
                        KeyValueRow("Cache", app.cache)
                        KeyValueRow("Total Used", app.total, valueColor = MaterialTheme.colorScheme.primary, showDivider = false)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text("Close", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
