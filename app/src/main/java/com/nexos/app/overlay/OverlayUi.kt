package com.nexos.app.overlay

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexos.app.util.viewModelFactory
import com.nexos.app.core.model.PerformanceMode
import com.nexos.app.monitoring.model.DataProvenance
import com.nexos.app.monitoring.model.MonitoringSnapshot
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography
import com.nexos.app.design.components.GlassSurface
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlayUi(
    modifier: Modifier = Modifier,
    onClose: () -> Unit,
) {
    val context: Context = LocalContext.current
    val viewModel: OverlayViewModel = viewModel(
        factory = viewModelFactory { OverlayViewModel.create(context) }
    )

    val isExpanded by viewModel.isExpanded.collectAsState()
    val overlayX by viewModel.overlayX.collectAsState()
    val overlayY by viewModel.overlayY.collectAsState()
    val alpha by viewModel.alpha.collectAsState()
    val size by viewModel.size.collectAsState()
    val snapshot by viewModel.snapshot.collectAsState()
    val currentMode by viewModel.currentMode.collectAsState()
    val isMonitoring by viewModel.isMonitoring.collectAsState()

    // Start monitoring when overlay is created
    LaunchedEffect(Unit) {
        viewModel.startMonitoring()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures { _, dragAmount ->
                    viewModel.updatePosition(
                        (overlayX + dragAmount.x).coerceIn(0f, 900f),
                        (overlayY + dragAmount.y).coerceIn(0f, 900f)
                    )
                }
            },
    ) {
        // Floating handle (collapsed state) - always visible
        NexusHandle(
            onToggle = { viewModel.toggleExpanded() },
            isMonitoring = isMonitoring,
        )

        // Expanded panel
        if (isExpanded) {
            OverlayPanel(
                snapshot = snapshot,
                currentMode = currentMode,
                onModeChange = { viewModel.setMode(it) },
                onClose = { viewModel.collapse() },
                alpha = alpha,
                size = size,
            )
        }
    }
}

/**
 * NexusHandle — small floating handle for the collapsed overlay.
 */
@Composable
private fun NexusHandle(
    onToggle: () -> Unit,
    isMonitoring: Boolean,
) {
    GlassSurface(
        modifier = Modifier
            .size(56.dp)
            .clickable(onToggle),
        cornerDp = 28.dp,
        fillAlpha = 0.85f,
        strokeAlpha = 0.5f,
    ) {
        Column(
            modifier = androidx.compose.foundation.layout.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Gamepad,
                contentDescription = "Nexos overlay",
                tint = NexosColors.Primary,
                modifier = androidx.compose.foundation.layout.size(24.dp),
            )
            if (isMonitoring) {
                Box(
                    modifier = androidx.compose.foundation.layout.size(6.dp)
                        .background(
                            color = NexosColors.Success,
                            shape = androidx.compose.foundation.shape.CircleShape
                        ),
                )
            }
        }
    }
}

/**
 * OverlayPanel — expanded overlay with metrics and quick controls.
 */
@Composable
private fun OverlayPanel(
    snapshot: MonitoringSnapshot?,
    currentMode: PerformanceMode,
    onModeChange: (PerformanceMode) -> Unit,
    onClose: () -> Unit,
    alpha: Float,
    size: OverlaySize,
) {
    GlassSurface(
        modifier = Modifier
            .width(size.widthDp.dp)
            .padding(12.dp)
            .alpha(alpha),
        cornerDp = 16.dp,
        fillAlpha = 0.85f,
        strokeAlpha = 0.4f,
    ) {
        Column(
            modifier = androidx.compose.foundation.layout.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Nexos Overlay",
                    style = NexosTypography.LabelMedium,
                    color = NexosColors.Primary,
                )
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = NexosColors.TextSoft,
                    modifier = Modifier.clickable(onClose),
                    size = 20.dp,
                )
            }

            // Metrics grid
            MetricRow(label = "CPU", value = cpuValue(snapshot), provenance = cpuProvenance(snapshot))
            MetricRow(label = "GPU", value = gpuValue(snapshot), provenance = gpuProvenance(snapshot))
            MetricRow(label = "RAM", value = ramValue(snapshot), provenance = ramProvenance(snapshot))
            MetricRow(label = "Temp", value = tempValue(snapshot), provenance = tempProvenance(snapshot))
            MetricRow(label = "Battery", value = batteryValue(snapshot), provenance = batteryProvenance(snapshot))

            androidx.compose.foundation.layout.Divider(
                color = NexosColors.GlassStrokeSoft,
                modifier = Modifier.fillMaxWidth(),
            )

            // Quick controls
            Text(
                text = "Quick Controls",
                style = NexosTypography.LabelSmall,
                color = NexosColors.TextDim,
            )

            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickControlButton(
                    label = currentMode.label,
                    onClick = { /* cycle modes handled by parent */ },
                    active = true,
                )
                QuickControlButton(
                    label = "DND",
                    onClick = { /* toggle DND */ },
                    active = false,
                )
                QuickControlButton(
                    label = "Cap",
                    onClick = { /* screenshot */ },
                    active = false,
                )
            }

            // Mode switcher
            PerformanceModeRow(
                currentMode = currentMode,
                onModeChange = onModeChange,
            )

            // Settings link
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Overlay Settings",
                    style = NexosTypography.LabelSmall,
                    color = NexosColors.Primary,
                )
            }
        }
    }
}

