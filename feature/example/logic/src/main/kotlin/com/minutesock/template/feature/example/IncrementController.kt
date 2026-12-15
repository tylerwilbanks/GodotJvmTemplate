package com.minutesock.template.feature.example

import com.minutesock.template.domain.Controller
import com.minutesock.template.feature.example.repository.CounterRepository
import com.minutesock.template.feature.example.repository.CounterSnapshot
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.CounterArgs
import com.minutesock.template.nav.SceneTransition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class IncrementEvent { Increment, AddInventoryItem, GainExperience, Back }
enum class CounterStatus { Uninitialized, Loading, Ready, Error }

data class ExampleInventoryState(
    val itemIds: List<Int> = emptyList(),
    val capacity: Int = CounterSnapshot.INVENTORY_CAPACITY,
) {
    val isFull: Boolean get() = itemIds.size >= capacity
}

data class ExampleExperienceState(val points: Int = 0)

/** One authoritative state; each UI region selects the immutable value it needs. */
data class IncrementState(
    val count: Int = 0,
    val inventory: ExampleInventoryState = ExampleInventoryState(),
    val experience: ExampleExperienceState = ExampleExperienceState(),
    val status: CounterStatus = CounterStatus.Uninitialized,
)

class IncrementController(
    override val controllerScope: CoroutineScope,
    private val navigator: AppNavigator,
    args: CounterArgs,
    private val counterRepository: CounterRepository,
) : Controller {
    private val persisted = args.isPersisted
    private val mutableState = MutableStateFlow(IncrementState())
    val state = mutableState.asStateFlow()

    init {
        if (persisted) {
            controllerScope.launch {
                mutableState.update { it.copy(status = CounterStatus.Loading) }
                try {
                    renderSnapshot(counterRepository.initialize())
                    counterRepository.observe().collect { snapshot ->
                        renderSnapshot(snapshot, state.value.status)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    mutableState.update { it.copy(status = CounterStatus.Error) }
                }
            }
        } else {
            mutableState.value = IncrementState(
                count = requireNotNull(args.initialCount),
                inventory = ExampleInventoryState(requireNotNull(args.initialItemIds).toList()),
                experience = ExampleExperienceState(requireNotNull(args.initialExperience)),
                status = CounterStatus.Ready,
            )
        }
    }

    fun onEvent(event: IncrementEvent) {
        if (persisted) {
            controllerScope.launch {
                try {
                    when (event) {
                        IncrementEvent.Increment -> counterRepository.increment()
                        IncrementEvent.AddInventoryItem -> counterRepository.addInventoryItem()
                        IncrementEvent.GainExperience -> counterRepository.gainExperience()
                        IncrementEvent.Back -> navigator.navBack(transition = SceneTransition.FadeBlack)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    mutableState.update { it.copy(status = CounterStatus.Error) }
                }
            }
        } else {
            when (event) {
                IncrementEvent.Increment -> mutableState.update { it.copy(count = it.count + 1) }
                IncrementEvent.AddInventoryItem -> mutableState.update { current ->
                    if (current.inventory.isFull) current else current.copy(
                        inventory = current.inventory.copy(
                            itemIds = current.inventory.itemIds + ((current.inventory.itemIds.maxOrNull() ?: 0) + 1),
                        ),
                    )
                }
                IncrementEvent.GainExperience -> mutableState.update { current ->
                    current.copy(experience = current.experience.copy(points = current.experience.points + CounterSnapshot.EXPERIENCE_GAIN))
                }
                IncrementEvent.Back -> navigator.navBack(transition = SceneTransition.FadeBlack)
            }
        }
    }

    private fun renderSnapshot(snapshot: CounterSnapshot, status: CounterStatus = CounterStatus.Ready) {
        mutableState.update {
            it.copy(
                count = snapshot.count,
                inventory = ExampleInventoryState(snapshot.itemIds.toList()),
                experience = ExampleExperienceState(snapshot.experience),
                status = status,
            )
        }
    }
}
