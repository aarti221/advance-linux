package com.nexos.app.ui.permissions

import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nexos.app.util.viewModelFactory
import com.nexos.app.permissions.PermissionItem
import com.nexos.app.permissions.PermissionManagerViewModel
import com.nexos.app.permissions.PermissionStatus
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
fun PermissionManagerScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
) {
    val context: Context = LocalContext.current
    val viewModel: PermissionManagerViewModel = viewModel(
        factory = viewModelFactory { PermissionManagerViewModel.create(context) }
    )

    val permissions by viewModel.permissions.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    // Activity result launcher for runtime permissions
    var requestPermissionLauncher by remember {
        mutableStateOf<androidx.activity.result.ActivityResultLauncher<String>?>(null)
    }

    LaunchedEffect(Unit) {
        // The launcher is created via remember; ActivityResultRegistry integration
        // requires access to the activity, which we handle through a callback.
        // For now, permissions open system settings via the ViewModel.
    }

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
                text = "Permission Manager",
                style = androidx.compose.material3.MaterialTheme.typography.headlineMedium,
                color = NexosColors.TextOnSurface,
            )
        }

        Text(
            text = "Permissions control what Nexos can access. Optional permissions can be skipped; " +
                "features that need them will gracefully degrade.",
            style = NexosTypography.BodySmall,
            color = NexosColors.TextDim,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
        )

        // Permission list
        if (isLoading) {
            Text(
                text = "Loading permissions...",
                style = NexosTypography.BodyMedium,
                color = NexosColors.TextSoft,
            )
        } else {
            permissions.forEach { perm ->
                PermissionRow(
                    perm = perm,
                    onRequest = {
                        val intent = viewModel.requestPermissionIntent(perm.name)
                        if (intent != null) {
                            context.startActivity(intent)
                        }
                    },
                    onOpenSettings = {
                        viewModel.openSettingsForPermission(perm.name)
                    },
                    onRefresh = { viewModel.refreshAll() },
                )
            }
        }

        // Features without optional permissions
        GlassCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Works Without Optional Permissions",
                    style = NexosTypography.HeadlineSmall,
                    color = NexosColors.TextDim,
                )
                Text(
                    text = viewModel.availableWithoutOptionalPermissions().joinToString("\n", prefix = "• "),
                    style = NexosTypography.BodyMedium,
                    color = NexosColors.TextOnSurface,
                )
            }
        }
    }
}

/**
 * PermissionRow — a single permission entry with status and action.
 */
@Composable
private fun PermissionRow(
    perm: PermissionItem,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    val statusColor = when (perm.status) {
        PermissionStatus.GRANTED -> NexosColors.Success
        PermissionStatus.DENIED, PermissionStatus.PERMANENTLY_DENIED -> NexosColors.TextSoft
        PermissionStatus.RESTRICTED -> NexosColors.Warning
        PermissionStatus.UNAVAILABLE -> NexosColors.Critical
        PermissionStatus.NOT_REQUESTED -> NexosColors.TextSoft
    }

    val statusText = when (perm.status) {
        PermissionStatus.GRANTED -> "Granted"
        PermissionStatus.DENIED -> "Denied"
        PermissionStatus.PERMANENTLY_DENIED -> "Permanently Denied"
        PermissionStatus.RESTRICTED -> "Restricted"
        PermissionStatus.UNAVAILABLE -> "Unavailable"
        PermissionStatus.NOT_REQUESTED -> "Not Requested"
    }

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
                        text = perm.displayName,
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextOnSurface,
                    )
                    Text(
                        text = perm.purpose,
                        style = NexosTypography.LabelSmall,
                        color = NexosColors.TextDim,
                        maxLines = 2,
                    )
                }

                androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = statusText,
                    style = NexosTypography.LabelSmall.copy(color = statusColor),
                )
            }

            // Required flag
            if (perm.required) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = "Required",
                        tint = NexosColors.Warning,
                        modifier = Modifier.size(14.dp),
                    )
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Required for ${perm.feature}",
                        style = NexosTypography.LabelSmall.copy(color = NexosColors.Warning),
                    )
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val canRequest = perm.status != PermissionStatus.GRANTED
                if (canRequest) {
                    ElectricButton(
                        onClick = onRequest,
                        text = if (perm.status == PermissionStatus.NOT_REQUESTED) "Request" else "Re-request",
                        modifier = Modifier.width(90.dp),
                    )
                }

                if (viewModelCanOpenSettings(perm)) {
                    ElectricButton(
                        onClick = onOpenSettings,
                        text = "System Settings",
                        modifier = Modifier.width(110.dp),
                    )
                }
            }
        }
    }
}

private fun viewModelCanOpenSettings(perm: PermissionItem): Boolean {
    return perm.status != PermissionStatus.GRANTED
}
