package com.minutesock.template.godot.scene

import com.minutesock.navkt.NavArg
import com.minutesock.template.godot.AppComposition
import com.minutesock.template.godot.AppScreen
import com.minutesock.template.localization.TextKeyRes
import com.minutesock.template.nav.NavDest
import com.minutesock.template.nav.SceneTransition
import godot.annotation.Script
import godot.api.Button
import godot.api.Control
import godot.api.Label
import godot.coroutines.nodeScope
import godot.extension.connectLambda
import godot.extension.getNodeAs

@Script
class SceneGame : Control(), AppScreen {
    override lateinit var composition: AppComposition
    override lateinit var destination: NavDest
    override lateinit var navArgs: NavArg

    override fun _ready() {
        val scope = nodeScope()
        val title = requireNotNull(getNodeAs<Label>("center/column/title"))
        val back = requireNotNull(getNodeAs<Button>("center/column/back"))
        back.pressed.connectLambda { composition.navigator.navBack(transition = SceneTransition.FadeBlack) }
        composition.textBindings.bind(scope) {
            title.text = composition.strings.resolve(TextKeyRes.gamePlaceholder())
            back.text = composition.strings.resolve(TextKeyRes.back())
        }
    }
}
