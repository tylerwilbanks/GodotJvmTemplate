package com.minutesock.template.feature.mainmenu

import com.minutesock.template.nav.DefaultAppNavigator
import com.minutesock.template.nav.NavDest
import kotlinx.coroutines.test.runTest
import kotlin.test.*

class MainMenuControllerTest {
    @Test
    fun playAndSettingsNavigateThroughTheFacade() = runTest {
        val navigator = DefaultAppNavigator()
        val controller = MainMenuController(backgroundScope, navigator)
        controller.onEvent(MainMenuEvent.Play)
        assertEquals(NavDest.Game, navigator.state.value.destination)
        navigator.toMainMenu()
        controller.onEvent(MainMenuEvent.Settings)
        assertEquals(NavDest.Settings, navigator.state.value.destination)
    }
}
