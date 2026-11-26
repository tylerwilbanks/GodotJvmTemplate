package com.minutesock.template.godot.scene

import com.minutesock.template.godot.*
import com.minutesock.template.godot.util.navigator
import com.minutesock.template.feature.example.*
import com.minutesock.template.localization.*
import godot.annotation.Script
import godot.api.Button
import godot.api.Control
import godot.api.Label
import godot.coroutines.GodotDispatchers
import godot.extension.connectLambda
import godot.extension.getNodeAs
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.combine

@Script
class SceneCounter : Control(), AppScreen {
    override lateinit var composition: AppComposition
    private var scope: CoroutineScope? = null

    override fun _ready() {
        val count = requireNotNull(getNodeAs<Label>("center/column/count"))
        val increment = requireNotNull(getNodeAs<Button>("center/column/increment"))
        val back = requireNotNull(getNodeAs<Button>("center/column/back"))
        val language = requireNotNull(getNodeAs<Button>("center/column/language"))
        val activeScope = CoroutineScope(SupervisorJob() + GodotDispatchers.MainThreadDeferred)
        scope = activeScope
        val controller = composition.createExampleController(activeScope)
        increment.pressed.connectLambda { controller.onEvent(ExampleEvent.Increment) }
        back.pressed.connectLambda { controller.onEvent(ExampleEvent.Back) }
        language.pressed.connectLambda {
            composition.strings.setLanguage(if (composition.strings.language.value == "en") "es" else "en")
        }
        activeScope.launch {
            combine(controller.state, composition.strings.language) { state, _ -> state }.collect { state ->
                count.text = composition.strings.plural(PluralKey.ItemCount, state.count)
                increment.text = composition.strings.text(TextKey.Increment)
                back.text = composition.strings.text(TextKey.Back)
                language.text = composition.strings.text(TextKey.SwitchLanguage)
            }
        }
        activeScope.launch {
            controller.effects.collect { effect ->
                when (effect) { ExampleEffect.Back -> navigator.navBack() }
            }
        }
    }

    override fun _exitTree() {
        scope?.cancel()
        scope = null
    }
}
