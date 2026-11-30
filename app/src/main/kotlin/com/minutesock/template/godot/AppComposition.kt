package com.minutesock.template.godot

import com.minutesock.template.feature.example.IncrementController
import com.minutesock.template.feature.example.WelcomeController
import com.minutesock.localekt.LocalizedTextBindings
import com.minutesock.template.localization.createStringResources
import com.minutesock.template.nav.CounterArgs
import com.minutesock.template.nav.NavDest
import com.minutesock.navkt.NavArg
import com.minutesock.template.nav.DefaultAppNavigator
import kotlinx.coroutines.CoroutineScope

class AppComposition {
    val strings = createStringResources()
    val textBindings = LocalizedTextBindings(strings)
    val navigator = DefaultAppNavigator()

    // Each new screen supplies its own scope; controllers are never reused after scene exit.
    fun createWelcomeController(scope: CoroutineScope) = WelcomeController(scope, navigator)
    fun createExampleController(scope: CoroutineScope, args: CounterArgs) = IncrementController(scope, navigator, args)
}

interface AppScreen {
    var composition: AppComposition
    var destination: NavDest
    var navArgs: NavArg
}
