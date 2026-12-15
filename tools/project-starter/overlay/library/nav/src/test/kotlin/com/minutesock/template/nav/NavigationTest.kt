package com.minutesock.template.nav

import com.minutesock.navkt.EmptyNavArg
import com.minutesock.navkt.NavigationMode
import kotlin.test.*

class NavigationTest {
    @Test
    fun everyDestinationHasEmptyArgumentsAndNamedRoutesHonorModes() {
        for (mode in NavigationMode.entries) {
            for (destination in NavDest.entries) {
                val navigator = DefaultAppNavigator()
                if (destination == NavDest.Game) navigator.toSettings() else navigator.toGame()
                when (destination) {
                    NavDest.MainMenu -> navigator.toMainMenu(mode)
                    NavDest.Game -> navigator.toGame(mode)
                    NavDest.Settings -> navigator.toSettings(mode)
                }
                assertEquals(destination, navigator.state.value.destination)
                assertSame(EmptyNavArg, navigator.state.value.args)
                assertEquals(when (mode) {
                    NavigationMode.Push -> 3
                    NavigationMode.Replace -> 2
                    NavigationMode.Reset -> 1
                }, navigator.state.value.backStack.size)
            }
        }
    }

    @Test
    fun backRestoresTheMenuAndTransitionsStayPerCall() {
        val navigator = DefaultAppNavigator()
        navigator.toSettings(transition = SceneTransition.FadeBlack)
        assertEquals(SceneTransition.FadeBlack.navigationTransition, navigator.state.value.transition)
        navigator.navBack()
        assertEquals(NavDest.MainMenu, navigator.state.value.destination)
        assertNull(navigator.state.value.transition)
        navigator.navBack()
        assertEquals(1, navigator.state.value.backStack.size)
        navigator.toGame()
        navigator.toMainMenu()
        assertEquals(1, navigator.state.value.backStack.size)
    }
}
