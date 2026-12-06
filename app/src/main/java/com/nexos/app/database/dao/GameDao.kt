package com.nexos.app.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.nexos.app.database.model.GameEntity
import com.nexos.app.database.model.GameUiModel
import kotlinx.coroutines.flow.Flow

@Dao
interface GameDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(game: GameEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(games: List<GameEntity>)

    @Delete
    suspend fun delete(game: GameEntity)

    @Query("SELECT * FROM games ORDER BY last_played_millis DESC, name ASC")
    fun getAllGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE is_manual = 1 ORDER BY name ASC")
    fun getManualGames(): Flow<List<GameEntity>>

    @Query("SELECT * FROM games WHERE packageName = :packageName")
    suspend fun findByPackageName(packageName: String): GameEntity?

    @Query("SELECT * FROM games WHERE name LIKE :query ORDER BY name ASC")
    fun searchGames(query: String): Flow<List<GameEntity>>

    @Transaction
    suspend fun upsertDetected(packageName: String, name: String, category: String?, iconPackage: String?) {
        val existing = findByPackageName(packageName)
        if (existing == null) {
            insert(
                GameEntity(
                    packageName = packageName,
                    name = name,
                    category = category,
                    iconPackage = iconPackage,
                    isManual = false,
                )
            )
        } else {
            // Update name/category/icon if they changed, preserve user settings
            insert(
                existing.copy(
                    name = name,
                    category = category,
                    iconPackage = iconPackage,
                )
            )
        }
    }

    @Transaction
    suspend fun markLaunched(packageName: String, playedAt: Long = System.currentTimeMillis()) {
        val existing = findByPackageName(packageName)
        if (existing != null) {
            insert(existing.copy(lastPlayedMillis = playedAt))
        }
    }

    @Query("DELETE FROM games WHERE packageName = :packageName")
    suspend fun removeByPackageName(packageName: String)

    suspend fun toUiModel(entity: GameEntity): GameUiModel =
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
