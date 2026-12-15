package com.minutesock.template.feature.settings

import com.minutesock.template.domain.settings.*
import com.minutesock.template.nav.DefaultAppNavigator
import com.minutesock.template.nav.NavDest
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.*
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsControllerTest {
    @Test
    fun pendingSavesSurviveTheSettingsScreenScopeAndBackNavigates() = runTest {
        val saved = MutableStateFlow(AppSettings())
        val repository = object : SettingsRepository {
            override suspend fun initialize() = saved.value
            override fun observe() = saved
            override suspend fun setLanguage(language: AppLanguage) {
                delay(10)
                saved.value = saved.value.copy(language = language)
            }
            override suspend fun setSfxVolume(volume: Int) {
                delay(10)
                saved.value = saved.value.copy(sfxVolumePercent = volume)
            }
        }
        val store = SettingsStore(repository)
        store.start(backgroundScope)
        runCurrent()
        val navigator = DefaultAppNavigator()
        navigator.toSettings()
        val screenJob = SupervisorJob()
        val screenScope = CoroutineScope(coroutineContext + screenJob)
        val controller = SettingsController(screenScope, navigator, store)
        controller.onEvent(SettingsEvent.SwitchLanguage)
        controller.onEvent(SettingsEvent.SetSfxVolume(0))
        controller.onEvent(SettingsEvent.Back)
        screenJob.cancel()
        advanceTimeBy(30)
        runCurrent()
        assertEquals(NavDest.MainMenu, navigator.state.value.destination)
        assertEquals(AppSettings(AppLanguage.Spanish, 0), saved.value)
        assertEquals(saved.value, controller.state.value.settings)
    }
}
