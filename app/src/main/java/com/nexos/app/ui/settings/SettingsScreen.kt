package com.nexos.app.ui.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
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
import com.nexos.app.navigation.Route
import com.nexos.app.settings.SettingsViewModel
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
    onNavigateTo: (route: String) -> Unit = {},
) {
    val context: Context = LocalContext.current
    val viewModel: SettingsViewModel = viewModel(
        factory = viewModelFactory { SettingsViewModel.create(context) }
    )

    val theme by viewModel.theme.collectAsState()
    val hapticsEnabled by viewModel.hapticsEnabled.collectAsState()
    val reducedMotion by viewModel.reducedMotion.collectAsState()
    val defaultProfile by viewModel.defaultProfile.collectAsState()
    val autoOptimize by viewModel.autoOptimize.collectAsState()
    val enhancedMode by viewModel.enhancedMode.collectAsState()
    val overlayEnabled by viewModel.overlayEnabled.collectAsState()
    val overlayAlpha by viewModel.overlayAlpha.collectAsState()
    val gamingNotifications by viewModel.gamingNotifications.collectAsState()
    val thermalAlerts by viewModel.thermalAlerts.collectAsState()
    val autoCheckUpdates by viewModel.autoCheckUpdates.collectAsState()

    val packageName = context.packageName
    val versionName = try {
        context.packageManager.getPackageInfo(packageName, 0).versionName
    } catch (e: PackageManager.NameNotFoundException) {
        "1.0.0"
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "Settings", style = NexosTypography.HeadlineMedium) },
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
            // ── General ──
            SettingsSection(title = "General") {
                SettingRow(
                    title = "Theme",
                    subtitle = "Dark (system follows system setting)",
                    trailingText = "Dark",
                    onClick = {},
                )
                SettingToggle(
                    title = "Haptic Feedback",
                    subtitle = "Vibration on button presses",
                    checked = hapticsEnabled,
                    onCheckedChange = { viewModel.setHapticsEnabled(it) },
                )
                SettingToggle(
                    title = "Reduced Motion",
                    subtitle = "Disable animations for accessibility",
                    checked = reducedMotion,
                    onCheckedChange = { viewModel.setReducedMotion(it) },
                )
            }

            // ── Game Library ──
            SettingsSection(title = "Game Library") {
                SettingRow(
                    title = "Automatic Game Detection",
                    subtitle = "Scan installed apps for games",
                    trailingText = "On",
                    onClick = {},
                )
                SettingRow(
                    title = "Sort By",
                    subtitle = "Name, last played, or recently added",
                    trailingText = "Name",
                    onClick = {},
                )
            }

            // ── Performance ──
            SettingsSection(title = "Performance") {
                SettingRow(
                    title = "Default Profile",
                    subtitle = "Standard / Balanced / Performance / Custom",
                    trailingText = defaultProfile,
                    onClick = {},
                )
                SettingToggle(
                    title = "Auto-Optimize on Launch",
                    subtitle = "Apply optimizations when a game starts",
                    checked = autoOptimize,
                    onCheckedChange = { viewModel.setAutoOptimize(it) },
                )
                SettingToggle(
                    title = "Restore After Gaming",
                    subtitle = "Restore previous settings when session ends",
                    checked = true,
                    onCheckedChange = {},
                )
                SettingToggle(
                    title = "Thermal Warnings",
                    subtitle = "Warn when device temperature is high",
                    checked = thermalAlerts,
                    onCheckedChange = { viewModel.setThermalAlerts(it) },
                )
                SettingToggle(
                    title = "Battery Warnings",
                    subtitle = "Warn when battery is low during gaming",
                    checked = true,
                    onCheckedChange = {},
                )
            }

            // ── Shizuku ──
            SettingsSection(title = "Shizuku") {
                SettingToggle(
                    title = "Enhanced Mode",
                    subtitle = "Use Shizuku for privileged operations (optional)",
                    checked = enhancedMode,
                    onCheckedChange = { viewModel.setEnhancedMode(it) },
                )
                SettingRow(
                    title = "Shizuku Setup",
                    subtitle = "Connect, permission, troubleshooting",
                    trailingText = "Setup",
                    onClick = { onNavigateTo(Route.ShizukuSetup) },
                )
            }

            // ── Overlay ──
            SettingsSection(title = "Floating Overlay") {
                SettingToggle(
                    title = "Enable Overlay",
                    subtitle = "Show floating gaming metrics during gameplay",
                    checked = overlayEnabled,
                    onCheckedChange = { viewModel.setOverlayEnabled(it) },
                )
                SettingRow(
                    title = "Overlay Settings",
                    subtitle = "Position, transparency, size, auto-hide",
                    trailingText = "Settings",
                    onClick = { onNavigateTo(Route.OverlaySettings) },
                )
            }

            // ── Monitoring ──
            SettingsSection(title = "Monitoring") {
                SettingRow(
                    title = "Sampling Frequency",
                    subtitle = "Idle / Active / Intensive",
                    trailingText = "Active",
                    onClick = {},
                )
                SettingRow(
                    title = "Graph History",
                    subtitle = "How long to keep performance history",
                    trailingText = "5 minutes",
                    onClick = {},
                )
            }

            // ── Dashboard ──
            SettingsSection(title = "Landscape Dashboard") {
                SettingToggle(
                    title = "Auto-Enter Landscape",
                    subtitle = "Switch to dashboard when a game launches",
                    checked = false,
                    onCheckedChange = {},
                )
            }

            // ── Notifications ──
            SettingsSection(title = "Notifications") {
                SettingToggle(
                    title = "Gaming Notifications",
                    subtitle = "Session start/end alerts",
                    checked = gamingNotifications,
                    onCheckedChange = { viewModel.setGamingNotifications(it) },
                )
                SettingToggle(
                    title = "Session Summaries",
                    subtitle = "Show stats after gaming sessions",
                    checked = true,
                    onCheckedChange = {},
                )
                SettingToggle(
                    title = "Thermal Alerts",
                    subtitle = "Alert when device overheats",
                    checked = thermalAlerts,
                    onCheckedChange = { viewModel.setThermalAlerts(it) },
                )
            }

            // ── Updates ──
            SettingsSection(title = "Updates") {
                SettingRow(
                    title = "Check for Updates",
                    subtitle = "Current version: $versionName",
                    trailingText = "Check Now",
                    onClick = { onNavigateTo(Route.Updates) },
                )
                SettingToggle(
                    title = "Auto-Check Updates",
                    subtitle = "Check for new versions automatically",
                    checked = autoCheckUpdates,
                    onCheckedChange = { viewModel.setAutoCheckUpdates(it) },
                )
            }

            // ── About ──
            SettingsSection(title = "About") {
                SettingRow(
                    title = "About Nexos",
                    subtitle = "Version, license, privacy, diagnostics",
                    trailingText = "Info",
                    onClick = {},
                )
            }

            // Version footer
            GlassSurface(
                modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                cornerDp = 12.dp,
                fillAlpha = 0.04f,
                strokeAlpha = 0.10f,
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Nexos v$versionName",
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.TextSoft,
                    )
                    Text(
                        text = "MIT License · Built with Jetpack Compose",
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.TextSoft,
                    )
                }
            }
        }
    }
}

