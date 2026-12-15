package com.minutesock.template.godot.asset

import godot.api.ResourceLoader

private fun shaderPath(fileName: String): String = "res://assets/shader/$fileName.gdshader"

sealed class ShaderAsset(private val path: String) {

    fun load(): godot.api.Shader = requireNotNull(ResourceLoader.load(path) as? godot.api.Shader) { "Failed to load shader: $path" }

    data object SceneTransitionSwipe : ShaderAsset(shaderPath("scene_transition_swipe"))
}