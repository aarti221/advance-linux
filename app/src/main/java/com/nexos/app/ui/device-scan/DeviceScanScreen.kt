package com.nexos.app.ui.device.scan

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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexos.app.util.viewModelFactory
import com.nexos.app.deviceintelligence.ScanStage
import com.nexos.app.deviceintelligence.model.DataProvenance
import com.nexos.app.deviceintelligence.model.DeviceProfile
import com.nexos.app.deviceintelligence.model.TelemetryMetric
import com.nexos.app.deviceintelligence.model.ThermalState
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography
import com.nexos.app.design.components.ElectricButton
import com.nexos.app.design.components.GlassCard
import com.nexos.app.design.components.GlassSurface
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceScanScreen(
    modifier: Modifier = Modifier,
    onScanComplete: () -> Unit = {},
) {
    val context: Context = LocalContext.current
    val viewModel: DeviceScanViewModel = viewModel(
        factory = viewModelFactory { DeviceScanViewModel.create(context) }
    )

    val isScanning by viewModel.isScanning.collectAsState()
    val currentStage by viewModel.currentStage.collectAsState()
    val stageFindings by viewModel.stageFindings.collectAsState()
    val profile by viewModel.profile.collectAsState()
    val scanError by viewModel.scanError.collectAsState()

    val allStages = ScanStage.values().sortedBy { it.id }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        // Header
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.IconButton(
                onClick = { /* back handled by navigation */ },
                enabled = false,
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = null,
                )
            }
            Column {
                Text(
                    text = "Device Intelligence Scan",
                    style = NexosTypography.HeadlineMedium,
                    color = NexosColors.TextOnSurface,
                )
                Text(
                    text = "Analyzing your device capabilities",
                    style = NexosTypography.BodySmall,
                    color = NexosColors.TextDim,
                )
            }
        }

        // Progress: completed / total
        val completedCount = allStages.count { it.id < (currentStage?.id ?: 1) }
        Text(
            text = "$completedCount / ${allStages.size} stages",
            style = NexosTypography.LabelMedium,
            color = NexosColors.Primary,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        // Stage list
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
        ) {
            items(
                items = allStages,
                key = { it.id },
            ) { stage ->
                StageRow(
                    stage = stage,
                    isActive = currentStage?.id == stage.id,
                    isCompleted = stage.id < (currentStage?.id ?: 1),
                    findings = if (currentStage?.id == stage.id) stageFindings else emptyMap(),
                )
            }
        }

        // Error
        scanError?.let { error ->
            GlassCard {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "Scan error: $error",
                        style = NexosTypography.BodySmall,
                        color = NexosColors.Critical,
                    )
                }
            }
        }

        // Profile summary when complete
        profile?.let { p ->
            GlassCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Scan Complete",
                        style = NexosTypography.HeadlineSmall,
                        color = NexosColors.Success,
                    )
                    Text(
                        text = "Device: ${p.model.value ?: "unknown"}",
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextOnSurface,
                    )
                    Text(
                        text = "Recommended profile: ${viewModel.recommendedProfileLabel()}",
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextOnSurface,
                    )
                    Text(
                        text = "Shizuku: ${if (p.shizukuAvailable.value == true) "Available" else "Unavailable"}",
                        style = NexosTypography.BodySmall,
                        color = NexosColors.TextSoft,
                    )
                }
            }

            ElectricButton(
                onClick = onScanComplete,
                text = "Continue to Home",
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                enabled = !isScanning,
            )
        }

        if (profile == null && !isScanning && scanError == null) {
            ElectricButton(
                onClick = { viewModel.startScan() },
                text = "Start Device Scan",
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
            )
        }
    }
}

/**
 * StageRow — shows a single scan stage with status icon and findings.
 */
@Composable
private fun StageRow(
    stage: ScanStage,
    isActive: Boolean,
    isCompleted: Boolean,
    findings: Map<String, String>,
) {
    val icon = when {
        isCompleted -> Icons.Default.CheckCircle
        isActive -> Icons.Default.HourglassEmpty
        else -> Icons.Default.RadioButtonUnchecked
    }
    val iconColor = when {
        isCompleted -> NexosColors.Success
        isActive -> NexosColors.Primary
        else -> NexosColors.TextSoft
    }

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        cornerDp = 12.dp,
        fillAlpha = if (isActive) 0.10f else 0.04f,
        strokeAlpha = if (isActive) 0.30f else 0.10f,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(20.dp),
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = stage.title,
                    style = NexosTypography.BodyMedium,
                    color = if (isActive) NexosColors.TextOnSurface else NexosColors.TextDim,
                )
                Text(
                    text = stage.description,
                    style = NexosTypography.LabelSmall,
                    color = NexosColors.TextSoft,
                    maxLines = 2,
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

            // Show first finding if available
            val firstFinding = findings.entries.firstOrNull()
            if (firstFinding != null && firstFinding.value.isNotBlank()) {
                Text(
                    text = "${firstFinding.key}: ${firstFinding.value}",
                    style = NexosTypography.MonoMedium.copy(
                        fontSize = 11.sp,
                        color = NexosColors.TextSoft,
                    ),
                    maxLines = 2,
                )
            }
        }
    }
}

/**
 * Formats a TelemetryMetric value for display with provenance tag.
 */
@Composable
fun MetricRow(
    label: String,
    metric: TelemetryMetric<*>,
    unit: String = "",
) {
    val displayValue = when {
        metric.available && metric.value != null -> "${metric.value}$unit ${provenanceTag(metric.provenance)}"
        !metric.available -> "-- ${provenanceTag(metric.provenance, unavailable = true)}"
        else -> "--"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = NexosTypography.BodyMedium,
            color = NexosColors.TextDim,
            modifier = Modifier.width(120.dp),
        )
        Text(
            text = displayValue,
            style = NexosTypography.MonoMedium,
            color = if (metric.available) NexosColors.TextOnSurface else NexosColors.TextSoft,
        )
    }
}

private fun provenanceTag(
    provenance: DataProvenance,
    unavailable: Boolean = false
): String {
    return when {
        unavailable -> " [unavailable]"
        provenance == DataProvenance.MEASURED -> " [measured]"
        provenance == DataProvenance.SYSTEM_REPORTED -> " [system]"
        provenance == DataProvenance.ESTIMATED -> " [estimated]"
        else -> " [unavailable]"
    }
}
