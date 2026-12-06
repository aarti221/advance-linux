package com.nexos.app.ui.performance

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexos.app.util.viewModelFactory
import com.nexos.app.deviceintelligence.model.DataProvenance
import com.nexos.app.monitoring.model.MonitoringMetric
import com.nexos.app.monitoring.model.MonitoringSnapshot
import com.nexos.app.monitoring.model.SamplingMode
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography
import com.nexos.app.design.components.ElectricButton
import com.nexos.app.design.components.GlassCard
import com.nexos.app.design.components.GlassSurface
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.height

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PerformanceScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
) {
    val context: Context = LocalContext.current
    val viewModel: PerformanceViewModel = viewModel(
        factory = com.nexos.app.util.viewModelFactory<PerformanceViewModel> { PerformanceViewModel.create(context) }
    )

    val snapshot by viewModel.snapshot.collectAsState()
    val isMonitoring by viewModel.isMonitoring.collectAsState()
    val mode by viewModel.mode.collectAsState()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Performance Monitor") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                    }
                },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                    containerColor = NexosColors.Surface,
                ),
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
        ) {
            // Sampling mode controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Sampling:",
                    style = NexosTypography.LabelMedium,
                    color = NexosColors.TextDim,
                )
                SamplingModeChip(
                    mode = SamplingMode.IDLE,
                    current = mode,
                    onSelect = { viewModel.setMode(it) },
                )
                SamplingModeChip(
                    mode = SamplingMode.ACTIVE,
                    current = mode,
                    onSelect = { viewModel.setMode(it) },
                )
                SamplingModeChip(
                    mode = SamplingMode.INTENSIVE,
                    current = mode,
                    onSelect = { viewModel.setMode(it) },
                )
            }

            // Start / Stop
            ElectricButton(
                onClick = {
                    if (isMonitoring) viewModel.stopMonitoring()
                    else viewModel.startMonitoring(mode)
                },
                text = if (isMonitoring) "Stop Monitoring" else "Start Monitoring",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 16.dp),
            )

            // Metrics list
            snapshot?.let { snap ->
                MetricSection(
                    title = "CPU",
                    metrics = listOf(
                        MetricRowData(
                            label = "CPU Usage",
                            metric = snap.cpuUsagePercent,
                        ),
                        MetricRowData(
                            label = "CPU Frequency",
                            metric = snap.cpuFrequencyMHz,
                        ),
                    ),
                )

                MetricSection(
                    title = "GPU",
                    metrics = listOf(
                        MetricRowData(
                            label = "GPU Usage",
                            metric = snap.gpuUsagePercent,
                        ),
                        MetricRowData(
                            label = "GPU Frequency",
                            metric = snap.gpuFrequencyMHz,
                        ),
                    ),
                )

                MetricSection(
                    title = "Memory",
                    metrics = listOf(
                        MetricRowData(
                            label = "RAM Usage",
                            metric = snap.ramUsagePercent,
                        ),
                        MetricRowData(
                            label = "RAM Used",
                            metric = MonitoringMetric.measured(
                                "ram_used_gb",
                                (snap.ramUsedBytes.value ?: 0) / 1_073_741_824f,
                                "GB"
                            ),
                            showRaw = true,
                        ),
                    ),
                )

                MetricSection(
                    title = "Battery & Thermal",
                    metrics = listOf(
                        MetricRowData(
                            label = "Battery Level",
                            metric = snap.batteryLevelPercent,
                        ),
                        MetricRowData(
                            label = "Battery Temp",
                            metric = snap.batteryTemperatureCelsius,
                        ),
                        MetricRowData(
                            label = "Charging",
                            metric = MonitoringMetric.measured(
                                "battery_charging",
                                if (snap.batteryCharging.value == true) "Yes" else "No",
                                null
                            ),
                            showRaw = true,
                        ),
                        MetricRowData(
                            label = "Thermal State",
                            metric = snap.thermalState,
                        ),
                        MetricRowData(
                            label = "Device Temp",
                            metric = snap.deviceTemperatureCelsius,
                        ),
                    ),
                )

                MetricSection(
                    title = "Display & Frame Rate",
                    metrics = listOf(
                        MetricRowData(
                            label = "Refresh Rate",
                            metric = snap.refreshRateHz,
                        ),
                        MetricRowData(
                            label = "Game FPS",
                            metric = snap.fps,
                        ),
                        MetricRowData(
                            label = "Nexos UI FPS",
                            metric = snap.frameTimeMs,
                        ),
                    ),
                )
            } ?: run {
                GlassCard {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Default.MonitorHeart,
                                contentDescription = "Monitoring inactive",
                                tint = NexosColors.TextSoft,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = "Tap Start Monitoring to begin",
                                style = NexosTypography.BodyMedium,
                                color = NexosColors.TextDim,
                            )
                        }
                    }
                }
            }

            // Per-core CPU (if available)
            snapshot?.let { snap ->
                if (snap.perCoreCpu.isNotEmpty()) {
                    Text(
                        text = "Per-Core Usage",
                        style = NexosTypography.HeadlineSmall,
                        color = NexosColors.TextDim,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(
                            items = snap.perCoreCpu,
                            key = { it.name },
                        ) { core ->
                            GlassSurface(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                cornerDp = 8.dp,
                                fillAlpha = 0.03f,
                                strokeAlpha = 0.08f,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = core.name.replace("cpu_", "").replace("_percent", "").uppercase(),
                                        style = NexosTypography.BodyMedium,
                                        color = NexosColors.TextOnSurface,
                                        modifier = Modifier.width(60.dp),
                                    )
                                    Text(
                                        text = "${core.value?.let { it.toInt() } ?: "--"}% ${provenanceTag(core.provenance)}",
                                        style = NexosTypography.MonoMedium,
                                        color = NexosColors.TextOnSurface,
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

/**
 * MetricSection — a labeled group of metric rows.
 */
@Composable
private fun MetricSection(
    title: String,
    metrics: List<MetricRowData>,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    ) {
        Text(
            text = title,
            style = NexosTypography.HeadlineSmall,
            color = NexosColors.Primary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        GlassCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                metrics.forEach { metric ->
                    MetricRow(
                        label = metric.label,
                        metric = metric.metric,
                        showRaw = metric.showRaw,
                    )
                }
            }
        }
    }
}

/**
 * MetricRowData — data for a single metric row.
 */
data class MetricRowData(
    val label: String,
    val metric: com.nexos.app.monitoring.model.MonitoringMetric<*>,
    val showRaw: Boolean = false,
)

/**
 * MetricRow — a single metric display row with provenance tag.
 */
@Composable
private fun MetricRow(
    label: String,
    metric: com.nexos.app.monitoring.model.MonitoringMetric<*>,
    showRaw: Boolean = false,
) {
    val displayValue = when {
        metric.available && metric.value != null -> {
            if (showRaw && metric.value is Number) {
                "${metric.value}${metric.unit ?: ""} ${provenanceTag(metric.provenance)}"
            } else {
                "${metric.value}${metric.unit ?: ""} ${provenanceTag(metric.provenance)}"
            }
        }
        !metric.available -> "-- ${provenanceTag(metric.provenance, unavailable = true)}"
        else -> "--"
    }

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = NexosTypography.BodyMedium,
            color = NexosColors.TextDim,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = displayValue,
            style = NexosTypography.MonoMedium,
            color = if (metric.available) NexosColors.TextOnSurface else NexosColors.TextSoft,
        )
    }
}

/**
 * SamplingModeChip — a selectable chip for sampling mode.
 */
@Composable
private fun SamplingModeChip(
    mode: SamplingMode,
    current: SamplingMode,
    onSelect: (SamplingMode) -> Unit,
) {
    val selected = current == mode
    GlassSurface(
        modifier = Modifier
            .clickable { onSelect(mode) }
            .width(70.dp)
            .height(32.dp),
        cornerDp = 16.dp,
        fillAlpha = if (selected) 0.20f else 0.04f,
        strokeAlpha = if (selected) 0.50f else 0.10f,
    ) {
        Text(
            text = when (mode) {
                SamplingMode.IDLE -> "Idle"
                SamplingMode.ACTIVE -> "Active"
                SamplingMode.INTENSIVE -> "Intensive"
            },
            style = NexosTypography.LabelSmall,
            color = if (selected) NexosColors.Primary else NexosColors.TextSoft,
        )
    }
}

/**
 * Format a provenance tag for display.
 */
private fun provenanceTag(
    provenance: DataProvenance,
    unavailable: Boolean = false
): String {
    return when {
        unavailable -> " [unavailable]"
        provenance == DataProvenance.MEASURED -> " [measured]"
        provenance == DataProvenance.SYSTEM_REPORTED -> " [system]"
        provenance == DataProvenance.ESTIMATED -> " [estimated]"
        provenance == DataProvenance.UNAVAILABLE -> " [unavailable]"
        else -> ""
    }
}
