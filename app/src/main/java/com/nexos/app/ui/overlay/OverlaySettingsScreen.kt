package com.nexos.app.ui.overlay

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import com.nexos.app.overlay.OverlayPermissionManager
import com.nexos.app.overlay.OverlaySize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.height

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OverlaySettingsScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
) {
    val context: Context = LocalContext.current
    val viewModel: com.nexos.app.overlay.OverlaySettingsViewModel = viewModel(
        factory = viewModelFactory { com.nexos.app.overlay.OverlaySettingsViewModel.create(context) }
    )

    val isPermissionGranted by viewModel.isPermissionGranted.collectAsState()
    val alpha by viewModel.alpha.collectAsState()
    val size by viewModel.size.collectAsState()
    val autoHide by viewModel.autoHide.collectAsState()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Overlay Settings") },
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
            // Permission section
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "Floating Overlay Permission",
                                style = NexosTypography.BodyMedium,
                                color = NexosColors.TextOnSurface,
                            )
                            Text(
                                text = "Required to show the overlay during gameplay",
                                style = NexosTypography.BodySmall,
                                color = NexosColors.TextSoft,
                            )
                        }
                        Switch(
                            checked = isPermissionGranted,
                            onCheckedChange = { /* handled by button below */ },
                        )
                    }

                    if (!isPermissionGranted) {
                        Text(
                            text = viewModel.explanationText(),
                            style = NexosTypography.BodySmall,
                            color = NexosColors.TextDim,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        ElectricButton(
                            onClick = { viewModel.openOverlaySettings() },
                            text = "Grant Overlay Permission",
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    } else {
                        Text(
                            text = "Permission granted. The overlay can now appear over other apps.",
                            style = NexosTypography.BodySmall,
                            color = NexosColors.Success,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }

                    if (isPermissionGranted) {
                        ElectricButton(
                            onClick = { viewModel.startOverlay() },
                            text = "Start Floating Overlay",
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                        ElectricButton(
                            onClick = { viewModel.stopOverlay() },
                            text = "Stop Floating Overlay",
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    }

                    ElectricButton(
                        onClick = { viewModel.refreshPermission() },
                        text = "Refresh Status",
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
            }

            // Transparency
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Overlay Transparency",
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextOnSurface,
                    )
                    Slider(
                        value = alpha,
                        onValueChange = { viewModel.updateAlpha(it) },
                        valueRange = 0.3f..1.0f,
                    )
                    Text(
                        text = "Opacity: ${(alpha * 100).toInt()}%",
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.TextSoft,
                    )
                }
            }

            // Size
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Overlay Size",
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextOnSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OverlaySizeButton(
                            size = OverlaySize.SMALL,
                            current = size,
                            onSelect = { viewModel.updateSize(it) },
                        )
                        OverlaySizeButton(
                            size = OverlaySize.MEDIUM,
                            current = size,
                            onSelect = { viewModel.updateSize(it) },
                        )
                        OverlaySizeButton(
                            size = OverlaySize.LARGE,
                            current = size,
                            onSelect = { viewModel.updateSize(it) },
                        )
                    }
                }
            }

            // Auto-hide
            GlassCard {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Auto-Hide",
                            style = NexosTypography.BodyMedium,
                            color = NexosColors.TextOnSurface,
                        )
                        Switch(
                            checked = autoHide,
                            onCheckedChange = { viewModel.toggleAutoHide() },
                        )
                    }
                    Text(
                        text = "Automatically collapse the overlay after inactivity.",
                        style = NexosTypography.BodySmall,
                        color = NexosColors.TextSoft,
                    )
                }
            }

            // Honesty note
            GlassSurface(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                cornerDp = 12.dp,
                fillAlpha = 0.05f,
                strokeAlpha = 0.10f,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = "Important",
                        style = NexosTypography.LabelSmall.copy(color = NexosColors.Warning),
                    )
                    Text(
                        text = "The overlay cannot appear over secure screens (banking apps, DRM video, " +
                            "incognito browsers) or protected system windows. This is an Android " +
                            "security restriction, not a Nexos limitation.",
                        style = NexosTypography.BodySmall,
                        color = NexosColors.TextSoft,
                    )
                }
            }
        }
    }
}

/**
 * OverlaySizeButton — selectable size option.
 */
@Composable
private fun OverlaySizeButton(
    size: OverlaySize,
    current: OverlaySize,
    onSelect: (OverlaySize) -> Unit,
) {
    val selected = current == size
    GlassSurface(
        modifier = Modifier
            .clickable { onSelect(size) }
            .width(70.dp)
            .height(32.dp),
        cornerDp = 8.dp,
        fillAlpha = if (selected) 0.20f else 0.04f,
        strokeAlpha = if (selected) 0.50f else 0.10f,
    ) {
        Text(
            text = when (size) {
                OverlaySize.SMALL -> "Small"
                OverlaySize.MEDIUM -> "Medium"
                OverlaySize.LARGE -> "Large"
            },
            style = com.nexos.app.design.NexosTypography.LabelSmall,
            color = if (selected) com.nexos.app.design.NexosColors.Primary else com.nexos.app.design.NexosColors.TextSoft,
        )
    }
}
