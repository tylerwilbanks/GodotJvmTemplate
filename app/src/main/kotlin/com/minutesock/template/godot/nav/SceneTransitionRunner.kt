package com.minutesock.template.godot.nav

import com.minutesock.navkt.NavigationTransition
import godot.api.CanvasLayer
import godot.api.ColorRect
import godot.api.Node
import godot.core.Color
import godot.global.GD

/** Root owns orchestration and input; players own animation, resources, and replacement timing. */
class SceneTransitionRunner(
    private val host: Node,
    private val layer: CanvasLayer,
    private val surface: ColorRect,
    private val registry: SceneTransitionRegistry,
) {
    suspend fun play(hint: NavigationTransition?, outgoingScene: Node?, replaceScene: () -> Node) {
        if (hint == null) {
            replaceScene()
            return
        }
        val player = registry.create(hint)
        var sceneToResume = outgoingScene
        var previousProcessMode = outgoingScene?.processMode
        val replacement = SceneReplacement {
            // The outgoing node is about to be removed. Never restore processing on a freed node.
            sceneToResume = null
            replaceScene().also { incoming ->
                sceneToResume = incoming
                previousProcessMode = incoming.processMode
                incoming.processMode = Node.ProcessMode.DISABLED
            }
        }
        try {
            outgoingScene?.processMode = Node.ProcessMode.DISABLED
            player.play(SceneTransitionContext(host, layer, surface, outgoingScene, replacement))
            replacement.requireReplaced()
        } finally {
            try {
                player.cleanup()
            } finally {
                // Deferred scope cancellation can resume after the root's children have been freed.
                if (GD.isInstanceValid(surface)) {
                    surface.hide()
                    surface.material = null
                    surface.color = Color(0.0, 0.0, 0.0, 0.0)
                }
                sceneToResume?.takeIf { GD.isInstanceValid(it) }?.let { scene ->
                    previousProcessMode?.let { scene.processMode = it }
                }
            }
        }
    }
}
