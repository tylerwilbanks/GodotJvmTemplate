package com.minutesock.template.godot.util

import com.minutesock.template.godot.nav.SceneNavigator
import com.minutesock.template.godot.scene.sceneRegistry
import com.minutesock.template.nav.SceneResourcePath
import godot.api.Node
import godot.api.PackedScene
import godot.api.ResourceLoader
import godot.extension.getNodeAs

val Node.navigator
    get() = requireNotNull(getNodeAs<SceneNavigator>("/root/scene_navigator")).navigator

/** Configure dependencies before addChild triggers the scene's _ready callback. */
fun Node.createScene(path: SceneResourcePath<Node>, configure: (Node) -> Unit = {}): Node {
    val packed = requireNotNull(ResourceLoader.load(path.path) as? PackedScene) {
        "Cannot load scene: ${path.path}"
    }
    val instance = requireNotNull(packed.instantiate()) { "Cannot instantiate scene: ${path.path}" }
    try {
        require(instance::class == path.sceneType) {
            "${path.path} instantiated ${instance::class.simpleName}, expected ${path.sceneType.simpleName}"
        }
        configure(instance)
        addChild(instance)
        return instance
    } catch (failure: Throwable) {
        instance.queueFree()
        throw failure
    }
}

inline fun <reified T : Node> Node.createScene(noinline configure: T.() -> Unit = {}): T =
    createScene(sceneRegistry.pathFor(T::class)) { configure(it as T) } as T
