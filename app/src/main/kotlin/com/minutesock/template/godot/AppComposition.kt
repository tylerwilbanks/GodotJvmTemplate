package com.minutesock.template.godot

import com.minutesock.template.feature.example.ExampleController
import com.minutesock.template.localization.StringResources
import com.minutesock.template.godot.nav.AppNavigator
import kotlinx.coroutines.CoroutineScope

class AppComposition {
    val strings = StringResources()
    fun createNavigator() = AppNavigator()
    fun createExampleController(scope: CoroutineScope) = ExampleController(scope)
}

interface AppScreen {
    var composition: AppComposition
}
