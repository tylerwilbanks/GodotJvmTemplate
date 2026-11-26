package com.minutesock.template.godot.scene

import com.minutesock.template.godot.scene.component.SceneComponentCounterPanel
import com.minutesock.template.nav.SceneResourcePath
import com.minutesock.template.nav.sceneComponentRoute
import godot.api.Node
import kotlin.reflect.KClass

/** Components are reusable scene resources, not navigation destinations. */
enum class SceneComponentPath(
    override val path: String,
    override val sceneType: KClass<out Node>,
) : SceneResourcePath<Node> {
    CounterPanel(sceneComponentRoute("counter_panel"), SceneComponentCounterPanel::class);
}
