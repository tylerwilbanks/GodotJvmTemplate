package com.minutesock.template.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.minutesock.template.data.local.model.ModelSettings
import kotlinx.coroutines.flow.Flow

@Dao
interface SettingsDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefault(settings: ModelSettings)

    @Query("SELECT * FROM settings WHERE id = 1")
    suspend fun select(): ModelSettings

    @Query("SELECT * FROM settings WHERE id = 1")
    fun observe(): Flow<ModelSettings?>

    @Query("UPDATE settings SET language = :language WHERE id = 1")
    suspend fun setLanguage(language: String)

    @Query("UPDATE settings SET sfxVolumePercent = :volume WHERE id = 1")
    suspend fun setSfxVolume(volume: Int)
}
