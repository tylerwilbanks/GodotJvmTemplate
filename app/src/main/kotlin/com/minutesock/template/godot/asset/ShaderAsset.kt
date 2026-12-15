package com.minutesock.template.godot.asset

import godot.api.ResourceLoader
import godot.api.Shader

private fun shaderPath(fileName: String): String = "res://assets/shader/$fileName.gdshader"

sealed class ShaderAsset(private val path: String) : Asset<Shader> {

    override fun load(): Shader = requireNotNull(ResourceLoader.load(path) as? Shader) { "Failed to load shader: $path" }

    data object SceneTransitionSwipe : ShaderAsset(shaderPath("scene_transition_swipe"))
}