/**
 * SettingsSection — a labeled group of settings rows.
 */
@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
    ) {
        Text(
            text = title,
            style = NexosTypography.LabelSmall,
            color = NexosColors.Primary,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        GlassCard {
            content()
        }
    }
}

/**
 * SettingRow — a settings row with a value and onClick.
 */
@Composable
private fun SettingRow(
    title: String,
    subtitle: String,
    trailingText: String,
    onClick: () -> Unit,
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
            .clickable(onClick = onClick),
        cornerDp = 12.dp,
        fillAlpha = 0.05f,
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
                    text = title,
                    style = NexosTypography.BodyMedium,
                    color = NexosColors.TextOnSurface,
                )
                Text(
                    text = subtitle,
                    style = NexosTypography.BodySmall,
                    color = NexosColors.TextDim,
                    maxLines = 2,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = trailingText,
                style = NexosTypography.LabelMedium,
                color = NexosColors.Primary,
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Next",
                tint = NexosColors.TextSoft,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * SettingToggle — a settings row with a toggle switch.
 */
@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        cornerDp = 12.dp,
        fillAlpha = 0.05f,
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
                    text = title,
                    style = NexosTypography.BodyMedium,
                    color = NexosColors.TextOnSurface,
                )
                Text(
                    text = subtitle,
                    style = NexosTypography.BodySmall,
                    color = NexosColors.TextDim,
                    maxLines = 2,
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
        }
    }
}

/**
 * Spacer — horizontal weight spacer.
 */
@Composable
private fun Spacer(modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Spacer(modifier = modifier)
}

/**
 * Opens the GitHub Releases page for manual update check.
 */
fun Context.openUpdatesPage() {
    val url = "https://github.com/aarti221/advance-linux/releases"
    val intent = Intent(Intent.ACTION_VIEW).apply {
        data = Uri.parse(url)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    startActivity(intent)
}
