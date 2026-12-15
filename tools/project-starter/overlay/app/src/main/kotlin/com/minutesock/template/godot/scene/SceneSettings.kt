package com.minutesock.template.godot.scene

import com.minutesock.localekt.StringArg
import com.minutesock.navkt.NavArg
import com.minutesock.template.feature.settings.SettingsEvent
import com.minutesock.template.godot.AppComposition
import com.minutesock.template.godot.AppScreen
import com.minutesock.template.localization.TextKeyRes
import com.minutesock.template.nav.NavDest
import godot.annotation.Script
import godot.api.Button
import godot.api.Control
import godot.api.HSlider
import godot.api.Label
import godot.coroutines.nodeScope
import godot.extension.connectLambda
import godot.extension.getNodeAs

@Script
class SceneSettings : Control(), AppScreen {
    override lateinit var composition: AppComposition
    override lateinit var destination: NavDest
    override lateinit var navArgs: NavArg

    override fun _ready() {
        val scope = nodeScope()
        val title = requireNotNull(getNodeAs<Label>("center/column/title"))
        val language = requireNotNull(getNodeAs<Button>("center/column/language"))
        val volumeLabel = requireNotNull(getNodeAs<Label>("center/column/volume_label"))
        val volume = requireNotNull(getNodeAs<HSlider>("center/column/volume"))
        val status = requireNotNull(getNodeAs<Label>("center/column/status"))
        val retry = requireNotNull(getNodeAs<Button>("center/column/retry"))
        val back = requireNotNull(getNodeAs<Button>("center/column/back"))
        val controller = composition.createSettingsController(scope)
        language.pressed.connectLambda { controller.onEvent(SettingsEvent.SwitchLanguage) }
        volume.valueChanged.connectLambda { value -> controller.onEvent(SettingsEvent.SetSfxVolume(value.toInt())) }
        retry.pressed.connectLambda { controller.onEvent(SettingsEvent.Retry) }
        back.pressed.connectLambda { controller.onEvent(SettingsEvent.Back) }
        composition.textBindings.bind(scope) {
            title.text = composition.strings.resolve(TextKeyRes.settings())
            language.text = composition.strings.resolve(TextKeyRes.switchLanguage())
            retry.text = composition.strings.resolve(TextKeyRes.retry())
            back.text = composition.strings.resolve(TextKeyRes.back())
        }
        composition.textBindings.bind(scope, controller.state, select = { it.settings.sfxVolumePercent }) { percent ->
            volume.setValueNoSignal(percent.toDouble())
            volumeLabel.text = composition.strings.resolve(TextKeyRes.sfxVolume(percent = StringArg.Number(percent)))
        }
        composition.textBindings.bind(scope, controller.state, select = { it.ready to it.hasError }) { (ready, error) ->
            language.disabled = !ready
            volume.editable = ready
            status.visible = !ready || error
            status.text = when {
                error -> composition.strings.resolve(TextKeyRes.settingsFailure())
                !ready -> composition.strings.resolve(TextKeyRes.loadingSettings())
                else -> ""
            }
            retry.visible = error
        }
    }
}
