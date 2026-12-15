package com.minutesock.template.godot.nav

import godot.api.CanvasLayer
import godot.api.ColorRect
import godot.api.Node
import godot.api.Object
import godot.api.Tween
import godot.coroutines.await

/** A fresh player is created for each request. Playback chooses its own visuals and swap timing. */
interface SceneTransitionPlayer {
    suspend fun play(context: SceneTransitionContext)

    /** Release custom nodes/resources on completion, failure, or cancellation; must not suspend. */
    fun cleanup() = Unit
}

class SceneTransitionContext internal constructor(
    val host: Node,
    val layer: CanvasLayer,
    val surface: ColorRect,
    /** Valid until replaceScene(); capture a texture first if an effect needs the old image later. */
    val outgoingScene: Node?,
    private val replacement: SceneReplacement<Node>,
) {
    /** Call exactly once on successful playback. Returns the already configured, attached new scene. */
    fun replaceScene(): Node = replacement.replace()
}

/** Separates swap validation from the engine so custom-player contract violations can be tested. */
internal class SceneReplacement<T>(private val replaceScene: () -> T) {
    private var attempted = false
    private var replaced = false

    fun replace(): T {
        check(!attempted) { "A scene transition may replace the scene only once" }
        attempted = true
        return replaceScene().also { replaced = true }
    }

    fun requireReplaced() {
        check(replaced) { "A completed scene transition must replace the scene" }
    }
}

/** Await the engine animation itself; cancellation kills it before the next player starts. */
internal suspend fun Node.tweenTransitionProperty(
    target: Object,
    property: String,
    value: Double,
    seconds: Double,
) {
    val tween = createTween().setPauseMode(Tween.TweenPauseMode.PROCESS).setIgnoreTimeScale()
    try {
        tween.tweenProperty(target, property, value, seconds)
        tween.finished.await()
    } finally {
        tween.kill()
    }
}
