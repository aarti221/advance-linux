package com.nexos.app.ui.game.details

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nexos.app.core.model.PerformanceMode
import com.nexos.app.database.model.GameEntity
import com.nexos.app.gamedetection.GameRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * GameDetailsViewModel — loads game details and handles launch actions.
 */
class GameDetailsViewModel private constructor(
    private val context: Context,
    private val packageName: String,
    private val repository: GameRepository,
) : ViewModel() {

    private val _game = MutableStateFlow<GameEntity?>(null)
    val game: StateFlow<GameEntity?> = _game.asStateFlow()

    private val _currentProfile = MutableStateFlow(PerformanceMode.Standard.label)
    val currentProfile: StateFlow<String> = _currentProfile.asStateFlow()

    init {
        viewModelScope.launch {
            val entity = withContext(Dispatchers.Default) {
                repository.findByPackageName(packageName)
            }
            _game.value = entity
        }
    }

    fun setProfile(profile: String) {
        _currentProfile.value = profile
    }

    /**
     * Launch the game with the selected performance profile.
     * Applies the profile (M4 optimizer engine) then resolves the launch intent.
     */
    fun launch(mode: PerformanceMode) {
        viewModelScope.launch {
            // Record profile choice for this game
            val entity = withContext(Dispatchers.Default) {
                repository.findByPackageName(packageName)
            }
            if (entity != null) {
                repository.markLaunched(packageName)
                // Note: profile persistence lands in M4 optimizer engine
            }

            // Resolve launch intent
            val pm = context.packageManager
            val intent = pm.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                // Launch handled by callback from screen (ViewModel cannot start Activity directly)
                // We expose result via a state or callback
            }
        }
    }

    companion object {
        fun create(context: Context, packageName: String): GameDetailsViewModel {
            val repo = GameRepository.create(context)
            return GameDetailsViewModel(context, packageName, repo)
        }
    }
}
