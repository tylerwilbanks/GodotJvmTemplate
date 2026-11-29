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

    // todo have a think about this scene scope passed into controllers and what happens if scene scope is destroyed / recreated but never updated for the controller?
    // I guess a new controller will be created in _onReady() again which will be fine?
    // I want state preserved when you background the app and resume it, only fine to lose state when the app is killed.

    fun createWelcomeController(scope: CoroutineScope) = WelcomeController(scope, navigator)
    fun createExampleController(scope: CoroutineScope, args: CounterArgs) = IncrementController(scope, navigator, args)
}

interface AppScreen {
    var composition: AppComposition
    var destination: NavDest
    var navArgs: NavArg
}
