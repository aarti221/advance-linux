package com.nexos.app.database.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.nexos.app.core.model.PerformanceMode

@Entity(tableName = "games")
data class GameEntity(
    @PrimaryKey
    val packageName: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "icon_package")
    val iconPackage: String? = null,
    @ColumnInfo(name = "category")
    val category: String? = null,
    @ColumnInfo(name = "is_manual")
    val isManual: Boolean = false,
    @ColumnInfo(name = "last_played_millis")
    val lastPlayedMillis: Long = 0,
    @ColumnInfo(name = "performance_profile")
    val performanceProfile: String = PerformanceMode.Standard.label,
    @ColumnInfo(name = "added_millis")
    val addedMillis: Long = System.currentTimeMillis(),
)

/**
 * Lightweight UI model for game cards.
 */
data class GameUiModel(
    val packageName: String,
    val name: String,
    val category: String?,
    val isManual: Boolean,
    val lastPlayedMillis: Long,
    val performanceProfile: String,
    val addedMillis: Long,
) {
    fun toEntity() = GameEntity(
        packageName = packageName,
        name = name,
        category = category,
        isManual = isManual,
        lastPlayedMillis = lastPlayedMillis,
        performanceProfile = performanceProfile,
        addedMillis = addedMillis,
    )
}
