package com.nexos.app.dashboard

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexos.app.core.model.PerformanceMode
import com.nexos.app.dashboard.components.MiniGraph
import com.nexos.app.dashboard.components.PerformanceGraph
import com.nexos.app.dashboard.model.GraphMetric
import com.nexos.app.dashboard.model.SessionStats
import com.nexos.app.deviceintelligence.model.DataProvenance
import com.nexos.app.monitoring.model.MonitoringSnapshot
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography
import com.nexos.app.design.components.ElectricButton
import com.nexos.app.design.components.GlassCard
import com.nexos.app.design.components.GlassSurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandscapeDashboardScreen(
    modifier: Modifier = Modifier,
    gameName: String = "Unknown Game",
    packageName: String = "",
    onNavigateBack: () -> Unit,
    onDashboardClose: () -> Unit = {},
) {
    val context: Context = LocalContext.current
    val viewModel: LandscapeDashboardViewModel = viewModel(
        factory = com.nexos.app.util.viewModelFactory { LandscapeDashboardViewModel.create(context) }
    )

    val snapshot by viewModel.snapshot.collectAsState()
    val isMonitoring by viewModel.isMonitoring.collectAsState()
    val sessionStats by viewModel.sessionStats.collectAsState()
    val currentMode by viewModel.currentMode.collectAsState()

    var selectedTab by remember { mutableStateOf(0) }
    var isSessionActive by remember { mutableStateOf(false) }
    var sessionSeconds by remember { mutableStateOf(0L) }

    // Request landscape orientation when dashboard opens
    LaunchedEffect(Unit) {
        try {
            (context as Activity).requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } catch (_: Exception) {
            // Activity may not be castable; ignore
        }
    }

    // Start session automatically when dashboard opens
    LaunchedEffect(Unit) {
        if (!isSessionActive && packageName.isNotEmpty()) {
            viewModel.startSession(gameName, packageName, currentMode)
            isSessionActive = true
        }
    }

    // Count session time with a lightweight one-second tick (no Thread.sleep).
    LaunchedEffect(sessionStats?.startTimeMillis) {
        val start = sessionStats?.startTimeMillis ?: return@LaunchedEffect
        while (true) {
            sessionSeconds = (System.currentTimeMillis() - start) / 1000
            kotlinx.coroutines.delay(1000)
        }
    }

    val tabs = listOf("Overview", "Performance", "Monitoring", "Optimization", "Tools", "Stats")

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(12.dp),
    ) {
        // Top app bar
        TopAppBar(
            title = { Text(text = gameName, style = NexosTypography.HeadlineSmall) },
            navigationIcon = {
                IconButton(onClick = {
                    viewModel.endSession()
                    onNavigateBack()
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                    )
                }
            },
            actions = {
                ElectricButton(
                    onClick = {
                        viewModel.endSession()
                        onDashboardClose()
                    },
                    text = "Close Dashboard",
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            },
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                containerColor = NexosColors.Surface,
            ),
        )

        // Session status bar
        GlassSurface(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
            cornerDp = 12.dp,
            fillAlpha = 0.06f,
            strokeAlpha = 0.14f,
        ) {
            androidx.compose.foundation.layout.Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Session Active",
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.Primary,
                    )
                    Text(
                        text = formatSessionTime(sessionSeconds),
                        style = NexosTypography.MonoLarge,
                        color = NexosColors.TextOnSurface,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = currentMode.label,
                        style = NexosTypography.LabelMedium,
                        color = NexosColors.TextDim,
                    )
                    Text(
                        text = "Profile",
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.TextSoft,
                    )
                }
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ElectricButton(
                        onClick = { viewModel.setMode(PerformanceMode.Standard) },
                        text = "Standard",
                        modifier = Modifier.width(70.dp).height(32.dp),
                        enabled = currentMode != PerformanceMode.Standard,
                    )
                    ElectricButton(
                        onClick = { viewModel.setMode(PerformanceMode.Balanced) },
                        text = "Balanced",
                        modifier = Modifier.width(70.dp).height(32.dp),
                        enabled = currentMode != PerformanceMode.Balanced,
                    )
                    ElectricButton(
                        onClick = { viewModel.setMode(PerformanceMode.Performance) },
                        text = "Performance",
                        modifier = Modifier.width(80.dp).height(32.dp),
                        enabled = currentMode != PerformanceMode.Performance,
                    )
                }
            }
        }

        // Tab navigation
        TabRow(
            selectedTabIndex = selectedTab,
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
        ) {
            tabs.forEachIndexed { index, tab ->
                androidx.compose.material3.Tab(
                    text = { Text(text = tab, style = NexosTypography.LabelMedium) },
                    icon = null,
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                )
            }
        }

        // Main content area
        when (selectedTab) {
            0 -> OverviewZone(
                snapshot = snapshot,
                sessionStats = sessionStats,
                sessionSeconds = sessionSeconds,
            )
            1 -> PerformanceZone(
                cpuSeries = viewModel.graphSeries(GraphMetric.CPU, maxPoints = 100),
                gpuSeries = viewModel.graphSeries(GraphMetric.GPU, maxPoints = 100),
                ramSeries = viewModel.graphSeries(GraphMetric.RAM, maxPoints = 100),
            )
            2 -> MonitoringZone(snapshot = snapshot)
            3 -> OptimizationZone(currentMode = currentMode, onModeChange = { viewModel.setMode(it) })
            4 -> ToolsZone()
            5 -> StatsZone(sessionStats = sessionStats)
        }
    }
}

