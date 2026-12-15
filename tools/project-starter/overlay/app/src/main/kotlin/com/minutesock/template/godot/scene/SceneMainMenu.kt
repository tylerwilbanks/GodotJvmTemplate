package com.minutesock.template.godot.scene

import com.minutesock.navkt.NavArg
import com.minutesock.template.feature.mainmenu.MainMenuEvent
import com.minutesock.template.godot.AppComposition
import com.minutesock.template.godot.AppScreen
import com.minutesock.template.localization.TextKeyRes
import com.minutesock.template.nav.NavDest
import godot.annotation.Script
import godot.api.Button
import godot.api.Control
import godot.api.Label
import godot.coroutines.nodeScope
import godot.extension.connectLambda
import godot.extension.getNodeAs

@Script
class SceneMainMenu : Control(), AppScreen {
    override lateinit var composition: AppComposition
    override lateinit var destination: NavDest
    override lateinit var navArgs: NavArg

    override fun _ready() {
        val scope = nodeScope()
        val title = requireNotNull(getNodeAs<Label>("center/column/title"))
        val play = requireNotNull(getNodeAs<Button>("center/column/play"))
        val settings = requireNotNull(getNodeAs<Button>("center/column/settings"))
        val quit = requireNotNull(getNodeAs<Button>("center/column/quit"))
        val controller = composition.createMainMenuController(scope)
        play.pressed.connectLambda { controller.onEvent(MainMenuEvent.Play) }
        settings.pressed.connectLambda { controller.onEvent(MainMenuEvent.Settings) }
        quit.pressed.connectLambda { requireNotNull(getTree()).quit() }
        composition.textBindings.bind(scope) {
            title.text = composition.strings.resolve(TextKeyRes.appName())
            play.text = composition.strings.resolve(TextKeyRes.play())
            settings.text = composition.strings.resolve(TextKeyRes.settings())
            quit.text = composition.strings.resolve(TextKeyRes.quit())
        }
    }
}
