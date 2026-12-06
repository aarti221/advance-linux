package com.nexos.app.ui.library

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.nexos.app.database.model.GameUiModel
import com.nexos.app.design.NexosColors
import com.nexos.app.design.NexosTypography
import com.nexos.app.design.components.ElectricButton
import com.nexos.app.design.components.GlassCard
import com.nexos.app.design.components.GlassSurface
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.filled.*
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    modifier: Modifier = Modifier,
    onNavigateBack: () -> Unit,
    onGameSelected: (packageName: String) -> Unit = {},
) {
    val context: Context = LocalContext.current
    val viewModel: LibraryViewModel = viewModel(
        factory = viewModelFactory { LibraryViewModel.create(context) }
    )

    val games by viewModel.games.collectAsState()
    val filteredGames by viewModel.filteredGames.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val scanResult by viewModel.scanResult.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var manualPackageName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ElectricButton(
                onClick = onNavigateBack,
                text = "Back",
                modifier = Modifier.width(80.dp),
            )
            Text(
                text = "Game Library",
                style = NexosTypography.HeadlineMedium,
                color = NexosColors.TextOnSurface,
            )
        }

        // Search
        GlassSurface(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            cornerDp = 12.dp,
            fillAlpha = 0.04f,
            strokeAlpha = 0.10f,
        ) {
            TextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                label = { Text(text = "Search games", style = NexosTypography.BodyMedium) },
                placeholder = { Text(text = "Search games", style = NexosTypography.BodyMedium.copy(color = NexosColors.TextSoft)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrect = false),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                colors = androidx.compose.material3.TextFieldDefaults.colors(
                    unfocusedContainerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                ),
            )
        }

        // Filter + Scan controls
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = { viewModel.setFilterManualOnly(!viewModel.filterManualOnly.value) },
            ) {
                Text(
                    text = "${if (viewModel.filterManualOnly.value) "Show All" else "Manual Only"}",
                    style = NexosTypography.LabelMedium,
                    color = NexosColors.Primary,
                )
            }
            ElectricButton(
                onClick = { viewModel.scanGames() },
                text = if (isScanning) "Scanning..." else "Scan Games",
                modifier = Modifier.width(130.dp),
                enabled = !isScanning,
            )
        }

        scanResult?.let { result ->
            Text(
                text = result,
                style = NexosTypography.BodySmall,
                color = NexosColors.TextSoft,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        // Game list
        if (filteredGames.isEmpty()) {
            GlassCard {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Gamepad,
                            contentDescription = "No games",
                            tint = NexosColors.TextSoft,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = if (games.isEmpty()) "No games in library" else "No matching games",
                            style = NexosTypography.BodyMedium,
                            color = NexosColors.TextDim,
                        )
                        if (games.isEmpty()) {
                            Text(
                                text = "Tap Scan Games to detect installed games, or add manually.",
                                style = NexosTypography.BodySmall,
                                color = NexosColors.TextSoft,
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = filteredGames,
                    key = { it.packageName },
                ) { game ->
                    GameCard(
                        game = game,
                        onLaunch = { onGameSelected(game.packageName) },
                        onRemove = { viewModel.removeGame(game.packageName) },
                        onProfileChange = { /* profile picker in M4 */ },
                    )
                }
            }
        }

        // Floating Add button
        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = NexosColors.Primary,
            contentColor = Color(0xFF001E2A),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "Add game",
            )
        }
    }

    // Add manual game dialog
    if (showAddDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(text = "Add Game Manually", style = NexosTypography.HeadlineSmall) },
            text = {
                Column {
                    Text(
                        text = "Enter the app's package name (e.g. com.example.game)",
                        style = NexosTypography.BodyMedium,
                        color = NexosColors.TextDim,
                    )
                    TextField(
                        value = manualPackageName,
                        onValueChange = { manualPackageName = it },
                        label = { Text(text = "Package Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.None,
                            autoCorrect = false,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (manualPackageName.isNotBlank()) {
                            viewModel.addManualGame(manualPackageName.trim())
                            showAddDialog = false
                            manualPackageName = ""
                        }
                    },
                ) {
                    Text(text = "Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false; manualPackageName = "" }) {
                    Text(text = "Cancel")
                }
            },
        )
    }
}

/**
 * GameCard — a single game entry with launch button and profile chip.
 */
@Composable
private fun GameCard(
    game: GameUiModel,
    onLaunch: () -> Unit,
    onRemove: () -> Unit,
    onProfileChange: (String) -> Unit,
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        cornerDp = 12.dp,
        fillAlpha = 0.05f,
        strokeAlpha = 0.12f,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Icon placeholder
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(NexosColors.SurfaceVariant, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Gamepad,
                    contentDescription = "Game icon",
                    tint = NexosColors.Primary,
                    modifier = Modifier.size(24.dp),
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = game.name,
                    style = NexosTypography.BodyMedium,
                    color = NexosColors.TextOnSurface,
                )
                Text(
                    text = "${game.category?.capitalize() ?: "App"} ${if (game.isManual) "(manual)" else "(detected)"}",
                    style = NexosTypography.LabelSmall,
                    color = NexosColors.TextSoft,
                )
            }

            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ElectricButton(
                    onClick = onLaunch,
                    text = "Launch",
                    modifier = Modifier.width(70.dp).height(36.dp),
                )
                TextButton(
                    onClick = onRemove,
                ) {
                    Text(
                        text = "Remove",
                        style = NexosTypography.LabelSmall.copy(color = NexosColors.Critical),
                    )
                }
            }
        }
    }
}
