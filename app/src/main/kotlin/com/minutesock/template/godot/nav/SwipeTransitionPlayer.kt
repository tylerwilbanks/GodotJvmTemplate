package com.minutesock.template.godot.nav

import com.minutesock.template.godot.asset.ShaderAsset
import godot.api.Shader
import godot.api.ShaderMaterial
import godot.core.Color

/** Both halves move left to right; only a completely covered frame changes the scene. */
class SwipeTransitionPlayer : SceneTransitionPlayer {
    override suspend fun play(context: SceneTransitionContext) {
        val shader = ShaderAsset.SceneTransitionSwipe.load()
        val material = ShaderMaterial().apply {
            this.shader = shader
            setShaderParameter("progress", 0.0)
            setShaderParameter("revealing", false)
        }
        context.surface.material = material
        context.surface.color = Color(1.0, 1.0, 1.0, 1.0)
        context.surface.show()
        context.host.tweenTransitionProperty(material, "shader_parameter/progress", 1.0, 0.3)
        context.replaceScene()
        material.setShaderParameter("revealing", true)
        material.setShaderParameter("progress", 0.0)
        context.host.tweenTransitionProperty(material, "shader_parameter/progress", 1.0, 0.3)
    }
}
