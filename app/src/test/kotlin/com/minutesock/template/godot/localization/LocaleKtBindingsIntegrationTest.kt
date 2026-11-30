package com.minutesock.template.godot.localization

import com.minutesock.localekt.Language
import com.minutesock.localekt.LocalizedTextBindings
import com.minutesock.template.feature.example.WelcomeState
import com.minutesock.template.feature.example.IncrementController
import com.minutesock.template.feature.example.IncrementEvent
import com.minutesock.template.nav.AppNavigator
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
            override fun toWelcome(mode: NavigationMode) = Unit
            override fun toCounter(args: CounterArgs, mode: NavigationMode) = Unit
            override fun navBack() = Unit
        }
        val controller = IncrementController(backgroundScope, navigator, CounterArgs())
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
        assertEquals(listOf("Open counter with 5 items", "Open counter with 8 items", "Abrir contador con 8 elementos"), rendered)
        bindingScope.cancel()
        strings.setLanguage(Language.English)
        runCurrent()
        assertEquals(3, rendered.size)
    }
}
