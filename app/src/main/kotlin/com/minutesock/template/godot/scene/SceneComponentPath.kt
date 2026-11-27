package com.minutesock.template.godot.scene

import com.minutesock.template.godot.scene.component.SceneComponentCounterPanel

/** Frontend resource definitions only; components never enter the navigation graph. */
enum class SceneComponentPath(val resource: SceneResource) {
    CounterPanel(SceneResource(
        path = "res://scene/component/scene_component_counter_panel.tscn",
        sceneType = SceneComponentCounterPanel::class,
    ));
}
