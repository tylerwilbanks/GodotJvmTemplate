package com.minutesock.template.feature.mainmenu

import com.minutesock.template.domain.Controller
import com.minutesock.template.nav.AppNavigator
import com.minutesock.template.nav.SceneTransition
import kotlinx.coroutines.CoroutineScope

enum class MainMenuEvent { Play, Settings }

class MainMenuController(
    override val controllerScope: CoroutineScope,
    private val navigator: AppNavigator,
) : Controller {
    fun onEvent(event: MainMenuEvent) {
        when (event) {
            MainMenuEvent.Play -> navigator.toGame(transition = SceneTransition.FadeBlack)
            MainMenuEvent.Settings -> navigator.toSettings(transition = SceneTransition.FadeBlack)
        }
    }
}
