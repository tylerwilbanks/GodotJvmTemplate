package com.minutesock.template.godot.scene

import com.minutesock.template.godot.*
import com.minutesock.template.nav.CounterArgs
import com.minutesock.template.nav.NavDest
import com.minutesock.nav.NavArg
import com.minutesock.template.godot.scene.component.SceneComponentCounterPanel
import com.minutesock.template.feature.example.*
import com.minutesock.template.localization.*
import godot.annotation.Script
import godot.api.Button
import godot.api.Control
import godot.coroutines.GodotDispatchers
import godot.extension.connectLambda
import godot.extension.getNodeAs
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.combine

@Script
class SceneCounter : Control(), AppScreen {
    override lateinit var composition: AppComposition
    override lateinit var destination: NavDest
    override lateinit var navArgs: NavArg
    private var scope: CoroutineScope? = null

    override fun _ready() {
        val counterPanel = requireNotNull(getNodeAs<SceneComponentCounterPanel>("center/column/counter_panel"))
        val back = requireNotNull(getNodeAs<Button>("center/column/back"))
        val language = requireNotNull(getNodeAs<Button>("center/column/language"))
        val activeScope = CoroutineScope(SupervisorJob() + GodotDispatchers.MainThreadDeferred)
        scope = activeScope
        val controller = composition.createExampleController(activeScope, navArgs as CounterArgs)
        counterPanel.onIncrement = { controller.onEvent(IncrementEvent.Increment) }
        back.pressed.connectLambda { controller.onEvent(IncrementEvent.Back) }
        language.pressed.connectLambda {
            composition.strings.setLanguage(if (composition.strings.language.value == "en") "es" else "en")
        }
        activeScope.launch {
            combine(controller.state, composition.strings.language) { state, _ -> state }.collect { state ->
                counterPanel.render(
                    countText = composition.strings.plural(PluralKey.ItemCount, state.count),
                    incrementText = composition.strings.text(TextKey.Increment),
                )
                back.text = composition.strings.text(TextKey.Back)
                language.text = composition.strings.text(TextKey.SwitchLanguage)
            }
        }
    }

    override fun _exitTree() {
        scope?.cancel()
        scope = null
    }
}
