package com.nexos.app.gamedetection

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.util.Log
import androidx.annotation.WorkerThread
import com.nexos.app.database.AppDatabase
import com.nexos.app.database.dao.GameDao
import com.nexos.app.database.model.GameEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.*

/**
 * GameRepository — discovers installed games and persists them to the local library.
 *
 * Detection strategy:
 *  1. Query all launchable activities with CATEGORY_GAME or GAME-related intent filters.
 *  2. Fall back to package-name heuristics for common gaming indicators.
 *  3. Never assume an app is a game just because it's installed — user can confirm/remove.
 *
 * All metadata comes from the installed package itself; nothing is fabricated.
 */
class GameRepository private constructor(
    private val context: Context,
    private val gameDao: GameDao,
) {

    private val logger = Log

    /**
     * Scan installed apps and upsert likely games into the library.
     * Returns the count of games detected/updated.
     */
    suspend fun scanInstalledGames(): Int {
        return withContext(Dispatchers.Default) {
            val detected = discoverGames()
            detected.forEach { game ->
                gameDao.upsertDetected(
                    packageName = game.packageName,
                    name = game.name,
                    category = game.category,
                    iconPackage = game.iconPackage
                )
            }
            detected.size
        }
    }

    @WorkerThread
    private fun discoverGames(): List<GameEntity> {
        val packageManager = context.packageManager
        val now = System.currentTimeMillis()

        // Intent to find launchable activities
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities: List<ResolveInfo> = packageManager.queryIntentActivities(
            intent,
            PackageManager.GET_META_DATA or PackageManager.GET_ACTIVITIES
        )

        val games = mutableListOf<GameEntity>()

        for (info in activities) {
            val activityInfo = info.activityInfo
            if (activityInfo == null) continue

            val packageName = activityInfo.packageName

            // Skip system packages unless user explicitly adds them
            if (isSystemPackage(activityInfo)) continue

            // Check for explicit game category
            val isGameCategory = isGameCategory(packageManager, packageName, activityInfo)
            val heuristicsScore = heuristicsScore(packageName, activityInfo)

            // Require either explicit game category OR strong heuristics
            if (!isGameCategory && heuristicsScore < 2) continue

            val appName = activityInfo.loadLabel(packageManager)?.toString()
                ?: packageName

            val category = if (isGameCategory) "game" else "suspected"

            games.add(
                GameEntity(
                    packageName = packageName,
                    name = appName,
                    category = category,
                    iconPackage = packageName,
                    isManual = false,
                    addedMillis = now,
                )
            )
        }

        // Sort by name
        games.sortBy { it.name.lowercase() }
        return games
    }

    private fun isSystemPackage(activityInfo: android.content.pm.ActivityInfo): Boolean {
        return (activityInfo.applicationInfo.flags and
            android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
    }

    /**
     * Checks whether the package declares itself as a game via intent category
     * or metadata.
     */
    private fun isGameCategory(
        pm: PackageManager,
        packageName: String,
        activityInfo: android.content.pm.ActivityInfo,
    ): Boolean {
        // Check intent filters for CATEGORY_GAME
        try {
            val filters = pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_GAME),
                PackageManager.GET_META_DATA
            )
            if (filters.any { it.activityInfo?.packageName == packageName }) {
                return true
            }
        } catch (e: Exception) {
            logger.w("NexosGameRepo", "Failed to query CATEGORY_GAME", e)
        }

        // Check meta-data flag
        try {
            val appInfo = pm.getApplicationInfo(packageName, PackageManager.GET_META_DATA)
            val metaData = appInfo.metaData
            if (metaData != null) {
                if (metaData.getBoolean("nexos.game", false)) return true
                if (metaData.getBoolean("com.android.game", false)) return true
            }
        } catch (e: Exception) {
            // Package may not have metadata; ignore
        }

        return false
    }

    /**
     * Heuristic score based on package name and label. Higher = more likely a game.
     * Never used alone to mark an app as a game — requires category OR score >= 2.
     */
    private fun heuristicsScore(
        packageName: String,
        activityInfo: android.content.pm.ActivityInfo,
    ): Int {
        var score = 0
        val lowerPkg = packageName.lowercase()
        val label = (activityInfo.loadLabel(context.packageManager) ?: "").lowercase()

        // Package name indicators
        val gameKeywords = listOf(
            "game", "play", "gaming", "arena", "battle", "quest", "craft",
            "shooter", "racing", "puzzle", "racing", "sports", "football",
            "basketball", "cricket", "zombie", "war", "hero", "legend"
        )
        for (kw in gameKeywords) {
            if (lowerPkg.contains(kw) || label.contains(kw)) {
                score++
                break
            }
        }

        // Common gaming publisher indicators
        val gamePublishers = listOf(
            "ea", "gameloft", "tencent", "netmarble", "nexon", "kabam",
            "supercell", "niantic", "roviog", "zynga", "playrix"
        )
        for (pub in gamePublishers) {
            if (lowerPkg.contains(pub)) {
                score++
                break
            }
        }

        return score
    }

    /**
     * Add a manual game by package name. Validates the package is installed.
     */
    suspend fun addManualGame(packageName: String): Boolean {
        return withContext(Dispatchers.Default) {
            val pm = context.packageManager
            try {
                val appInfo = pm.getApplicationInfo(packageName, 0)
                val name = appInfo.loadLabel(pm)?.toString() ?: packageName
                val existing = gameDao.findByPackageName(packageName)
                if (existing != null) {
                    // Convert to manual if it was auto-detected
                    gameDao.insert(existing.copy(isManual = true))
                } else {
                    gameDao.insert(
                        GameEntity(
                            packageName = packageName,
                            name = name,
                            iconPackage = packageName,
                            isManual = true,
                        )
                    )
                }
                true
            } catch (e: PackageManager.NameNotFoundException) {
                false
            }
        }
    }

    /**
     * Remove a game from the Nexos library. Does NOT uninstall the app.
     */
    suspend fun removeGame(packageName: String) {
        withContext(Dispatchers.Default) {
            gameDao.removeByPackageName(packageName)
        }
    }

    /**
     * Mark a game as launched (updates last_played_millis).
     */
    suspend fun markLaunched(packageName: String) {
        gameDao.markLaunched(packageName)
    }

    suspend fun findByPackageName(packageName: String): GameEntity? {
        return gameDao.findByPackageName(packageName)
    }

    /**
 * Get all games as a Flow for UI observation.
 */
fun observeGames(): Flow<List<GameEntity>> = gameDao.getAllGames()

companion object {
    fun create(context: Context): GameRepository {
        val db = AppDatabase.getDatabase(context)
        return GameRepository(context.applicationContext, db.gameDao())
    }
}
}
