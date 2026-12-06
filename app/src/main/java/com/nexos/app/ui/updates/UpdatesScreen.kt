package com.nexos.app.ui.updates

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material3.LinearProgressIndicator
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
import com.nexos.app.navigation.Route
import com.nexos.app.updater.UpdateViewModel
import com.nexos.app.updater.model.UpdateCheckResult
import com.nexos.app.updater.model.UpdateStatus
import androidx.compose.material.icons.filled.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesScreen(
    modifier: Modifier = Modifier,
    currentVersionCode: Int = 1,
    currentVersionName: String = "1.0.0",
    onNavigateBack: () -> Unit,
) {
    val context: Context = LocalContext.current
    val viewModel: UpdateViewModel = viewModel(
        factory = viewModelFactory { com.nexos.app.updater.UpdateViewModel.create(context, com.nexos.app.BuildConfig.UPDATE_BASE_URL) }
    )

    val status by viewModel.status.collectAsState()
    val manifest by viewModel.manifest.collectAsState()
    val error by viewModel.error.collectAsState()
    val isChecking by viewModel.isChecking.collectAsState()
    val isDownloading by viewModel.isDownloading.collectAsState()
    val downloadProgress by viewModel.downloadProgress.collectAsState()

    // Wire up install intent callback
    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.onInstallReady = { intent, manifest ->
            context.startActivity(intent)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Updates", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium) },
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
                    containerColor = com.nexos.app.design.NexosColors.Surface,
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
            // Current version
            GlassCard {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Current Version",
                        style = com.nexos.app.design.NexosTypography.LabelSmall,
                        color = com.nexos.app.design.NexosColors.TextDim,
                    )
                    Text(
                        text = "v$currentVersionName ($currentVersionCode)",
                        style = com.nexos.app.design.NexosTypography.BodyMedium,
                        color = com.nexos.app.design.NexosColors.TextOnSurface,
                    )
                }
            }

            // Check / status
            androidx.compose.foundation.layout.Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ElectricButton(
                    onClick = { viewModel.checkForUpdates(currentVersionCode) },
                    text = if (isChecking) "Checking..." else "Check for Updates",
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !isChecking && !isDownloading,
                )
            }

            // Status / error
            when (status) {
                UpdateStatus.UPDATE_AVAILABLE -> {
                    manifest?.let { m ->
                        GlassCard {
                            androidx.compose.foundation.layout.Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Update Available",
                                    style = com.nexos.app.design.NexosTypography.HeadlineSmall,
                                    color = com.nexos.app.design.NexosColors.Success,
                                )
                                Text(
                                    text = "Version ${m.versionName} (${m.versionCode})",
                                    style = com.nexos.app.design.NexosTypography.BodyMedium,
                                    color = com.nexos.app.design.NexosColors.TextOnSurface,
                                )
                                Text(
                                    text = m.releaseNotes,
                                    style = com.nexos.app.design.NexosTypography.BodySmall,
                                    color = com.nexos.app.design.NexosColors.TextDim,
                                    maxLines = 4,
                                )

                                if (isDownloading) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        LinearProgressIndicator(
                                            progress = downloadProgress,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Text(
                                            text = "Downloading... ${(downloadProgress * 100).toInt()}%",
                                            style = com.nexos.app.design.NexosTypography.LabelSmall,
                                            color = com.nexos.app.design.NexosColors.TextSoft,
                                        )
                                        ElectricButton(
                                            onClick = { viewModel.cancelDownload() },
                                            text = "Cancel",
                                            modifier = Modifier.fillMaxWidth(),
                                            enabled = true,
                                        )
                                    }
                                } else {
                                    ElectricButton(
                                        onClick = { viewModel.downloadUpdate(m) },
                                        text = "Download Update",
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
                UpdateStatus.UP_TO_DATE -> {
                    GlassCard {
                        androidx.compose.foundation.layout.Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Up to Date",
                                style = com.nexos.app.design.NexosTypography.BodyMedium,
                                color = com.nexos.app.design.NexosColors.Success,
                            )
                            Text(
                                text = "You're running the latest version.",
                                style = com.nexos.app.design.NexosTypography.BodySmall,
                                color = com.nexos.app.design.NexosColors.TextSoft,
                            )
                        }
                    }
                }
                UpdateStatus.ERROR -> {
                    error?.let { e ->
                        GlassCard {
                            androidx.compose.foundation.layout.Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "Update Check Failed",
                                    style = com.nexos.app.design.NexosTypography.BodyMedium,
                                    color = com.nexos.app.design.NexosColors.Critical,
                                )
                                Text(
                                    text = e,
                                    style = com.nexos.app.design.NexosTypography.BodySmall,
                                    color = com.nexos.app.design.NexosColors.TextDim,
                                    maxLines = 3,
                                )
                                ElectricButton(
                                    onClick = { viewModel.checkForUpdates(currentVersionCode) },
                                    text = "Retry",
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
                else -> {
                    // UNCHECKED - show check button only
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
                        text = "Update Safety",
                        style = com.nexos.app.design.NexosTypography.LabelSmall.copy(color = com.nexos.app.design.NexosColors.Primary),
                    )
                    Text(
                        text = "Updates are downloaded from GitHub Releases over HTTPS. " +
                            "Each APK is verified with SHA-256 before installation. " +
                            "You must confirm installation through Android's package installer. " +
                            "Nexos never silently installs updates.",
                        style = com.nexos.app.design.NexosTypography.BodySmall,
                        color = com.nexos.app.design.NexosColors.TextSoft,
                    )
                }
            }
        }
    }
}
