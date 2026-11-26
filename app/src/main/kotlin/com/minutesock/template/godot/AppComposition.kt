package com.minutesock.template.godot

import com.minutesock.template.feature.example.ExampleController
import com.minutesock.template.localization.StringResources
import com.minutesock.template.nav.NavigationDestination
import com.minutesock.template.nav.navManager
import kotlinx.coroutines.CoroutineScope

enum class Destination(override val route: String) : NavigationDestination {
    Welcome("welcome"), Counter("counter"),
}

class AppComposition {
    val strings = StringResources()
    val navigator = navManager<Destination> {
        routes(Destination.entries.map { it.route })
        startAt(Destination.Welcome)
    }
    fun createExampleController(scope: CoroutineScope) = ExampleController(scope)
}

interface AppScreen {
    var composition: AppComposition
}
