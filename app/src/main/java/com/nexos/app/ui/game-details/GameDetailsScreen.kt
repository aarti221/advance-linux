package com.nexos.app.ui.game.details

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
import com.nexos.app.core.model.PerformanceMode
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
fun GameDetailsScreen(
    modifier: Modifier = Modifier,
    packageName: String,
    onNavigateBack: () -> Unit,
    onOpenDashboard: () -> Unit = {},
) {
    val context: Context = LocalContext.current
    val viewModel: GameDetailsViewModel = viewModel(
        factory = viewModelFactory { GameDetailsViewModel.create(context, packageName) }
    )

    val game by viewModel.game.collectAsState()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = game?.name ?: packageName) },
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
            if (game == null) {
                Text(
                    text = "Game not found",
                    style = NexosTypography.BodyMedium,
                    color = NexosColors.TextDim,
                )
            } else {
                // Game icon placeholder
                GlassSurface(
                    modifier = Modifier.size(96.dp),
                    cornerDp = 20.dp,
                    fillAlpha = 0.08f,
                    strokeAlpha = 0.16f,
                ) {
                    Icon(
                        imageVector = Icons.Default.Gamepad,
                        contentDescription = "Game icon",
                        tint = NexosColors.Primary,
                        modifier = Modifier.size(40.dp),
                    )
                }

                val gameState = game
                if (gameState != null) {
                    Text(
                        text = gameState.name,
                        style = NexosTypography.HeadlineMedium,
                        color = NexosColors.TextOnSurface,
                        modifier = Modifier.padding(top = 16.dp),
                    )

                    Text(
                        text = "${gameState.category?.capitalize() ?: "App"} • ${if (gameState.isManual) "Manual" else "Detected"}",
                        style = NexosTypography.BodySmall,
                        color = NexosColors.TextSoft,
                    )
                }

                // Performance profile selector
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Performance Profile",
                            style = NexosTypography.HeadlineSmall,
                            color = NexosColors.TextDim,
                        )

                        PerformanceMode.values().forEach { mode ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = mode.label,
                                    style = NexosTypography.BodyMedium,
                                    color = NexosColors.TextOnSurface,
                                )
                                Text(
                                    text = mode.description,
                                    style = NexosTypography.BodySmall,
                                    color = NexosColors.TextSoft,
                                    modifier = Modifier.weight(1f),
                                )
                                if (viewModel.currentProfile.value == mode.label) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Active",
                                        tint = NexosColors.Success,
                                    )
                                }
                            }
                        }
                    }
                }

                // Launch options
                Text(
                    text = "Launch Options",
                    style = NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                    modifier = Modifier.padding(top = 24.dp),
                )

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PerformanceMode.values().forEach { mode ->
                        ElectricButton(
                            onClick = {
                                viewModel.setProfile(mode.label)
                                launchGameWithProfile(context, packageName, mode)
                            },
                            text = "Launch — ${mode.label}",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // Session history placeholder
                GlassCard {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        Text(
                            text = "Session history coming in Milestone 9",
                            style = NexosTypography.BodyMedium,
                            color = NexosColors.TextDim,
                        )
                    }
                }

                // Open Landscape Dashboard
                GlassCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Landscape Dashboard",
                            style = NexosTypography.HeadlineSmall,
                            color = NexosColors.TextDim,
                        )
                        Text(
                            text = "Open the full-screen gaming cockpit with live performance graphs.",
                            style = NexosTypography.BodySmall,
                            color = NexosColors.TextSoft,
                            maxLines = 2,
                        )
                        ElectricButton(
                            onClick = onOpenDashboard,
                            text = "Open Dashboard",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Resolve and fire the launch intent for a package with a given profile.
 * Profile application logic lands in Milestone 4 (optimizer engine).
 */
private fun launchGameWithProfile(
    context: Context,
    packageName: String,
    mode: PerformanceMode,
) {
    val pm = context.packageManager
    val intent = pm.getLaunchIntentForPackage(packageName)
    if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        // Attach profile as an extra so the game (if Nexos-aware) can read it
        intent.putExtra("nexos.profile", mode.label)
        context.startActivity(intent)
    }
}
