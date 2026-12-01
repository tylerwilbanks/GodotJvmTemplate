package com.minutesock.template.godot.scene.component

import godot.annotation.Script
import godot.api.Button
import godot.api.Label
import godot.api.PanelContainer
import godot.extension.connectLambda
import godot.extension.getNodeAs

/** Reusable UI only: the parent supplies localized text and handles input. */
@Script
class SceneComponentCounterPanel : PanelContainer() {
    private lateinit var count: Label
    private lateinit var increment: Button
    var onIncrement: () -> Unit = {}

    override fun _ready() {
        count = requireNotNull(getNodeAs("margin/column/count"))
        increment = requireNotNull(getNodeAs("margin/column/increment"))
        // Connect once. Rendering never adds handlers or rebuilds the hierarchy.
        increment.pressed.connectLambda { onIncrement() }
    }

    fun setIncrementEnabled(enabled: Boolean) { increment.disabled = !enabled }

    fun render(countText: String, incrementText: String) {
        if (count.text != countText) count.text = countText
        if (increment.text != incrementText) increment.text = incrementText
    }
}
