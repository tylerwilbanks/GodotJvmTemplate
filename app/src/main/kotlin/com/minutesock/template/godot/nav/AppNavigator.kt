package com.minutesock.template.godot.nav

import com.minutesock.template.godot.scene.ScenePath
import com.minutesock.template.nav.Navigator

/** Consumer-owned navigation policy. Generic back-stack mechanics live in library/nav. */
class AppNavigator(startDestination: NavDest = NavDest.Welcome) : Navigator<NavDest>(
    paths = ScenePath.entries,
    startDestination = startDestination,
    backFallback = NavDest.Welcome,
) {
    fun toWelcome() { resetTo(NavDest.Welcome) }
    fun toCounter() { navigateTo(NavDest.Counter) }
}
