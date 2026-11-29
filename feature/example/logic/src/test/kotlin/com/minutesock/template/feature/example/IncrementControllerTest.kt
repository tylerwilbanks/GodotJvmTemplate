package com.minutesock.template.feature.example

import com.minutesock.template.nav.*
import com.minutesock.navkt.*
import com.minutesock.localekt.Language
import com.minutesock.template.localization.createStringResources
import kotlinx.coroutines.*
import kotlin.test.*

class IncrementControllerTest {
    private class FakeNavigator : AppNavigator {
        val counters = mutableListOf<Pair<CounterArgs, NavigationMode>>()
        var backs = 0
        override fun toWelcome(mode: NavigationMode) = Unit
        override fun toCounter(args: CounterArgs, mode: NavigationMode) { counters += args to mode }
        override fun navBack() { backs++ }
    }

    @Test
    fun counterInitializesFromArgsAndBackCallsInjectedNavigator() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val navigator = FakeNavigator()
            val controller = IncrementController(scope, navigator, CounterArgs(5))
            assertEquals(5, controller.state.value.count)
            controller.onEvent(IncrementEvent.Increment)
            controller.onEvent(IncrementEvent.Increment)
            assertEquals(7, controller.state.value.count)
            controller.onEvent(IncrementEvent.Back)
            assertEquals(1, navigator.backs)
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
            assertEquals(listOf(CounterArgs() to NavigationMode.Push, CounterArgs(5) to NavigationMode.Push), navigator.counters)
            val strings = createStringResources()
            val state = controller.state.value
            assertEquals(state.prefilledCount, navigator.counters.last().first.initialCount)
            assertEquals("Open counter with 5 items", strings.resolve(state.prefilledCounterText))
            strings.setLanguage(Language.Spanish)
            assertEquals("Abrir contador con 5 elementos", strings.resolve(state.prefilledCounterText))
            assertEquals("Abrir contador con 8 elementos", strings.resolve(state.copy(prefilledCount = 8).prefilledCounterText))
        } finally { scope.cancel() }
    }
}
