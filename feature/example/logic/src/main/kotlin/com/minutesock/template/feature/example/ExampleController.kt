package com.minutesock.template.feature.example

import com.minutesock.template.domain.Controller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

// Events are delivered on the scene's main thread. Effects have one scene collector.
enum class ExampleEvent { Increment, Back }
enum class ExampleEffect { Back }
data class ExampleState(val count: Int = 0)

class ExampleController(override val controllerScope: CoroutineScope) : Controller {
    private val mutableState = MutableStateFlow(ExampleState())
    val state = mutableState.asStateFlow()
    private val effectChannel = Channel<ExampleEffect>(Channel.UNLIMITED)
    val effects = effectChannel.receiveAsFlow()

    fun onEvent(event: ExampleEvent) {
        when (event) {
            ExampleEvent.Increment -> mutableState.update { it.copy(count = it.count + 1) }
            ExampleEvent.Back -> check(effectChannel.trySend(ExampleEffect.Back).isSuccess)
        }
    }
}
