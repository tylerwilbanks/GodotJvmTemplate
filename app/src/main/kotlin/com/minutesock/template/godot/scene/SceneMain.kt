package com.minutesock.template.godot.scene

import com.minutesock.template.godot.*
import godot.annotation.Script
import godot.api.Node
import godot.api.PackedScene
import godot.api.ResourceLoader
import godot.coroutines.GodotDispatchers
import kotlinx.coroutines.*

@Script
class SceneMain : Node() {
    private val composition = AppComposition()
    private var currentScene: Node? = null
    private var scope: CoroutineScope? = null

    override fun _ready() {
        val activeScope = CoroutineScope(SupervisorJob() + GodotDispatchers.MainThreadDeferred)
        scope = activeScope
        activeScope.launch {
            composition.navigator.state.collect { state ->
                val path = when (state.destination) {
                    Destination.Welcome -> "res://scene/scene_welcome.tscn"
                    Destination.Counter -> "res://scene/scene_counter.tscn"
                }
                val packed = requireNotNull(ResourceLoader.load(path) as? PackedScene)
                val next = requireNotNull(packed.instantiate())
                (next as AppScreen).composition = composition
                currentScene?.let { removeChild(it); it.queueFree() }
                currentScene = next
                addChild(next)
            }
        }
    }

    override fun _exitTree() {
        scope?.cancel()
        scope = null
    }
}
