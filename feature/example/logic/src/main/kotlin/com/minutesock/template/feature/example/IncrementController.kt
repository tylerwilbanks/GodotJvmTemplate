package com.minutesock.template.feature.example

import com.minutesock.template.domain.Controller
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.CounterArgs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class IncrementEvent { Increment, AddInventoryItem, GainExperience, Back }

data class ExampleInventoryState(val itemIds: List<Int> = emptyList(), val capacity: Int = 3) {
    val isFull: Boolean get() = itemIds.size >= capacity
}

data class ExampleExperienceState(val points: Int = 0)

/** One authoritative state; each UI region selects the immutable value it needs. */
data class IncrementState(
    val count: Int = 0,
    val inventory: ExampleInventoryState = ExampleInventoryState(),
    val experience: ExampleExperienceState = ExampleExperienceState(),
)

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
            IncrementEvent.AddInventoryItem -> mutableState.update { current ->
                if (current.inventory.isFull) current else current.copy(
                    inventory = current.inventory.copy(itemIds = current.inventory.itemIds + (current.inventory.itemIds.size + 1)),
                )
            }
            IncrementEvent.GainExperience -> mutableState.update { current ->
                current.copy(experience = current.experience.copy(points = current.experience.points + 10))
            }
            IncrementEvent.Back -> navigator.navBack()
        }
    }
}