/**
 * MetricRow — a single overlay metric row.
 */
@Composable
private fun MetricRow(
    label: String,
    value: String,
    provenance: DataProvenance,
) {
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = NexosTypography.LabelMedium,
            color = NexosColors.TextDim,
            modifier = Modifier.width(32.dp),
        )
        Text(
            text = value,
            style = NexosTypography.MonoMedium,
            color = NexosColors.TextOnSurface,
        )
        Text(
            text = provenanceTag(provenance),
            style = NexosTypography.LabelSmall.copy(fontSize = 8.sp),
            color = NexosColors.TextSoft,
        )
    }
}

/**
 * PerformanceModeRow — mode selector in overlay.
 */
@Composable
private fun PerformanceModeRow(
    currentMode: PerformanceMode,
    onModeChange: (PerformanceMode) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "Performance Mode",
            style = NexosTypography.LabelSmall,
            color = NexosColors.TextDim,
        )
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PerformanceMode.values().forEach { mode ->
                QuickControlButton(
                    label = mode.label.take(1).uppercase(),
                    onClick = { onModeChange(mode) },
                    active = currentMode == mode,
                )
            }
        }
    }
}

/**
 * QuickControlButton — small round button for overlay controls.
 */
@Composable
private fun QuickControlButton(
    label: String,
    onClick: () -> Unit,
    active: Boolean = false,
) {
    GlassSurface(
        modifier = Modifier
            .clickable(onClick)
            .size(40.dp),
        cornerDp = 12.dp,
        fillAlpha = if (active) 0.30f else 0.10f,
        strokeAlpha = if (active) 0.6f else 0.15f,
    ) {
        Text(
            text = label,
            style = NexosTypography.LabelSmall.copy(fontSize = 10.sp),
            color = if (active) NexosColors.Primary else NexosColors.TextSoft,
        )
    }
}

/**
 * Helper functions to extract values from snapshot.
 */
private fun cpuValue(snapshot: MonitoringSnapshot?): String {
    return snapshot?.cpuUsagePercent?.value?.let { "${it.toInt()}%" } ?: "--"
}
private fun cpuProvenance(snapshot: MonitoringSnapshot?): DataProvenance {
    return snapshot?.cpuUsagePercent?.provenance ?: DataProvenance.UNAVAILABLE
}
private fun gpuValue(snapshot: MonitoringSnapshot?): String {
    return snapshot?.gpuUsagePercent?.value?.let { "${it.toInt()}%" } ?: "--"
}
private fun gpuProvenance(snapshot: MonitoringSnapshot?): DataProvenance {
    return snapshot?.gpuUsagePercent?.provenance ?: DataProvenance.UNAVAILABLE
}
private fun ramValue(snapshot: MonitoringSnapshot?): String {
    return snapshot?.ramUsagePercent?.value?.let { "${it.toInt()}%" } ?: "--"
}
private fun ramProvenance(snapshot: MonitoringSnapshot?): DataProvenance {
    return snapshot?.ramUsagePercent?.provenance ?: DataProvenance.UNAVAILABLE
}
private fun tempValue(snapshot: MonitoringSnapshot?): String {
    return snapshot?.deviceTemperatureCelsius?.value?.let { "${it.toInt()}°C" } ?: "--"
}
private fun tempProvenance(snapshot: MonitoringSnapshot?): DataProvenance {
    return snapshot?.deviceTemperatureCelsius?.provenance ?: DataProvenance.UNAVAILABLE
}
private fun batteryValue(snapshot: MonitoringSnapshot?): String {
    return snapshot?.batteryLevelPercent?.value?.let { "${it}%" } ?: "--"
}
private fun batteryProvenance(snapshot: MonitoringSnapshot?): DataProvenance {
    return snapshot?.batteryLevelPercent?.provenance ?: DataProvenance.UNAVAILABLE
}
private fun provenanceTag(provenance: DataProvenance): String {
    return when (provenance) {
        DataProvenance.MEASURED -> "[m]"
        DataProvenance.SYSTEM_REPORTED -> "[s]"
        DataProvenance.ESTIMATED -> "[e]"
        DataProvenance.UNAVAILABLE -> "[-]"
    }
}
