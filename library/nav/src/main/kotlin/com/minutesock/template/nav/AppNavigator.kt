package com.minutesock.template.nav

import com.minutesock.nav.*

interface AppNavigator {
    fun toWelcome(mode: NavigationMode = NavigationMode.Reset)
    fun toCounter(args: CounterArgs = CounterArgs(), mode: NavigationMode = NavigationMode.Push)
    fun navBack()
}

/** Project-specific policy; reusable mechanics are supplied by the KotlinNav artifact. */
class DefaultAppNavigator(startDestination: NavDest = NavDest.Welcome) : AppNavigator {
    private val navigation = Navigator<NavDest>(NavDest.entries, startDestination, NavDest.Welcome)
    val state = navigation.state

    override fun toWelcome(mode: NavigationMode) { navigation.navigate(NavDest.Welcome, mode = mode) }
    override fun toCounter(args: CounterArgs, mode: NavigationMode) { navigation.navigate(NavDest.Counter, args, mode) }
    override fun navBack() { navigation.navBack() }
}
