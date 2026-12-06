package com.nexos.app.ui.home

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexos.app.util.viewModelFactory
import com.nexos.app.core.model.DeviceStatus
import com.nexos.app.core.model.PerformanceMode
import com.nexos.app.database.model.GameUiModel
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography
import com.nexos.app.design.components.ElectricButton
import com.nexos.app.design.components.GlassCard
import com.nexos.app.design.components.GlassSurface
import com.nexos.app.di.Injection
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onNavigateToLibrary: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToDeviceScan: () -> Unit = {},
) {
    val context: Context = LocalContext.current
    val viewModel: HomeViewModel = viewModel(factory = Injection.viewModelFactory())
    val library: com.nexos.app.ui.library.LibraryViewModel = viewModel(
        factory = viewModelFactory { com.nexos.app.ui.library.LibraryViewModel.create(context) }
    )

    val status by viewModel.deviceStatus.collectAsState()
    val mode by viewModel.performanceMode.collectAsState()
    val shizukuConnected by viewModel.shizukuConnected.collectAsState()
    val games by library.games.collectAsState()

    val recentGames = games.take(5)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = "Nexos",
                    style = com.nexos.app.design.NexosTypography.DisplayMedium,
                    color = NexosColors.Primary,
                )
                Text(
                    text = "Enter the Game. Control the Experience.",
                    style = com.nexos.app.design.NexosTypography.BodySmall,
                    color = NexosColors.TextDim,
                )
            }
            ElectricButton(
                onClick = onNavigateToSettings,
                text = "Settings",
                modifier = Modifier.width(110.dp),
            )
        }

        // Device status card
        GlassCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Device Status",
                    style = com.nexos.app.design.NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricChip(
                        label = "CPU",
                        value = status.cpuUsagePercent?.let { "${it.toInt()}%" } ?: "--",
                    )
                    MetricChip(
                        label = "GPU",
                        value = status.gpuUsagePercent?.let { "${it.toInt()}%" } ?: "--",
                    )
                    MetricChip(
                        label = "RAM",
                        value = status.ramUsedPercent?.let { "${it.toInt()}%" } ?: "--",
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    MetricChip(
                        label = "Temp",
                        value = status.temperatureCelsius?.let { "${it.toInt()}°C" } ?: "--",
                    )
                    MetricChip(
                        label = "Refresh",
                        value = status.refreshRateHz?.let { "${it.toInt()} Hz" } ?: "--",
                    )
                    MetricChip(
                        label = "Shizuku",
                        value = if (shizukuConnected) "Connected" else "Disconnected",
                        valueColor = if (shizukuConnected) NexosColors.Success else NexosColors.TextSoft,
                    )
                }
            }
        }

        // Performance mode card
        GlassCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Performance Mode",
                    style = com.nexos.app.design.NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = mode.label,
                        style = com.nexos.app.design.NexosTypography.BodyLarge,
                        color = NexosColors.Primary,
                    )
                    Text(
                        text = mode.description,
                        style = com.nexos.app.design.NexosTypography.BodySmall,
                        color = NexosColors.TextSoft,
                        maxLines = 2,
                    )
                }

                ElectricButton(
                    onClick = onNavigateToDeviceScan,
                    text = "Device Scan",
                    modifier = Modifier.align(Alignment.End),
                )
            }
        }

        // Quick actions
        GlassCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Quick Optimize",
                    style = com.nexos.app.design.NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                )
                ElectricButton(
                    onClick = { /* apply Standard optimizations */ },
                    text = "Optimize Now",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Recently played
        Text(
            text = "Recently Played",
            style = com.nexos.app.design.NexosTypography.HeadlineSmall,
            color = NexosColors.TextDim,
        )

        if (recentGames.isEmpty()) {
            Text(
                text = "No games yet. Scan for games in the library.",
                style = com.nexos.app.design.NexosTypography.BodySmall,
                color = NexosColors.TextSoft,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = recentGames,
                    key = { it.packageName },
                ) { game: GameUiModel ->
                    GlassSurface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        cornerDp = 12.dp,
                        fillAlpha = 0.04f,
                        strokeAlpha = 0.10f,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = game.name,
                                    style = com.nexos.app.design.NexosTypography.BodyMedium,
                                    color = NexosColors.TextOnSurface,
                                )
                                Text(
                                    text = game.packageName,
                                    style = com.nexos.app.design.NexosTypography.LabelSmall,
                                    color = NexosColors.TextSoft,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricChip(
    label: String,
    value: String,
    valueColor: Color = NexosColors.TextOnSurface,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = com.nexos.app.design.NexosTypography.LabelSmall,
            color = NexosColors.TextSoft,
        )
        Text(
            text = value,
            style = com.nexos.app.design.NexosTypography.MonoMedium,
            color = valueColor,
        )
    }
}
