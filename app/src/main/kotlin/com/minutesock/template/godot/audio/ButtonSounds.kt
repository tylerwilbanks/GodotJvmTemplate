package com.minutesock.template.godot.audio

import com.minutesock.template.godot.asset.SoundAsset
import godot.api.AudioStreamPlayer
import godot.api.BaseButton
import godot.api.Node
import godot.api.SceneTree
import godot.extension.SignalConnector
import godot.extension.connectLambda

/** Root-owned playback survives navigation and covers dynamically added buttons. */
class ButtonSounds(tree: SceneTree, private val player: AudioStreamPlayer) : AutoCloseable {
    private val buttons = mutableMapOf<BaseButton, SignalConnector>()
    private val nodeAdded: SignalConnector
    private val nodeRemoved: SignalConnector

    init {
        player.stream = SoundAsset.ButtonPress.load()
        nodeAdded = tree.nodeAdded.connectLambda { node -> connectButton(node) }
        nodeRemoved = tree.nodeRemoved.connectLambda { node ->
            if (node is BaseButton) buttons.remove(node)?.disconnect()
        }
        connectSubtree(requireNotNull(tree.root))
    }

    private fun connectSubtree(node: Node) {
        connectButton(node)
        node.getChildren().forEach { connectSubtree(it) }
    }

    private fun connectButton(node: Node) {
        if (node is BaseButton && node !in buttons) {
            buttons[node] = node.pressed.connectLambda { player.play() }
        }
    }

    override fun close() {
        nodeAdded.disconnect()
        nodeRemoved.disconnect()
        buttons.values.forEach { it.disconnect() }
        buttons.clear()
    }
}
