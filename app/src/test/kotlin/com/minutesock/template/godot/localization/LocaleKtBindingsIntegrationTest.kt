package com.minutesock.template.godot.localization

import com.minutesock.template.feature.example.repository.CounterRepository
import com.minutesock.template.feature.example.repository.CounterSnapshot
import kotlinx.coroutines.flow.Flow
import com.minutesock.localekt.Language
import com.minutesock.localekt.LocalizedTextBindings
import com.minutesock.template.feature.example.WelcomeState
import com.minutesock.template.feature.example.IncrementController
import com.minutesock.template.feature.example.IncrementEvent
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.SceneTransition
import com.minutesock.template.nav.CounterArgs
import com.minutesock.navkt.NavigationMode
import com.minutesock.template.localization.TextKeyRes
import com.minutesock.template.localization.createStringResources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LocaleKtBindingsIntegrationTest {
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun realControllerStateSelectorsSkipUnchangedUiRegions() = runTest {
        val navigator = object : AppNavigator {
            override fun toWelcome(mode: NavigationMode, transition: SceneTransition?) = Unit
            override fun toCounter(args: CounterArgs, mode: NavigationMode, transition: SceneTransition?) = Unit
            override fun navBack(transition: SceneTransition?) = Unit
        }
        val controller = IncrementController(backgroundScope, navigator, CounterArgs(0, emptyList(), 0), UnusedCounterRepository)
        val strings = createStringResources()
        val bindings = LocalizedTextBindings(strings)
        var counterRenders = 0
        var inventoryRenders = 0
        var experienceRenders = 0
        val staticCaptions = mutableListOf<String>()
        bindings.start(backgroundScope)
        bindings.bind(backgroundScope, controller.state, select = { it.count }) { counterRenders++ }
        bindings.bind(backgroundScope, controller.state, select = { it.inventory }) { inventoryRenders++ }
        bindings.bind(backgroundScope, controller.state, select = { it.experience }) { experienceRenders++ }
        bindings.bind(bindingScope = backgroundScope) {
            staticCaptions += strings.resolve(TextKeyRes.back())
        }
        runCurrent()
        assertEquals(listOf(1, 1, 1), listOf(counterRenders, inventoryRenders, experienceRenders))
        controller.onEvent(IncrementEvent.Increment)
        runCurrent()
        assertEquals(listOf(2, 1, 1), listOf(counterRenders, inventoryRenders, experienceRenders))
        controller.onEvent(IncrementEvent.AddInventoryItem)
        runCurrent()
        assertEquals(listOf(2, 2, 1), listOf(counterRenders, inventoryRenders, experienceRenders))
        controller.onEvent(IncrementEvent.GainExperience)
        runCurrent()
        assertEquals(listOf(2, 2, 2), listOf(counterRenders, inventoryRenders, experienceRenders))
        assertEquals(listOf("Back"), staticCaptions)
        strings.setLanguage(Language.Spanish)
        runCurrent()
        assertEquals(listOf(3, 3, 3), listOf(counterRenders, inventoryRenders, experienceRenders))
        assertEquals(listOf("Back", "Volver"), staticCaptions)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test
    fun publishedBindingsRefreshProjectResourcesForStateAndLanguageChanges() = runTest {
        val strings = createStringResources()
        val bindings = LocalizedTextBindings(strings)
        val bindingScope = CoroutineScope(backgroundScope.coroutineContext + SupervisorJob(backgroundScope.coroutineContext[Job]))
        val state = MutableStateFlow(WelcomeState())
        val rendered = mutableListOf<String>()
        bindings.start(backgroundScope)
        bindings.bind(bindingScope = bindingScope, state = state) { rendered += strings.resolve(it.prefilledCounterText) }
        runCurrent()
        state.value = state.value.copy(prefilledCount = 8)
        runCurrent()
        strings.setLanguage(Language.Spanish)
        runCurrent()
        assertEquals(listOf("Open counter (5) (Non-Persist)", "Open counter (8) (Non-Persist)", "Abrir contador (8) (No Persistente)"), rendered)
        bindingScope.cancel()
        strings.setLanguage(Language.English)
        runCurrent()
        assertEquals(3, rendered.size)
    }

    private object UnusedCounterRepository : CounterRepository {
        override suspend fun initialize(): CounterSnapshot = error("Temporary counter must not access persistence")
        override fun observe(): Flow<CounterSnapshot> = error("Temporary counter must not access persistence")
        override suspend fun increment(): Unit = error("Temporary counter must not access persistence")
        override suspend fun addInventoryItem(): Unit = error("Temporary counter must not access persistence")
        override suspend fun gainExperience(): Unit = error("Temporary counter must not access persistence")
    }
}
