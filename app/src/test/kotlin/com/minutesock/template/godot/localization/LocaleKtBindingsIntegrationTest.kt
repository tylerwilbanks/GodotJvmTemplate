package com.minutesock.template.godot.localization

import com.minutesock.localekt.Language
import com.minutesock.localekt.LocalizedTextBindings
import com.minutesock.template.feature.example.WelcomeState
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
