package com.minutesock.template.feature.example

import com.minutesock.template.domain.Controller
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.CounterArgs
import kotlinx.coroutines.CoroutineScope

enum class WelcomeEvent { OpenCounter, OpenPrefilledCounter }

class WelcomeController(
    override val controllerScope: CoroutineScope,
    private val navigator: AppNavigator,
) : Controller {
    fun onEvent(event: WelcomeEvent) {
        when (event) {
            WelcomeEvent.OpenCounter -> navigator.toCounter()
            WelcomeEvent.OpenPrefilledCounter -> navigator.toCounter(CounterArgs(initialCount = 5))
        }
    }
}
