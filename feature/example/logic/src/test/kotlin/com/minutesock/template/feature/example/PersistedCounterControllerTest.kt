package com.minutesock.template.feature.example

import com.minutesock.navkt.NavigationMode
import com.minutesock.template.feature.example.repository.CounterRepository
import com.minutesock.template.feature.example.repository.CounterSnapshot
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.SceneTransition
import com.minutesock.template.nav.CounterArgs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.*

@OptIn(ExperimentalCoroutinesApi::class)
class PersistedCounterControllerTest {
    @Test
    fun persistedInitializesOnceAndBecomesReadyAfterLoadingAllSections() = runTest {
        val repository = FakeRepository(CounterSnapshot(4, listOf(8), 20)).apply {
            loadGate = CompletableDeferred()
        }
        val controller = IncrementController(backgroundScope, FakeNavigator(), CounterArgs(), repository)
        assertEquals(CounterStatus.Uninitialized, controller.state.value.status)
        runCurrent()
        assertEquals(CounterStatus.Loading, controller.state.value.status)
        assertEquals(0, repository.observations)
        repository.loadGate!!.complete(Unit)
        runCurrent()
        assertEquals(CounterStatus.Ready, controller.state.value.status)
        assertEquals(4, controller.state.value.count)
        assertEquals(listOf(8), controller.state.value.inventory.itemIds)
        assertEquals(20, controller.state.value.experience.points)
        assertEquals(1, repository.loads)
        assertEquals(1, repository.observations)
    }

    @Test
    fun persistedEventsCallRepositoryAndObservedValuesUpdateState() = runTest {
        val repository = FakeRepository(CounterSnapshot(4, listOf(8), 20))
        val controller = IncrementController(backgroundScope, FakeNavigator(), CounterArgs(), repository)
        runCurrent()
        controller.onEvent(IncrementEvent.Increment)
        runCurrent()
        controller.onEvent(IncrementEvent.AddInventoryItem)
        runCurrent()
        controller.onEvent(IncrementEvent.GainExperience)
        runCurrent()
        assertEquals(listOf("increment", "inventory", "experience"), repository.writes)
        assertEquals(IncrementState(5, ExampleInventoryState(listOf(8, 9)), ExampleExperienceState(30), CounterStatus.Ready), controller.state.value)
        assertEquals(1, repository.loads)
        assertEquals(1, repository.observations)
    }

    @Test
    fun backNavigatesWithoutWaitingForAnIndependentWrite() = runTest {
        val repository = FakeRepository().apply { writeGate = CompletableDeferred() }
        val navigator = FakeNavigator()
        val controller = IncrementController(backgroundScope, navigator, CounterArgs(), repository)
        runCurrent()
        controller.onEvent(IncrementEvent.Increment)
        runCurrent()
        controller.onEvent(IncrementEvent.Back)
        runCurrent()
        assertEquals(1, navigator.backs)
        assertEquals(SceneTransition.FadeBlack, navigator.backTransition)
        assertTrue(repository.writes.isEmpty())
        repository.writeGate!!.complete(Unit)
        runCurrent()
        assertEquals(listOf("increment"), repository.writes)
    }

    @Test
    fun temporaryArgumentsAreImmediatelyReadyAndNeverTouchRepository() = runTest {
        val repository = FakeRepository().apply { failLoad = true }
        val args = CounterArgs(5, listOf(7), 30)
        val navigator = FakeNavigator()
        val first = IncrementController(backgroundScope, navigator, args, repository)
        assertEquals(CounterStatus.Ready, first.state.value.status)
        first.onEvent(IncrementEvent.Increment)
        first.onEvent(IncrementEvent.AddInventoryItem)
        first.onEvent(IncrementEvent.GainExperience)
        first.onEvent(IncrementEvent.Back)
        assertEquals(1, navigator.backs)
        assertEquals(SceneTransition.FadeBlack, navigator.backTransition)
        runCurrent()
        assertEquals(6, first.state.value.count)
        assertEquals(listOf(7, 8), first.state.value.inventory.itemIds)
        assertEquals(40, first.state.value.experience.points)
        val reopened = IncrementController(backgroundScope, FakeNavigator(), args, repository)
        assertEquals(CounterStatus.Ready, reopened.state.value.status)
        assertEquals(5, reopened.state.value.count)
        assertEquals(listOf(7), reopened.state.value.inventory.itemIds)
        assertEquals(30, reopened.state.value.experience.points)
        assertEquals(0, repository.loads)
        assertEquals(0, repository.observations)
        assertTrue(repository.writes.isEmpty())
    }

