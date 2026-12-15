package com.minutesock.template.godot.nav

import godot.core.Color

class FadeTransitionPlayer(private val color: Color) : SceneTransitionPlayer {
    override suspend fun play(context: SceneTransitionContext) {
        context.surface.color = Color(color.r, color.g, color.b, 0.0)
        context.surface.show()
        context.host.tweenTransitionProperty(context.surface, "color:a", 1.0, 0.2)
        context.replaceScene()
        context.host.tweenTransitionProperty(context.surface, "color:a", 0.0, 0.2)
    }
}
