package com.minutesock.template.feature.example

import com.minutesock.localekt.StringArg
import com.minutesock.localekt.StringRes
import com.minutesock.template.domain.Controller
import com.minutesock.template.localization.TextKeyRes
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.CounterArgs
import com.minutesock.template.nav.SceneTransition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class WelcomeEvent { OpenCounter, OpenPrefilledCounter }

data class WelcomeState(
    val prefilledCount: Int = 5,
    val titleText: StringRes = TextKeyRes.welcome(),
    val openCounterText: StringRes = TextKeyRes.openCounter(),
    val languageText: StringRes = TextKeyRes.switchLanguage(),
) {
    val prefilledCounterText: StringRes
        get() = TextKeyRes.openPrefilledCounter(count = StringArg.Number(prefilledCount))
}

class WelcomeController(
    override val controllerScope: CoroutineScope,
    private val navigator: AppNavigator,
) : Controller {

    private val _state = MutableStateFlow(WelcomeState())
    val state: StateFlow<WelcomeState> = _state.asStateFlow()

    fun onEvent(event: WelcomeEvent) {
        when (event) {
            WelcomeEvent.OpenCounter -> navigator.toCounter(transition = SceneTransition.FadeBlack)
            WelcomeEvent.OpenPrefilledCounter -> navigator.toCounter(
                CounterArgs(initialCount = state.value.prefilledCount, initialItemIds = emptyList(), initialExperience = 0),
                transition = SceneTransition.Swipe,
            )
        }
    }
}
