package com.minutesock.template.domain.settings

import com.minutesock.template.data.local.getGameDatabase
import com.minutesock.template.data.local.dao.SettingsDao
import com.minutesock.template.data.local.model.ModelSettings
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import java.nio.file.Files
import java.util.concurrent.Executors
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsTest {
    @Test
    fun settingsSurviveReopeningAndUpdatingOneFieldPreservesTheOther() = runBlocking {
        val directory = Files.createTempDirectory("game-settings-test")
        val path = directory.resolve("game.db").toString()
        try {
            val first = getGameDatabase(path)
            try {
                val repository = RoomSettingsRepository(first.settingsDao())
                assertEquals(AppSettings(), repository.initialize())
                coroutineScope {
                    launch { repository.setLanguage(AppLanguage.Spanish) }
                    launch { repository.setSfxVolume(0) }
                }
                assertEquals(AppSettings(AppLanguage.Spanish, 0), repository.observe().first())
                assertFailsWith<IllegalArgumentException> { repository.setSfxVolume(101) }
            } finally { first.close() }
            val second = getGameDatabase(path)
            try {
                val repository = RoomSettingsRepository(second.settingsDao())
                assertEquals(AppSettings(AppLanguage.Spanish, 0), repository.initialize())
                repository.setSfxVolume(100)
                assertEquals(AppSettings(AppLanguage.Spanish, 100), repository.observe().first())
            } finally { second.close() }
        } finally { directory.toFile().deleteRecursively() }
    }

    @Test
    fun databaseWorkAndFlowMappingUseTheInjectedDispatcher() = runBlocking {
        Executors.newSingleThreadExecutor { runnable -> Thread(runnable, "settings-io") }
            .asCoroutineDispatcher().use { io ->
                val calls = mutableListOf<String>()
                fun record(value: String) {
                    assertTrue(Thread.currentThread().name.startsWith("settings-io"))
                    calls.add(value)
                }
                val dao = object : SettingsDao {
                    override suspend fun insertDefault(settings: ModelSettings) { record("insert") }
                    override suspend fun select(): ModelSettings { record("select"); return ModelSettings() }
                    override fun observe() = flow { record("observe"); emit(ModelSettings()) }
                    override suspend fun setLanguage(language: String) { record("language") }
                    override suspend fun setSfxVolume(volume: Int) { record("volume") }
                }
                val repository = RoomSettingsRepository(dao, io)
                repository.initialize()
                repository.setLanguage(AppLanguage.Spanish)
                repository.setSfxVolume(0)
                assertEquals(AppSettings(), repository.observe().first())
                assertEquals(listOf("insert", "select", "language", "volume", "observe"), calls)
            }
    }

    @Test
    fun storeSerializesSavesAndCanRecoverFromStartupAndWriteFailures() = runTest {
        val repository = MemorySettingsRepository()
        repository.fail = true
        val store = SettingsStore(repository)
        store.start(backgroundScope)
        runCurrent()
        assertTrue(store.state.value.hasError)
        assertFalse(store.state.value.ready)
        repository.fail = false
        store.submit(SettingsChange.Retry)
        runCurrent()
        assertTrue(store.state.value.ready)
        assertFalse(store.state.value.hasError)
        store.submit(SettingsChange.Language(AppLanguage.Spanish))
        store.submit(SettingsChange.SfxVolume(0))
        store.submit(SettingsChange.SfxVolume(100))
        runCurrent()
        assertEquals(AppSettings(AppLanguage.Spanish, 100), store.state.value.settings)
        repository.fail = true
        store.submit(SettingsChange.SfxVolume(50))
        runCurrent()
        assertTrue(store.state.value.hasError)
        assertEquals(100, store.state.value.settings.sfxVolumePercent)
        repository.fail = false
        store.submit(SettingsChange.SfxVolume(50))
        runCurrent()
        assertFalse(store.state.value.hasError)
        assertEquals(50, store.state.value.settings.sfxVolumePercent)
        assertFailsWith<IllegalStateException> { store.start(backgroundScope) }
    }
}

private class MemorySettingsRepository : SettingsRepository {
    var fail = false
    private val current = MutableStateFlow(AppSettings())
    override suspend fun initialize(): AppSettings { check(!fail); return current.value }
    override fun observe() = current
    override suspend fun setLanguage(language: AppLanguage) { check(!fail); current.value = current.value.copy(language = language) }
    override suspend fun setSfxVolume(volume: Int) { check(!fail); current.value = current.value.copy(sfxVolumePercent = volume) }
}
