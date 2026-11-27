package com.minutesock.template.godot.scene

import com.minutesock.template.godot.*
import com.minutesock.template.nav.NavDest
import com.minutesock.nav.NavArg
import com.minutesock.template.localization.TextKey
import com.minutesock.template.feature.example.WelcomeEvent
import godot.annotation.Script
import godot.api.Button
import godot.api.Control
import godot.api.Label
import godot.coroutines.GodotDispatchers
import godot.extension.connectLambda
import godot.extension.getNodeAs
import kotlinx.coroutines.*

@Script
class SceneWelcome : Control(), AppScreen {
    override lateinit var composition: AppComposition
    override lateinit var destination: NavDest
    override lateinit var navArgs: NavArg
    private var scope: CoroutineScope? = null

    override fun _ready() {
        val title = requireNotNull(getNodeAs<Label>("center/column/title"))
        val open = requireNotNull(getNodeAs<Button>("center/column/open_counter"))
        val language = requireNotNull(getNodeAs<Button>("center/column/language"))
        val prefilled = requireNotNull(getNodeAs<Button>("center/column/open_prefilled_counter"))
        language.pressed.connectLambda {
            composition.strings.setLanguage(if (composition.strings.language.value == "en") "es" else "en")
        }
        val activeScope = CoroutineScope(SupervisorJob() + GodotDispatchers.MainThreadDeferred)
        scope = activeScope
        val controller = composition.createWelcomeController(activeScope)
        open.pressed.connectLambda { controller.onEvent(WelcomeEvent.OpenCounter) }
        prefilled.pressed.connectLambda { controller.onEvent(WelcomeEvent.OpenPrefilledCounter) }
        activeScope.launch {
            composition.strings.language.collect {
                title.text = composition.strings.text(TextKey.Welcome)
                open.text = composition.strings.text(TextKey.OpenCounter)
                prefilled.text = composition.strings.text(TextKey.OpenPrefilledCounter)
                language.text = composition.strings.text(TextKey.SwitchLanguage)
            }
        }
    }

    override fun _exitTree() {
        scope?.cancel()
        scope = null
    }
}
