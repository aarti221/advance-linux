package com.nexos.app.ui.library

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.database.model.GameUiModel
import com.nexos.app.gamedetection.GameRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * LibraryViewModel — manages game library state and actions.
 */
class LibraryViewModel private constructor(
    private val context: Context,
    private val repository: GameRepository,
) : ViewModel() {

    private val _games = MutableStateFlow<List<GameUiModel>>(emptyList())
    val games: StateFlow<List<GameUiModel>> = _games.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanResult = MutableStateFlow<String?>(null)
    val scanResult: StateFlow<String?> = _scanResult.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterManualOnly = MutableStateFlow(false)
    val filterManualOnly: StateFlow<Boolean> = _filterManualOnly.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeGames().collect { entities ->
                _games.value = entities.map { entity ->
                    GameUiModel(
                        packageName = entity.packageName,
                        name = entity.name,
                        category = entity.category,
                        isManual = entity.isManual,
                        lastPlayedMillis = entity.lastPlayedMillis,
                        performanceProfile = entity.performanceProfile,
                        addedMillis = entity.addedMillis,
                    )
                }
            }
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterManualOnly(manualOnly: Boolean) {
        _filterManualOnly.value = manualOnly
    }

    /**
     * Returns games filtered by current search query and manual-only filter.
     */
    val filteredGames: StateFlow<List<GameUiModel>> = combine(
        _games,
        _searchQuery,
        _filterManualOnly,
    ) { games, query, manualOnly ->
        val normalizedQuery = query.trim().lowercase()
        games.filter { game ->
            val matchesSearch = normalizedQuery.isEmpty() ||
                game.name.lowercase().contains(normalizedQuery) ||
                game.packageName.lowercase().contains(normalizedQuery)
            val matchesFilter = !manualOnly || game.isManual
            matchesSearch && matchesFilter
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Scan installed apps for games.
     */
    fun scanGames() {
        viewModelScope.launch {
            _isScanning.value = true
            _scanResult.value = null
            try {
                val count = repository.scanInstalledGames()
                _scanResult.value = "Found $count games"
            } catch (e: Exception) {
                _scanResult.value = "Scan failed: ${e.message}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    /**
     * Add a manual game by package name.
     */
    fun addManualGame(packageName: String) {
        viewModelScope.launch {
            val success = withContext(Dispatchers.Default) {
                repository.addManualGame(packageName)
            }
            _scanResult.value = if (success) "Added $packageName" else "Package not found"
        }
    }

    /**
     * Remove a game from the library (does not uninstall the app).
     */
    fun removeGame(packageName: String) {
        viewModelScope.launch {
            repository.removeGame(packageName)
        }
    }

    /**
     * Launch a game. Marks it as launched in the library.
     */
    fun launchGame(packageName: String) {
        viewModelScope.launch {
            // Mark as launched first
            repository.markLaunched(packageName)

            // Resolve launch intent
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                // Can't start activity from ViewModel; expose via callback
                _scanResult.value = "Launching $packageName..."
            } else {
                _scanResult.value = "Cannot launch $packageName"
            }
        }
    }

    companion object {
        fun create(context: Context): LibraryViewModel {
            val repo = GameRepository.create(context)
            return LibraryViewModel(context, repo)
        }
    }
}
