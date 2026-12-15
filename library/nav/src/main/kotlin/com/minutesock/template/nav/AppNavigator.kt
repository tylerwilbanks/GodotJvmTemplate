package com.minutesock.template.nav

import com.minutesock.navkt.*

/** Per-navigation animation choice; null on navigator methods means immediate navigation. */
enum class SceneTransition(val navigationTransition: NavigationTransition) {
    FadeBlack(NavigationTransition("fade_black")),
    FadeWhite(NavigationTransition("fade_white")),
    Swipe(NavigationTransition("swipe"));
}

interface AppNavigator {
    fun toWelcome(mode: NavigationMode = NavigationMode.Reset, transition: SceneTransition? = null)
    fun toCounter(args: CounterArgs = CounterArgs(), mode: NavigationMode = NavigationMode.Push, transition: SceneTransition? = null)
    fun navBack(transition: SceneTransition? = null)
}

/** Project-specific policy; reusable mechanics are supplied by the NavKt artifact. */
class DefaultAppNavigator(startDestination: NavDest = NavDest.Welcome) : AppNavigator {
    private val navigation = Navigator<NavDest>(NavDest.entries, startDestination, NavDest.Welcome)
    val state = navigation.state

    override fun toWelcome(mode: NavigationMode, transition: SceneTransition?) {
        navigation.navigate(NavDest.Welcome, mode = mode, transition = transition?.navigationTransition)
    }

    override fun toCounter(args: CounterArgs, mode: NavigationMode, transition: SceneTransition?) {
        navigation.navigate(NavDest.Counter, args, mode, transition?.navigationTransition)
    }

    override fun navBack(transition: SceneTransition?) {
        navigation.navBack(transition?.navigationTransition)
    }
}
