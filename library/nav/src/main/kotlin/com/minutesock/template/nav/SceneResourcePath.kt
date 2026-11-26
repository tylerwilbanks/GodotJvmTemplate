package com.minutesock.template.nav

import kotlin.reflect.KClass

/** Resource identifiers are data. Only the consumer knows the engine or project scenes. */
interface ResourcePath {
    val path: String
}

interface SceneResourcePath<out T : Any> : ResourcePath {
    val sceneType: KClass<out T>
}

interface SceneDestination : NavigationDestination {
    val scenePath: ResourcePath
    override val route: String get() = scenePath.path
}

fun sceneRoute(name: String): String = "res://scene/scene_$name.tscn"
fun sceneComponentRoute(name: String): String = "res://scene/component/scene_component_$name.tscn"

/** App supplies its scene and component enums; lookup and uniqueness checks are reusable. */
class SceneRegistry<T : Any>(paths: Iterable<SceneResourcePath<T>>) {
    private val byType: Map<KClass<out T>, SceneResourcePath<T>>

    init {
        val entries = paths.toList()
        require(entries.all { it.path.isNotBlank() }) { "Scene paths cannot be blank" }
        require(entries.map { it.path }.distinct().size == entries.size) { "Scene paths must be unique" }
        require(entries.map { it.sceneType }.distinct().size == entries.size) { "Scene types must be unique" }
        byType = entries.associateBy { it.sceneType }
    }

    fun pathFor(sceneType: KClass<out T>): SceneResourcePath<T> =
        requireNotNull(byType[sceneType]) { "No scene path registered for ${sceneType.simpleName}" }
}