/**
 * Overview zone — game identity, mode, session timer, quick controls.
 */
@Composable
private fun OverviewZone(
    snapshot: MonitoringSnapshot?,
    sessionStats: SessionStats?,
    sessionSeconds: Long,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // LEFT: Game identity & session info
        Column(
            modifier = Modifier
                .weight(0.35f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Game Identity",
                        style = NexosTypography.HeadlineSmall,
                        color = NexosColors.TextDim,
                    )
                    Text(
                        text = sessionStats?.gameName ?: "Unknown",
                        style = NexosTypography.BodyLarge,
                        color = NexosColors.TextOnSurface,
                    )
                    Text(
                        text = sessionStats?.packageName ?: "",
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.TextSoft,
                        maxLines = 2,
                    )
                    Text(
                        text = "Session: ${formatSessionTime(sessionSeconds)}",
                        style = NexosTypography.MonoMedium,
                        color = NexosColors.Primary,
                    )
                }
            }

            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Quick Controls",
                        style = NexosTypography.HeadlineSmall,
                        color = NexosColors.TextDim,
                    )
                    ElectricButton(
                        onClick = { /* minimize overlay */ },
                        text = "Minimize to Overlay",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ElectricButton(
                        onClick = { /* toggle DND */ },
                        text = "Do Not Disturb",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ElectricButton(
                        onClick = { /* screenshot */ },
                        text = "Screenshot",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // CENTER: Large live graph
        Column(
            modifier = Modifier
                .weight(0.45f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val cpuPoints = snapshot?.cpuUsagePercent?.value?.let {
                listOf(
                    com.nexos.app.dashboard.model.GraphPoint(
                        timestampMillis = snapshot?.timestampMillis ?: 0,
                        value = it,
                    )
                )
            } ?: emptyList()
            PerformanceGraph(
                series = com.nexos.app.dashboard.model.GraphSeries(
                    name = "CPU",
                    color = 0xFF00D4FF.toInt().toLong(),
                    points = cpuPoints,
                    unit = "%",
                ),
                heightDp = 250.dp,
                showLabels = true,
                showGrid = true,
            )
        }

        // RIGHT: System vitals
        Column(
            modifier = Modifier
                .weight(0.20f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "System Vitals",
                        style = NexosTypography.HeadlineSmall,
                        color = NexosColors.TextDim,
                    )
                    snapshot?.let { snap ->
                        MetricDetailRow(label = "RAM", value = snap.ramUsagePercent.value?.let { "${it.toInt()}%" } ?: "--", provenance = snap.ramUsagePercent.provenance)
                        MetricDetailRow(label = "Battery", value = snap.batteryLevelPercent.value?.let { "${it}%" } ?: "--", unit = "%", provenance = snap.batteryLevelPercent.provenance)
                        MetricDetailRow(label = "Temp", value = snap.deviceTemperatureCelsius.value?.let { "${it.toInt()}°C" } ?: "--", unit = "°C", provenance = snap.deviceTemperatureCelsius.provenance)
                        MetricDetailRow(label = "Refresh", value = snap.refreshRateHz.value?.let { "${it.toInt()} Hz" } ?: "--", unit = "Hz", provenance = snap.refreshRateHz.provenance)
                    }
                }
            }
        }
    }
}

