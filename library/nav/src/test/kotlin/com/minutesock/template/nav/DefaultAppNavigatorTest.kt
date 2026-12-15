package com.minutesock.template.nav

import com.minutesock.navkt.*
import kotlin.test.*

class DefaultAppNavigatorTest {
    @Test
    fun transitionsArePerCallAndDefaultToImmediateNavigation() {
        val navigator = DefaultAppNavigator()
        assertNull(navigator.state.value.transition)
        for (mode in NavigationMode.entries) {
            for (transition in SceneTransition.entries) {
                navigator.toWelcome()
                navigator.toCounter(CounterArgs(5, emptyList(), 0), mode, transition = transition)
                assertEquals(transition.navigationTransition, navigator.state.value.transition)
                assertEquals(CounterArgs(5, emptyList(), 0), navigator.state.value.args)
                navigator.toWelcome(transition = transition)
                assertEquals(transition.navigationTransition, navigator.state.value.transition)
                navigator.toCounter()
                assertNull(navigator.state.value.transition)
                navigator.toWelcome()
                assertNull(navigator.state.value.transition)
            }
        }
    }

    @Test
    fun backUsesRequestedTransitionRatherThanRestoringThePreviousAnimation() {
        val navigator = DefaultAppNavigator()
        navigator.toCounter(CounterArgs(5, emptyList(), 0), transition = SceneTransition.FadeBlack)
        navigator.toWelcome(NavigationMode.Push, transition = SceneTransition.FadeWhite)
        navigator.navBack(transition = SceneTransition.FadeBlack)
        assertEquals(SceneTransition.FadeBlack.navigationTransition, navigator.state.value.transition)
        assertEquals(CounterArgs(5, emptyList(), 0), navigator.state.value.args)
        navigator.navBack()
        assertNull(navigator.state.value.transition)
        assertEquals(NavDest.Welcome, navigator.state.value.destination)

        val direct = DefaultAppNavigator(NavDest.Counter)
        direct.navBack(transition = SceneTransition.FadeWhite)
        assertEquals(NavDest.Welcome, direct.state.value.destination)
        assertEquals(SceneTransition.FadeWhite.navigationTransition, direct.state.value.transition)
    }

    @Test
    fun namedMethodsHavePushAndResetDefaults() {
        val implementation = DefaultAppNavigator()
        val navigator: AppNavigator = implementation
        navigator.toCounter(CounterArgs(5, emptyList(), 0))
        assertEquals(listOf(NavigationEntry(NavDest.Welcome), NavigationEntry(NavDest.Counter, CounterArgs(5, emptyList(), 0))), implementation.state.value.backStack)
        navigator.toWelcome()
        assertEquals(listOf(NavigationEntry(NavDest.Welcome)), implementation.state.value.backStack)
        assertEquals(NavigationAction.Reset, implementation.state.value.action)
    }

    @Test
    fun eachNamedMethodHonorsEveryMode() {
        for (mode in NavigationMode.entries) {
            val implementation = DefaultAppNavigator()
            val navigator: AppNavigator = implementation
            navigator.toCounter(CounterArgs(1, emptyList(), 0))
            navigator.toCounter(CounterArgs(2, emptyList(), 0), mode)
            val counter = NavigationEntry(NavDest.Counter, CounterArgs(2, emptyList(), 0))
            val expected = when (mode) {
                NavigationMode.Push -> listOf(NavigationEntry(NavDest.Welcome), NavigationEntry(NavDest.Counter, CounterArgs(1, emptyList(), 0)), counter)
                NavigationMode.Replace -> listOf(NavigationEntry(NavDest.Welcome), counter)
                NavigationMode.Reset -> listOf(counter)
            }
            assertEquals(expected, implementation.state.value.backStack)
            val second = DefaultAppNavigator()
            second.toCounter(CounterArgs(5, emptyList(), 0))
            second.toWelcome(mode)
            val welcomeStack = when (mode) {
                NavigationMode.Push -> listOf(NavigationEntry(NavDest.Welcome), NavigationEntry(NavDest.Counter, CounterArgs(5, emptyList(), 0)), NavigationEntry(NavDest.Welcome))
                NavigationMode.Replace -> listOf(NavigationEntry(NavDest.Welcome), NavigationEntry(NavDest.Welcome))
                NavigationMode.Reset -> listOf(NavigationEntry(NavDest.Welcome))
            }
            assertEquals(welcomeStack, second.state.value.backStack)
        }
    }

    @Test
    fun backRestoresArgumentsAndFallsBackToWelcomeAtRoot() {
        val implementation = DefaultAppNavigator()
        implementation.toCounter(CounterArgs(5, emptyList(), 0))
        implementation.toWelcome(NavigationMode.Push)
        implementation.navBack()
        assertEquals(NavDest.Counter, implementation.state.value.destination)
        assertEquals(CounterArgs(5, emptyList(), 0), implementation.state.value.args)
        implementation.navBack()
        assertEquals(NavDest.Welcome, implementation.state.value.destination)
        assertSame(EmptyNavArg, implementation.state.value.args)
        implementation.navBack()
        assertEquals(listOf(NavigationEntry(NavDest.Welcome)), implementation.state.value.backStack)
        val direct = DefaultAppNavigator(NavDest.Counter)
        direct.navBack()
        assertEquals(listOf(NavigationEntry(NavDest.Welcome)), direct.state.value.backStack)
    }
}
