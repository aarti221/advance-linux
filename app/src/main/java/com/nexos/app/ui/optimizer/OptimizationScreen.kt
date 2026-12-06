package com.nexos.app.ui.optimizer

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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexos.app.util.viewModelFactory
import com.nexos.app.optimization.*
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
fun OptimizationScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
) {
    val context: Context = LocalContext.current
    val viewModel: OptimizationViewModel = viewModel(
        factory = viewModelFactory { OptimizationViewModel.create(context) }
    )

    val operations by viewModel.operations.collectAsState()
    val results by viewModel.results.collectAsState()
    val isApplying by viewModel.isApplying.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    val resultMap = results.associateBy { it.operationId }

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
                onClick = onNavigateBack,
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Back",
                )
            }
            Text(
                text = "Nexos Game Optimizer",
                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                color = NexosColors.TextOnSurface,
            )
        }

        // Status message
        Text(
            text = statusMessage,
            style = NexosTypography.BodySmall,
            color = NexosColors.TextDim,
            modifier = Modifier.padding(top = 8.dp, bottom = 12.dp),
        )

        // One-tap optimize
        ElectricButton(
            onClick = { viewModel.applyAllSupported() },
            text = if (isApplying) "Applying..." else "Apply All Supported",
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            enabled = operations.isNotEmpty() && !isApplying,
        )

        // Operations list
        Text(
            text = "Available Optimizations",
            style = NexosTypography.HeadlineSmall,
            color = NexosColors.TextDim,
        )

        if (operations.isEmpty()) {
            GlassCard {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) {
                    Text(
                        text = "No optimization operations available for this device.",
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextSoft,
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = operations,
                    key = { it.id },
                ) { op ->
                    val result = resultMap[op.id]
                    OptimizationRow(
                        operation = op,
                        result = result,
                        isApplying = isApplying && resultMap.keys.contains(op.id),
                        onApply = { viewModel.applyOperation(op.id) },
                        onRollback = { viewModel.rollbackOperation(op.id) },
                        onConfirmHighRisk = { viewModel.applyOperation(op.id, confirmHighRisk = true) },
                    )
                }
            }
        }

        // Shizuku notice
        val shizukuConnected by viewModel.isShizukuConnected.collectAsState()
        if (!shizukuConnected) {
            GlassSurface(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                cornerDp = 12.dp,
                fillAlpha = 0.05f,
                strokeAlpha = 0.10f,
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        tint = NexosColors.TextSoft,
                        modifier = Modifier.size(20.dp),
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Enhanced Mode",
                            style = NexosTypography.BodySmall.copy(color = NexosColors.Primary),
                        )
                        Text(
                            text = "Modifying optimizations require Shizuku. Connect in Settings → Shizuku.",
                            style = NexosTypography.BodySmall.copy(color = NexosColors.TextSoft),
                            maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}

/**
 * OptimizationRow — a single operation row with apply/rollback buttons.
 */
@Composable
private fun OptimizationRow(
    operation: OptimizationOperation,
    result: OptimizationResult?,
    isApplying: Boolean,
    onApply: () -> Unit,
    onRollback: () -> Unit,
    onConfirmHighRisk: () -> Unit,
) {
    val canApply = operation.classification == OperationClassification.READ_ONLY ||
        result == null || result.status != OperationStatus.APPLIED

    GlassSurface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        cornerDp = 12.dp,
        fillAlpha = 0.05f,
        strokeAlpha = 0.12f,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = operation.friendlyName,
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextOnSurface,
                    )
                    Text(
                        text = operation.description,
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.TextSoft,
                        maxLines = 2,
                    )
                }

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

                // Risk badge
                if (operation.risk == RiskClassification.HIGH) {
                    Text(
                        text = "HIGH RISK",
                        style = NexosTypography.LabelSmall.copy(color = NexosColors.Critical),
                    )
                }

                // Status icon
                when (result?.status) {
                    OperationStatus.APPLIED -> {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Applied",
                            tint = NexosColors.Success,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    OperationStatus.FAILED -> {
                        Icon(
                            imageVector = Icons.Default.Error,
                            contentDescription = "Failed",
                            tint = NexosColors.Critical,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    OperationStatus.UNSUPPORTED,
                    OperationStatus.PERMISSION_REQUIRED,
                    OperationStatus.SKIPPED -> {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Not applied",
                            tint = NexosColors.TextSoft,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    null -> {}
                }
            }

            // Result detail
            result?.let { r ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when {
                            r.applied -> "Applied"
                            r.status == OperationStatus.UNSUPPORTED -> "Unsupported"
                            r.status == OperationStatus.PERMISSION_REQUIRED -> "Permission required"
                            r.status == OperationStatus.SKIPPED -> "Skipped"
                            else -> "Not applied"
                        },
                        style = NexosTypography.LabelSmall,
                        color = if (r.applied) NexosColors.Success else NexosColors.TextSoft,
                    )
                    r.reason?.let {
                        Text(
                            text = " — $it",
                            style = NexosTypography.LabelSmall,
                            color = NexosColors.TextSoft,
                        )
                    }
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (operation.risk == RiskClassification.HIGH) {
                    ElectricButton(
                        onClick = onConfirmHighRisk,
                        text = "Confirm & Apply",
                        modifier = Modifier.width(110.dp),
                        enabled = !isApplying,
                    )
                } else if (canApply) {
                    ElectricButton(
                        onClick = onApply,
                        text = "Apply",
                        modifier = Modifier.width(70.dp),
                        enabled = !isApplying,
                    )
                }

                if (result?.rollbackAvailable == true && result?.applied == true) {
                    ElectricButton(
                        onClick = onRollback,
                        text = "Rollback",
                        modifier = Modifier.width(80.dp),
                        enabled = !isApplying,
                    )
                }
            }
        }
    }
}
