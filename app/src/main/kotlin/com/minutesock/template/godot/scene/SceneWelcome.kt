package com.minutesock.template.godot.scene

import com.minutesock.localekt.Language
import com.minutesock.template.godot.*
import com.minutesock.template.nav.NavDest
import com.minutesock.navkt.NavArg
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
            composition.strings.setLanguage(if (composition.strings.language.value == Language.English) Language.Spanish else Language.English)
        }
        // todo make the scope automatically created and set as scope
        // todo think deeply about the lifetime of these app screen scopes and possibly scene main scope being the same length?
        // todo I change this dispatcher scope to main thread. is that okay over deferred? idk why we would ever want deferred outside of possibly sceneMain because of nav ?
        val activeScope = CoroutineScope(SupervisorJob() + GodotDispatchers.MainThread)
        scope = activeScope
        val controller = composition.createWelcomeController(activeScope)
        composition.textBindings.bind(activeScope, controller.state) { state ->
            title.text = composition.strings.resolve(state.titleText)
            open.text = composition.strings.resolve(state.openCounterText)
            prefilled.text = composition.strings.resolve(state.prefilledCounterText)
            language.text = composition.strings.resolve(state.languageText)
        }
        open.pressed.connectLambda { controller.onEvent(WelcomeEvent.OpenCounter) }
        prefilled.pressed.connectLambda { controller.onEvent(WelcomeEvent.OpenPrefilledCounter) }
    }

    override fun _exitTree() {
        scope?.cancel()
        scope = null
    }
}
