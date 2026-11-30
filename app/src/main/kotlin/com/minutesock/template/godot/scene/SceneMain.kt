package com.minutesock.template.godot.scene

import com.minutesock.template.godot.AppComposition
import com.minutesock.template.godot.AppScreen
import com.minutesock.template.godot.nav.SceneNavigator
import com.minutesock.template.godot.util.createScene
import godot.annotation.Script
import godot.coroutines.nodeScope
import godot.api.Node
import godot.coroutines.GodotDispatchers
import godot.extension.getNodeAs
import kotlinx.coroutines.launch

@Script
class SceneMain : Node() {
    private val composition = AppComposition()
    private var currentScene: Node? = null

    override fun _ready() {
        val activeScope = nodeScope()
        val host = requireNotNull(getNodeAs<SceneNavigator>("/root/scene_navigator"))
        val navigator = composition.navigator
        host.install { navigator }
        composition.textBindings.start(activeScope)
        // Tree replacement must wait until the signal/callback requesting navigation returns.
        activeScope.launch(GodotDispatchers.MainThreadDeferred) {
            navigator.state.collect { state ->
                currentScene?.let { removeChild(it); it.queueFree() }
                currentScene = createScene(sceneRegistry.resourceFor(state.destination)) { next ->
                    (next as AppScreen).apply {
                        composition = this@SceneMain.composition
                        destination = state.destination
                        navArgs = state.args
                    }
                }
            }
        }
    }
}
