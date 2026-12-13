package com.sysmain.monitor.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysmain.monitor.data.MainTab
import com.sysmain.monitor.data.TelemetrySnapshot
import com.sysmain.monitor.ui.theme.LocalSysmainColors
import com.sysmain.monitor.ui.theme.MonoTextStyle
import java.util.Locale

@Composable
fun SysmainHeader(
    activeTab: MainTab,
    telemetry: TelemetrySnapshot,
    speedText: String,
    floatingActive: Boolean,
    onSelectTab: (MainTab) -> Unit,
    onToggleFloating: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val semantic = LocalSysmainColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SYSMAIN",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        color = semantic.successContainer,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "APK LIVE",
                            style = MonoTextStyle.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = semantic.onSuccessContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onToggleFloating) {
                        Icon(
                            imageVector = Icons.Rounded.PictureInPictureAlt,
                            contentDescription = "Floating Monitor",
                            tint = if (floatingActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live Mini Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MiniStatChip("CPU", "${telemetry.cpuTotal}%", MaterialTheme.colorScheme.primary)
                MiniStatChip("RAM", String.format(Locale.US, "%.1fG", telemetry.ramUsedGb), MaterialTheme.colorScheme.secondary)
                MiniStatChip("NET", speedText, MaterialTheme.colorScheme.tertiary)
                MiniStatChip("BAT", "${telemetry.batteryPct}%", semantic.success)
            }

            // 6 Navigation Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tab.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(28.dp)
                                .height(2.5.dp)
                                .background(
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(999.dp)
                                )
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun MiniStatChip(label: String, value: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label $value",
            style = MonoTextStyle.copy(fontSize = 11.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun SysmainCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun ExpandableSection(
    title: String,
    trailingSummary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    content: @Composable ColumnScope.() -> Unit
) {
    val rotation by animateFloatAsState(targetValue = if (expanded) 180f else 0f, label = "chevron")
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(rotation)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = trailingSummary,
                    style = MonoTextStyle.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    content()
                }
            }
        }
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MonoTextStyle.copy(fontSize = 12.sp),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SegmentedButtonRow(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val selected = idx == selectedIndex
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { onSelect(idx) },
                color = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = label,
                    style = MonoTextStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.SemiBold),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
fun TelemetryLineChart(
    values: List<Float>,
    lineColor: Color,
    maxValue: Float = 100f,
    unitSuffix: String = "%",
    modifier: Modifier = Modifier
) {
    val gridColor = LocalSysmainColors.current.chartGrid
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val safeMax = maxValue.coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.height(92.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${safeMax.toInt()}$unitSuffix", style = MonoTextStyle.copy(fontSize = 9.sp), color = labelColor)
                Text("${(safeMax / 2).toInt()}$unitSuffix", style = MonoTextStyle.copy(fontSize = 9.sp), color = labelColor)
                Text("0$unitSuffix", style = MonoTextStyle.copy(fontSize = 9.sp), color = labelColor)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(92.dp)
            ) {
                val w = size.width
                val h = size.height
                drawLine(gridColor, Offset(0f, 4f), Offset(w, 4f), 1f)
                drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), 1f)
                drawLine(gridColor, Offset(0f, h - 4f), Offset(w, h - 4f), 1f)

                if (values.size >= 2) {
                    val path = Path()
                    val fillPath = Path()
                    val stepX = w / (values.size - 1).coerceAtLeast(1)
                    values.forEachIndexed { i, v ->
                        val x = i * stepX
                        val norm = (v / safeMax).coerceIn(0f, 1f)
                        val y = (h - 4f) - norm * (h - 8f)
                        if (i == 0) {
                            path.moveTo(x, y)
                            fillPath.moveTo(x, h - 4f)
                            fillPath.lineTo(x, y)
                        } else {
                            path.lineTo(x, y)
                            fillPath.lineTo(x, y)
                        }
                    }
                    fillPath.lineTo((values.size - 1) * stepX, h - 4f)
                    fillPath.close()

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
                        )
                    )
                    drawPath(
                        path = path,
                        color = lineColor,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
    }
}

@Composable
fun DualTelemetryChart(
    downValues: List<Float>,
    upValues: List<Float>,
    downColor: Color,
    upColor: Color,
    unitLabel: String,
    modifier: Modifier = Modifier
) {
    val gridColor = LocalSysmainColors.current.chartGrid
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val peak = ((downValues + upValues).maxOrNull() ?: 100f).coerceAtLeast(10f)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.height(92.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text("${peak.toInt()} $unitLabel", style = MonoTextStyle.copy(fontSize = 9.sp), color = labelColor)
            Text("${(peak / 2f).toInt()}", style = MonoTextStyle.copy(fontSize = 9.sp), color = labelColor)
            Text("0", style = MonoTextStyle.copy(fontSize = 9.sp), color = labelColor)
        }
        Canvas(modifier = Modifier.weight(1f).height(92.dp)) {
            val w = size.width
            val h = size.height
            drawLine(gridColor, Offset(0f, 4f), Offset(w, 4f), 1f)
            drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), 1f)
            drawLine(gridColor, Offset(0f, h - 4f), Offset(w, h - 4f), 1f)

            fun drawSeries(series: List<Float>, color: Color) {
                if (series.size < 2) return
                val path = Path()
                val stepX = w / (series.size - 1).coerceAtLeast(1)
                series.forEachIndexed { i, v ->
                    val x = i * stepX
                    val y = (h - 4f) - ((v / peak).coerceIn(0f, 1f)) * (h - 8f)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, color, style = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawSeries(downValues, downColor)
            drawSeries(upValues, upColor)
        }
    }
}
