package com.minutesock.template.feature.example

import com.minutesock.template.domain.Controller
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.CounterArgs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class IncrementEvent { Increment, Back }
data class IncrementState(val count: Int = 0)

class IncrementController(
    override val controllerScope: CoroutineScope,
    private val navigator: AppNavigator,
    args: CounterArgs,
) : Controller {
    private val mutableState = MutableStateFlow(IncrementState(args.initialCount))
    val state = mutableState.asStateFlow()

    fun onEvent(event: IncrementEvent) {
        when (event) {
            IncrementEvent.Increment -> mutableState.update { it.copy(count = it.count + 1) }
            IncrementEvent.Back -> navigator.navBack()
        }
    }
}