    @Test
    fun loadFailureSetsErrorWithoutStartingObservation() = runTest {
        val repository = FakeRepository().apply { failLoad = true }
        val controller = IncrementController(backgroundScope, FakeNavigator(), CounterArgs(), repository)
        runCurrent()
        assertEquals(CounterStatus.Error, controller.state.value.status)
        assertEquals(1, repository.loads)
        assertEquals(0, repository.observations)
        assertTrue(repository.writes.isEmpty())
    }

    @Test
    fun writeFailurePreservesConfirmedValuesAndSetsError() = runTest {
        val repository = FakeRepository(CounterSnapshot(9, listOf(2), 40))
        val controller = IncrementController(backgroundScope, FakeNavigator(), CounterArgs(), repository)
        runCurrent()
        repository.failWrite = true
        controller.onEvent(IncrementEvent.Increment)
        runCurrent()
        assertEquals(CounterStatus.Error, controller.state.value.status)
        assertEquals(9, controller.state.value.count)
        assertEquals(listOf(2), controller.state.value.inventory.itemIds)
        assertEquals(40, controller.state.value.experience.points)
        // Subsequent observations must not hide the failed write.
        repository.values.value = CounterSnapshot(9, listOf(2), 50)
        runCurrent()
        assertEquals(CounterStatus.Error, controller.state.value.status)
    }

    @Test
    fun observationFailurePreservesLoadedValuesAndSetsError() = runTest {
        val repository = FakeRepository(CounterSnapshot(9, listOf(2), 40)).apply { failObserve = true }
        val controller = IncrementController(backgroundScope, FakeNavigator(), CounterArgs(), repository)
        runCurrent()
        assertEquals(CounterStatus.Error, controller.state.value.status)
        assertEquals(9, controller.state.value.count)
        assertEquals(listOf(2), controller.state.value.inventory.itemIds)
        assertEquals(40, controller.state.value.experience.points)
    }

    private class FakeRepository(initial: CounterSnapshot = CounterSnapshot()) : CounterRepository {
        val values = MutableStateFlow(initial)
        val writes = mutableListOf<String>()
        var loads = 0
        var observations = 0
        var failLoad = false
        var failWrite = false
        var failObserve = false
        var loadGate: CompletableDeferred<Unit>? = null
        var writeGate: CompletableDeferred<Unit>? = null
        override suspend fun initialize(): CounterSnapshot {
            loads++
            loadGate?.await()
            check(!failLoad)
            return values.value
        }
        override fun observe(): Flow<CounterSnapshot> {
            observations++
            return if (failObserve) flow { error("Database unavailable") } else values
        }
        override suspend fun increment() {
            writeGate?.await()
            check(!failWrite)
            writes += "increment"
            values.value = values.value.copy(count = values.value.count + 1)
        }
        override suspend fun addInventoryItem() {
            writes += "inventory"
            values.value = values.value.copy(itemIds = values.value.itemIds + ((values.value.itemIds.maxOrNull() ?: 0) + 1))
        }
        override suspend fun gainExperience() {
            writes += "experience"
            values.value = values.value.copy(experience = values.value.experience + 10)
        }
    }

    private class FakeNavigator : AppNavigator {
        var backs = 0
        var backTransition: SceneTransition? = null
        override fun toWelcome(mode: NavigationMode, transition: SceneTransition?) = Unit
        override fun toCounter(args: CounterArgs, mode: NavigationMode, transition: SceneTransition?) = Unit
        override fun navBack(transition: SceneTransition?) { backs++; backTransition = transition }
    }
}