/**
 * Performance zone — large CPU/GPU/FPS graphs.
 */
@Composable
private fun PerformanceZone(
    cpuSeries: com.nexos.app.dashboard.model.GraphSeries,
    gpuSeries: com.nexos.app.dashboard.model.GraphSeries,
    ramSeries: com.nexos.app.dashboard.model.GraphSeries,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(0.5f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PerformanceGraph(
                series = cpuSeries,
                heightDp = 300.dp,
                showLabels = true,
                showGrid = true,
            )
            PerformanceGraph(
                series = gpuSeries,
                heightDp = 150.dp,
                showLabels = true,
                showGrid = true,
            )
        }
        Column(
            modifier = Modifier.weight(0.5f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PerformanceGraph(
                series = ramSeries,
                heightDp = 300.dp,
                showLabels = true,
                showGrid = true,
            )
        }
    }
}

/**
 * Monitoring zone — detailed metrics table.
 */
@Composable
private fun MonitoringZone(
    snapshot: MonitoringSnapshot?,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Live Metrics",
                    style = NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                )
                snapshot?.let { snap ->
                    MetricDetailRow(label = "CPU Usage", value = snap.cpuUsagePercent.value?.let { "${it.toInt()}%" } ?: "Unavailable", provenance = snap.cpuUsagePercent.provenance)
                    MetricDetailRow(label = "CPU Frequency", value = snap.cpuFrequencyMHz.value?.let { "${it} MHz" } ?: "Unavailable", provenance = snap.cpuFrequencyMHz.provenance)
                    MetricDetailRow(label = "GPU Usage", value = snap.gpuUsagePercent.value?.let { "${it.toInt()}%" } ?: "Unavailable", provenance = snap.gpuUsagePercent.provenance)
                    MetricDetailRow(label = "GPU Frequency", value = snap.gpuFrequencyMHz.value?.let { "${it} MHz" } ?: "Unavailable", provenance = snap.gpuFrequencyMHz.provenance)
                    MetricDetailRow(label = "RAM Usage", value = snap.ramUsagePercent.value?.let { "${it.toInt()}%" } ?: "Unavailable", provenance = snap.ramUsagePercent.provenance)
                    MetricDetailRow(label = "Thermal State", value = snap.thermalState.value ?: "Unavailable", provenance = snap.thermalState.provenance)
                    MetricDetailRow(label = "Device Temp", value = snap.deviceTemperatureCelsius.value?.let { "${it.toInt()}°C" } ?: "Unavailable", provenance = snap.deviceTemperatureCelsius.provenance)
                    MetricDetailRow(label = "Battery Level", value = snap.batteryLevelPercent.value?.let { "${it}%" } ?: "Unavailable", provenance = snap.batteryLevelPercent.provenance)
                    MetricDetailRow(label = "Battery Temp", value = snap.batteryTemperatureCelsius.value?.let { "${it.toInt()}°C" } ?: "Unavailable", provenance = snap.batteryTemperatureCelsius.provenance)
                    MetricDetailRow(label = "Charging", value = if (snap.batteryCharging.value == true) "Yes" else "No", provenance = snap.batteryCharging.provenance)
                    MetricDetailRow(label = "Refresh Rate", value = snap.refreshRateHz.value?.let { "${it.toInt()} Hz" } ?: "Unavailable", provenance = snap.refreshRateHz.provenance)
                    MetricDetailRow(label = "Game FPS", value = snap.fps.value?.let { "${it.toInt()} fps" } ?: "Unavailable", provenance = snap.fps.provenance)
                }
            }
        }
    }
}

/**
 * Optimization zone — quick profile toggles.
 */
