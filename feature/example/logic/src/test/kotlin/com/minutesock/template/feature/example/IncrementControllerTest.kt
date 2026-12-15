package com.minutesock.template.feature.example

import com.minutesock.template.feature.example.repository.CounterRepository
import com.minutesock.template.feature.example.repository.CounterSnapshot
import kotlinx.coroutines.flow.Flow
import com.minutesock.template.nav.*
import com.minutesock.navkt.*
import com.minutesock.localekt.Language
import com.minutesock.template.localization.createStringResources
import kotlinx.coroutines.*
import kotlin.test.*

class IncrementControllerTest {
    @Test
    fun selectorExampleUpdatesOneImmutableBranchAtATimeAndEnforcesInventoryCapacity() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = IncrementController(scope, FakeNavigator(), CounterArgs(5, emptyList(), 0), UnusedCounterRepository)
            val initial = controller.state.value
            controller.onEvent(IncrementEvent.Increment)
            assertEquals(6, controller.state.value.count)
            assertSame(initial.inventory, controller.state.value.inventory)
            assertSame(initial.experience, controller.state.value.experience)
            val inventoryBefore = controller.state.value.inventory
            controller.onEvent(IncrementEvent.AddInventoryItem)
            assertEquals(listOf(1), controller.state.value.inventory.itemIds)
            assertTrue(inventoryBefore.itemIds.isEmpty())
            assertSame(initial.experience, controller.state.value.experience)
            controller.onEvent(IncrementEvent.GainExperience)
            assertEquals(10, controller.state.value.experience.points)
            assertEquals(6, controller.state.value.count)
            repeat(5) { controller.onEvent(IncrementEvent.AddInventoryItem) }
            assertEquals(listOf(1, 2, 3), controller.state.value.inventory.itemIds)
            assertTrue(controller.state.value.inventory.isFull)
        } finally { scope.cancel() }
    }

    private class FakeNavigator : AppNavigator {
        val counters = mutableListOf<Pair<CounterArgs, NavigationMode>>()
        var backs = 0
        val counterTransitions = mutableListOf<SceneTransition?>()
        var backTransition: SceneTransition? = null
        override fun toWelcome(mode: NavigationMode, transition: SceneTransition?) = Unit
        override fun toCounter(args: CounterArgs, mode: NavigationMode, transition: SceneTransition?) {
            counters += args to mode
            counterTransitions += transition
        }
        override fun navBack(transition: SceneTransition?) { backs++; backTransition = transition }
    }

    @Test
    fun counterInitializesFromArgsAndBackCallsInjectedNavigator() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val navigator = FakeNavigator()
            val controller = IncrementController(scope, navigator, CounterArgs(5, emptyList(), 0), UnusedCounterRepository)
            assertEquals(5, controller.state.value.count)
            controller.onEvent(IncrementEvent.Increment)
            controller.onEvent(IncrementEvent.Increment)
            assertEquals(7, controller.state.value.count)
            controller.onEvent(IncrementEvent.Back)
            assertEquals(1, navigator.backs)
            assertEquals(SceneTransition.FadeBlack, navigator.backTransition)
            assertEquals(7, controller.state.value.count)
        } finally { scope.cancel() }
    }

    @Test
    fun welcomeRequestsDefaultAndPrefilledCounters() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val navigator = FakeNavigator()
            val controller = WelcomeController(scope, navigator)
            controller.onEvent(WelcomeEvent.OpenCounter)
            controller.onEvent(WelcomeEvent.OpenPrefilledCounter)
            assertEquals(listOf(CounterArgs() to NavigationMode.Push, CounterArgs(5, emptyList(), 0) to NavigationMode.Push), navigator.counters)
            assertEquals(listOf<SceneTransition?>(SceneTransition.FadeBlack, SceneTransition.Swipe), navigator.counterTransitions)
            val strings = createStringResources()
            val state = controller.state.value
            assertEquals(state.prefilledCount, navigator.counters.last().first.initialCount)
            assertEquals("Open counter (5) (Non-Persist)", strings.resolve(state.prefilledCounterText))
            strings.setLanguage(Language.Spanish)
            assertEquals("Abrir contador (5) (No Persistente)", strings.resolve(state.prefilledCounterText))
            assertEquals("Abrir contador (8) (No Persistente)", strings.resolve(state.copy(prefilledCount = 8).prefilledCounterText))
        } finally { scope.cancel() }
    }

    private object UnusedCounterRepository : CounterRepository {
        override suspend fun initialize(): CounterSnapshot = error("Temporary counter must not access persistence")
        override fun observe(): Flow<CounterSnapshot> = error("Temporary counter must not access persistence")
        override suspend fun increment(): Unit = error("Temporary counter must not access persistence")
        override suspend fun addInventoryItem(): Unit = error("Temporary counter must not access persistence")
        override suspend fun gainExperience(): Unit = error("Temporary counter must not access persistence")
    }
}
