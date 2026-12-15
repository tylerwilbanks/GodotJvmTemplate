package com.minutesock.template.nav

import com.minutesock.navkt.NavigationMode
import com.minutesock.navkt.NavigationTransition
import com.minutesock.navkt.Navigator

enum class SceneTransition(val navigationTransition: NavigationTransition) {
    FadeBlack(NavigationTransition("fade_black")),
    FadeWhite(NavigationTransition("fade_white")),
    Swipe(NavigationTransition("swipe"));
}

interface AppNavigator {
    fun toMainMenu(mode: NavigationMode = NavigationMode.Reset, transition: SceneTransition? = null)
    fun toGame(mode: NavigationMode = NavigationMode.Push, transition: SceneTransition? = null)
    fun toSettings(mode: NavigationMode = NavigationMode.Push, transition: SceneTransition? = null)
    fun navBack(transition: SceneTransition? = null)
}

class DefaultAppNavigator(startDestination: NavDest = NavDest.MainMenu) : AppNavigator {
    private val navigation = Navigator<NavDest>(NavDest.entries, startDestination, NavDest.MainMenu)
    val state = navigation.state

    override fun toMainMenu(mode: NavigationMode, transition: SceneTransition?) {
        navigation.navigate(NavDest.MainMenu, mode = mode, transition = transition?.navigationTransition)
    }
    override fun toGame(mode: NavigationMode, transition: SceneTransition?) {
        navigation.navigate(NavDest.Game, mode = mode, transition = transition?.navigationTransition)
    }
    override fun toSettings(mode: NavigationMode, transition: SceneTransition?) {
        navigation.navigate(NavDest.Settings, mode = mode, transition = transition?.navigationTransition)
    }
    override fun navBack(transition: SceneTransition?) { navigation.navBack(transition?.navigationTransition) }
}
