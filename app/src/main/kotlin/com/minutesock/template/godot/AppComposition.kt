package com.minutesock.template.godot

import com.minutesock.template.feature.example.IncrementController
import com.minutesock.template.feature.example.WelcomeController
import com.minutesock.template.localization.StringResources
import com.minutesock.template.nav.CounterArgs
import com.minutesock.template.nav.NavDest
import com.minutesock.nav.NavArg
import com.minutesock.template.nav.DefaultAppNavigator
import kotlinx.coroutines.CoroutineScope

class AppComposition {
    val strings = StringResources()
    val navigator = DefaultAppNavigator()
    fun createWelcomeController(scope: CoroutineScope) = WelcomeController(scope, navigator)
    fun createExampleController(scope: CoroutineScope, args: CounterArgs) = IncrementController(scope, navigator, args)
}

interface AppScreen {
    var composition: AppComposition
    var destination: NavDest
    var navArgs: NavArg
}
