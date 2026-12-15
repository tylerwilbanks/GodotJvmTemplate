package com.minutesock.template.domain.settings

import com.minutesock.template.data.local.dao.SettingsDao
import com.minutesock.template.data.local.model.ModelSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

enum class AppLanguage { English, Spanish }

data class AppSettings(val language: AppLanguage = AppLanguage.English, val sfxVolumePercent: Int = 25) {
    init { require(sfxVolumePercent in 0..100) }
}

interface SettingsRepository {
    suspend fun initialize(): AppSettings
    fun observe(): Flow<AppSettings>
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setSfxVolume(volume: Int)
}

/** Shared by app-wide language/audio application and the settings feature. */
class RoomSettingsRepository(
    private val dao: SettingsDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : SettingsRepository {
    override suspend fun initialize(): AppSettings = withContext(ioDispatcher) {
        dao.insertDefault(ModelSettings())
        dao.select().toDomain()
    }
    override fun observe(): Flow<AppSettings> = dao.observe().filterNotNull().map { it.toDomain() }.flowOn(ioDispatcher)
    override suspend fun setLanguage(language: AppLanguage): Unit = withContext(ioDispatcher) {
        dao.setLanguage(language.name)
    }
    override suspend fun setSfxVolume(volume: Int): Unit = withContext(ioDispatcher) {
        require(volume in 0..100)
        dao.setSfxVolume(volume)
    }
}

private fun ModelSettings.toDomain() = AppSettings(AppLanguage.valueOf(language), sfxVolumePercent)
