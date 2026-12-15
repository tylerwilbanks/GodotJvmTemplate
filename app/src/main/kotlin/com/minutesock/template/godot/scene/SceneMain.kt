package com.minutesock.template.godot.scene

import com.minutesock.template.data.local.getGameDatabase
import com.minutesock.template.godot.AppComposition
import com.minutesock.template.godot.AppScreen
import com.minutesock.template.godot.audio.ButtonSounds
import com.minutesock.template.godot.nav.SceneNavigator
import com.minutesock.template.godot.nav.SceneTransitionRunner
import com.minutesock.template.godot.util.createScene
import godot.annotation.Script
import godot.api.AudioStreamPlayer
import godot.api.CanvasLayer
import godot.api.ColorRect
import godot.api.Engine
import godot.api.Node
import godot.api.OS
import godot.api.ProjectSettings
import godot.coroutines.GodotDispatchers
import godot.coroutines.nodeScope
import godot.extension.getNodeAs
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

@Script
class SceneMain : Node() {
    private var composition: AppComposition? = null
    private var currentScene: Node? = null
    private var buttonSounds: ButtonSounds? = null

    override fun _ready() {
        buttonSounds = ButtonSounds(
            requireNotNull(getTree()),
            requireNotNull(getNodeAs<AudioStreamPlayer>("button_sound")),
        )
        val nativeLibraryDirectory = if (OS.hasFeature("android")) {
            check(Engine.hasSingleton("RoomSQLiteBridge")) { "Room SQLite Android plugin is unavailable" }
            requireNotNull(Engine.getSingleton("RoomSQLiteBridge")?.call("getNativeLibraryDirectory") as? String)
        } else null
        val activeComposition = AppComposition(
            getGameDatabase(
                ProjectSettings.globalizePath("user://game.db"), nativeLibraryDirectory,
            )
        )
        composition = activeComposition
        val activeScope = nodeScope()
        val host = requireNotNull(getNodeAs<SceneNavigator>("/root/scene_navigator"))
        val navigator = activeComposition.navigator
        host.install { navigator }
        activeComposition.textBindings.start(activeScope)
        val transitions = SceneTransitionRunner(
            this,
            requireNotNull(getNodeAs<CanvasLayer>("transition_layer")),
            requireNotNull(getNodeAs<ColorRect>("transition_layer/surface")),
            activeComposition.transitions,
        )
        // Tree replacement must wait until the signal/callback requesting navigation returns.
        activeScope.launch(GodotDispatchers.MainThreadDeferred) {
            navigator.state.collectLatest { state ->
                transitions.play(state.transition, currentScene) {
                    currentScene?.let { removeChild(it); it.queueFree() }
                    createScene(sceneRegistry.resourceFor(state.destination)) { next ->
                        (next as AppScreen).apply {
                            composition = activeComposition
                            destination = state.destination
                            navArgs = state.args
                        }
                    }.also { currentScene = it }
                }
            }
        }
    }

    override fun _exitTree() {
        buttonSounds?.close()
        buttonSounds = null
        composition?.close()
        composition = null
    }
}
