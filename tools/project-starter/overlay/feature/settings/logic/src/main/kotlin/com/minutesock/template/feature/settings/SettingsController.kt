package com.minutesock.template.feature.settings

import com.minutesock.template.domain.Controller
import com.minutesock.template.domain.settings.AppLanguage
import com.minutesock.template.domain.settings.SettingsChange
import com.minutesock.template.domain.settings.SettingsStore
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.SceneTransition
import kotlinx.coroutines.CoroutineScope

sealed interface SettingsEvent {
    data object SwitchLanguage : SettingsEvent
    data class SetSfxVolume(val percent: Int) : SettingsEvent
    data object Retry : SettingsEvent
    data object Back : SettingsEvent
}

class SettingsController(
    override val controllerScope: CoroutineScope,
    private val navigator: AppNavigator,
    private val store: SettingsStore,
) : Controller {
    val state = store.state

    fun onEvent(event: SettingsEvent) {
        when (event) {
            SettingsEvent.Back -> navigator.navBack(transition = SceneTransition.FadeBlack)
            SettingsEvent.Retry -> store.submit(SettingsChange.Retry)
            SettingsEvent.SwitchLanguage -> if (state.value.ready) {
                store.submit(SettingsChange.Language(if (state.value.settings.language == AppLanguage.English) AppLanguage.Spanish else AppLanguage.English))
            }
            is SettingsEvent.SetSfxVolume -> if (state.value.ready) {
                store.submit(SettingsChange.SfxVolume(event.percent))
            }
        }
    }
}
