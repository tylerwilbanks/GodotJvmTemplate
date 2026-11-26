package com.minutesock.template.godot.scene

import com.minutesock.template.nav.SceneRegistry
import com.minutesock.template.nav.SceneResourcePath
import com.minutesock.template.nav.sceneRoute
import godot.api.Node
import kotlin.reflect.KClass

/** Consumer-owned catalog: add screens here, never in the navigation library. */
enum class ScenePath(
    override val path: String,
    override val sceneType: KClass<out Node>,
) : SceneResourcePath<Node> {
    Welcome(sceneRoute("welcome"), SceneWelcome::class),
    Counter(sceneRoute("counter"), SceneCounter::class);
}

// Add SceneComponentPath.entries here when introducing reusable component scenes.
val sceneRegistry = SceneRegistry<Node>(ScenePath.entries)
