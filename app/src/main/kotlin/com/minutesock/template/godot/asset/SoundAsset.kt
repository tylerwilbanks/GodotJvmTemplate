package com.minutesock.template.godot.asset

import godot.api.AudioStream
import godot.api.ResourceLoader

private fun soundPath(fileName: String): String = "res://assets/sound/$fileName"

sealed class SoundAsset(private val path: String) : Asset<AudioStream> {

    override fun load(): AudioStream = requireNotNull(ResourceLoader.load(path) as? AudioStream) {
        "Failed to load sound: $path"
    }

    data object ButtonPress : SoundAsset(soundPath("ui_button_click.wav"))
}