@Composable
private fun OptimizationZone(
    currentMode: PerformanceMode,
    onModeChange: (PerformanceMode) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Performance Profile",
                    style = NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                )
                PerformanceMode.values().forEach { mode ->
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = mode.label,
                            style = NexosTypography.BodyMedium,
                            color = NexosColors.TextOnSurface,
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
                        if (currentMode == mode) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Active",
                                tint = NexosColors.Success,
                            )
                        }
                        ElectricButton(
                            onClick = { onModeChange(mode) },
                            text = "Select",
                            modifier = Modifier.width(70.dp).height(32.dp),
                            enabled = currentMode != mode,
                        )
                    }
                    HorizontalDivider(
                        color = NexosColors.GlassStrokeSoft,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

/**
 * Tools zone — gaming shortcuts.
 */
@Composable
private fun ToolsZone() {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        GlassCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Gaming Tools",
                    style = NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                )
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ElectricButton(
                        onClick = { /* screenshot */ },
                        text = "Screenshot",
                        modifier = Modifier.weight(1f),
                    )
                    ElectricButton(
                        onClick = { /* screen record */ },
                        text = "Record",
                        modifier = Modifier.weight(1f),
                    )
                    ElectricButton(
                        onClick = { /* DND */ },
                        text = "DND",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * Stats zone — session summary.
 */
@Composable
private fun StatsZone(
    sessionStats: SessionStats?,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        sessionStats?.let { stats ->
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Session Statistics",
                        style = NexosTypography.HeadlineSmall,
                        color = NexosColors.TextDim,
                    )
                    StatRow(label = "Game", value = stats.gameName)
                    StatRow(label = "Duration", value = "${stats.durationSeconds / 60}m ${stats.durationSeconds % 60}s")
                    StatRow(label = "Avg CPU", value = stats.avgCpuPercent?.let { "${it.toInt()}%" } ?: "--")
                    StatRow(label = "Avg GPU", value = stats.avgGpuPercent?.let { "${it.toInt()}%" } ?: "--")
                    StatRow(label = "Avg RAM", value = stats.avgRamPercent?.let { "${it.toInt()}%" } ?: "--")
                    StatRow(label = "Max Temp", value = stats.maxTemperatureCelsius?.let { "${it.toInt()}°C" } ?: "--")
                    StatRow(label = "Avg FPS", value = stats.avgFps?.let { "${it.toInt()} fps" } ?: "--")
                    StatRow(label = "Profile", value = stats.activeProfile.label)
                }
            }
        } ?: run {
            Text(
                text = "No session data yet. Start a gaming session to see stats.",
                style = NexosTypography.BodyMedium,
                color = NexosColors.TextSoft,
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
        }
    }
}

/**
 * VitalRow — a single system vital reading.
 */
@Composable
private fun VitalRow(label: String, value: String, unit: String = "") {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = NexosTypography.BodyMedium,
            color = NexosColors.TextDim,
            modifier = Modifier.width(70.dp),
        )
        Text(
            text = "$value$unit",
            style = NexosTypography.MonoMedium,
            color = NexosColors.TextOnSurface,
        )
    }
}

/**
 * MetricDetailRow — a detailed metric with provenance tag.
 */
@Composable
private fun MetricDetailRow(
    label: String,
    value: String,
    provenance: com.nexos.app.deviceintelligence.model.DataProvenance,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = NexosTypography.BodyMedium,
            color = NexosColors.TextDim,
            modifier = Modifier.width(110.dp),
        )
        Text(
            text = value,
            style = NexosTypography.MonoMedium,
            color = NexosColors.TextOnSurface,
        )
        Text(
            text = provenanceTag(provenance),
            style = NexosTypography.LabelSmall,
            color = NexosColors.TextSoft,
        )
    }
}

/**
 * StatRow — a session statistics row.
 */
@Composable
private fun StatRow(label: String, value: String) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = NexosTypography.BodyMedium,
            color = NexosColors.TextDim,
            modifier = Modifier.width(90.dp),
        )
        Text(
            text = value,
            style = NexosTypography.MonoMedium,
            color = NexosColors.TextOnSurface,
        )
    }
}

/**
 * Format session seconds as MM:SS.
 */
private fun formatSessionTime(seconds: Long): String {
    val m = seconds / 60
    val s = seconds % 60
    return "$m:${if (s < 10) "0$s" else s}"
}

/**
 * Provenance tag for display.
 */
private fun provenanceTag(provenance: com.nexos.app.deviceintelligence.model.DataProvenance): String {
    return when (provenance) {
        com.nexos.app.deviceintelligence.model.DataProvenance.MEASURED -> "[measured]"
        com.nexos.app.deviceintelligence.model.DataProvenance.SYSTEM_REPORTED -> "[system]"
        com.nexos.app.deviceintelligence.model.DataProvenance.ESTIMATED -> "[estimated]"
        com.nexos.app.deviceintelligence.model.DataProvenance.UNAVAILABLE -> "[unavailable]"
    }
}