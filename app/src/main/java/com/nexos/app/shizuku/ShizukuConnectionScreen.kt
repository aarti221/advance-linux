package com.nexos.app.shizuku

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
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
fun ShizukuConnectionScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
) {
    val context: Context = LocalContext.current
    val viewModel: ShizukuConnectionViewModel = viewModel(
        factory = viewModelFactory { ShizukuConnectionViewModel.create(context) }
    )

    val isInstalled by viewModel.isInstalled.collectAsState()
    val isServiceRunning by viewModel.isServiceRunning.collectAsState()
    val isPermissionGranted by viewModel.isPermissionGranted.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Shizuku Setup") },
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
            // Status card
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Shizuku Status",
                                style = NexosTypography.HeadlineSmall,
                                color = NexosColors.TextDim,
                            )
                            Text(
                                text = statusMessage,
                                style = NexosTypography.BodyMedium,
                                color = NexosColors.TextOnSurface,
                            )
                        }
                        val connected = connectionState == ConnectionState.CONNECTED
                        Icon(
                            imageVector = if (connected) Icons.Default.CheckCircle else Icons.Default.CloudOff,
                            contentDescription = "Shizuku connection",
                            tint = if (connected) NexosColors.Success else NexosColors.TextSoft,
                            modifier = Modifier.size(32.dp),
                        )
                    }

                    // Detail rows
                    StatusRow(label = "Installed", value = isInstalled.toString(), active = isInstalled)
                    StatusRow(label = "Service Running", value = isServiceRunning.toString(), active = isServiceRunning)
                    StatusRow(label = "Permission Granted", value = isPermissionGranted.toString(), active = isPermissionGranted)
                }
            }

            // Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (connectionState != ConnectionState.CONNECTED) {
                    ElectricButton(
                        onClick = { viewModel.connect() },
                        text = "Connect to Shizuku",
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isInstalled,
                    )
                } else {
                    ElectricButton(
                        onClick = { viewModel.disconnect() },
                        text = "Disconnect",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!isInstalled) {
                    ElectricButton(
                        onClick = { viewModel.openShizukuSettings() },
                        text = "Install Shizuku",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                if (!isPermissionGranted && isInstalled) {
                    ElectricButton(
                        onClick = { viewModel.openShizukuSettings() },
                        text = "Grant Permission in Shizuku App",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                ElectricButton(
                    onClick = { viewModel.refresh() },
                    text = "Refresh Status",
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Standard vs Enhanced note
            GlassSurface(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                cornerDp = 12.dp,
                fillAlpha = 0.05f,
                strokeAlpha = 0.10f,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Standard vs Enhanced Mode",
                        style = NexosTypography.HeadlineSmall,
                        color = NexosColors.Primary,
                    )
                    Text(
                        text = "Standard mode works without Shizuku using normal Android APIs. " +
                            "Enhanced mode uses Shizuku for authorized privileged operations. " +
                            "Shizuku is optional — Nexos launches and runs games without it.",
                        style = NexosTypography.BodySmall,
                        color = NexosColors.TextDim,
                    )
                }
            }

            // Troubleshooting
            if (connectionState != ConnectionState.CONNECTED && isInstalled) {
                Text(
                    text = "Troubleshooting",
                    style = NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = viewModel.troubleshootingSteps(),
                        key = { it },
                    ) { step ->
                        GlassSurface(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                            cornerDp = 8.dp,
                            fillAlpha = 0.03f,
                            strokeAlpha = 0.08f,
                        ) {
                            Text(
                                text = "• $step",
                                style = NexosTypography.BodySmall,
                                color = NexosColors.TextSoft,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * StatusRow — a single Shizuku status indicator row.
 */
@Composable
private fun StatusRow(label: String, value: String, active: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = NexosTypography.BodyMedium,
            color = NexosColors.TextSoft,
            modifier = Modifier.width(140.dp),
        )
        Text(
            text = value,
            style = NexosTypography.MonoMedium,
            color = if (active) NexosColors.Success else NexosColors.TextDim,
        )
    }
}
