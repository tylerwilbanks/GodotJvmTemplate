package com.minutesock.template.godot.scene

import com.minutesock.template.godot.*
import com.minutesock.template.godot.util.navigator
import com.minutesock.template.localization.TextKey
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
    private var scope: CoroutineScope? = null

    override fun _ready() {
        val title = requireNotNull(getNodeAs<Label>("center/column/title"))
        val open = requireNotNull(getNodeAs<Button>("center/column/open_counter"))
        val language = requireNotNull(getNodeAs<Button>("center/column/language"))
        open.pressed.connectLambda { navigator.toCounter() }
        language.pressed.connectLambda {
            composition.strings.setLanguage(if (composition.strings.language.value == "en") "es" else "en")
        }
        val activeScope = CoroutineScope(SupervisorJob() + GodotDispatchers.MainThreadDeferred)
        scope = activeScope
        activeScope.launch {
            composition.strings.language.collect {
                title.text = composition.strings.text(TextKey.Welcome)
                open.text = composition.strings.text(TextKey.OpenCounter)
                language.text = composition.strings.text(TextKey.SwitchLanguage)
            }
        }
    }

    override fun _exitTree() {
        scope?.cancel()
        scope = null
    }
}
