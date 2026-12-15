package com.minutesock.template.godot

import com.minutesock.localekt.LocalizedTextBindings
import com.minutesock.navkt.NavArg
import com.minutesock.template.data.local.GameDatabase
import com.minutesock.template.domain.settings.RoomSettingsRepository
import com.minutesock.template.domain.settings.SettingsStore
import com.minutesock.template.feature.mainmenu.MainMenuController
import com.minutesock.template.feature.settings.SettingsController
import com.minutesock.template.godot.nav.FadeTransitionPlayer
import com.minutesock.template.godot.nav.SceneTransitionRegistry
import com.minutesock.template.godot.nav.SwipeTransitionPlayer
import com.minutesock.template.localization.createStringResources
import com.minutesock.template.nav.DefaultAppNavigator
import com.minutesock.template.nav.NavDest
import com.minutesock.template.nav.SceneTransition
import godot.core.Color
import kotlinx.coroutines.CoroutineScope

class AppComposition(private val database: GameDatabase) : AutoCloseable {
    val settings = SettingsStore(RoomSettingsRepository(database.settingsDao()))
    val strings = createStringResources()
    val textBindings = LocalizedTextBindings(strings)
    val navigator = DefaultAppNavigator()
    val transitions = SceneTransitionRegistry(mapOf(
        SceneTransition.FadeBlack to { FadeTransitionPlayer(Color(0.0, 0.0, 0.0, 1.0)) },
        SceneTransition.FadeWhite to { FadeTransitionPlayer(Color(1.0, 1.0, 1.0, 1.0)) },
        SceneTransition.Swipe to { SwipeTransitionPlayer() },
    ))

    fun createMainMenuController(scope: CoroutineScope) = MainMenuController(scope, navigator)
    fun createSettingsController(scope: CoroutineScope) = SettingsController(scope, navigator, settings)
    override fun close() { database.close() }
}

interface AppScreen {
    var composition: AppComposition
    var destination: NavDest
    var navArgs: NavArg
}
