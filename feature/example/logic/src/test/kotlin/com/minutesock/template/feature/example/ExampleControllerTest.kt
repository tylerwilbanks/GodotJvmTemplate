package com.minutesock.template.feature.example

import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlin.test.*

class ExampleControllerTest {
    @Test
    fun inputUpdatesStateAndBackEmitsAnEffect() = runBlocking {
        val sceneJob = SupervisorJob()
        val scope = CoroutineScope(sceneJob + Dispatchers.Unconfined)
        try {
            val controller = ExampleController(scope)
            assertEquals(0, controller.state.value.count)
            controller.onEvent(ExampleEvent.Increment)
            controller.onEvent(ExampleEvent.Increment)
            assertEquals(2, controller.state.value.count)
            controller.onEvent(ExampleEvent.Back)
            assertEquals(ExampleEffect.Back, withTimeout(1000) { controller.effects.first() })
            assertEquals(2, controller.state.value.count)
        } finally {
            scope.cancel()
        }
        assertFalse(sceneJob.isActive)
    }
}
