package com.minutesock.template.godot.scene

import com.minutesock.template.nav.NavDest
import godot.api.Node
import kotlin.reflect.KClass

/** Resource loading metadata belongs to this Godot frontend, not KotlinNav. */
data class SceneResource(val path: String, val sceneType: KClass<out Node>)

class SceneRegistry(
    private val destinations: Map<NavDest, KClass<out Node>>,
    components: Iterable<SceneResource>,
) {
    private val byType: Map<KClass<out Node>, SceneResource>

    init {
        require(destinations.keys == NavDest.entries.toSet()) { "Every navigation route needs a frontend binding" }
        val resources = destinations.map { (destination, type) -> SceneResource(destination.route, type) } + components
        require(resources.all { it.path.isNotBlank() }) { "Resource paths cannot be blank" }
        require(resources.map { it.path }.distinct().size == resources.size) { "Resource paths must be unique" }
        require(resources.map { it.sceneType }.distinct().size == resources.size) { "Resource types must be unique" }
        byType = resources.associateBy { it.sceneType }
    }

    fun resourceFor(destination: NavDest): SceneResource = SceneResource(destination.route, destinations.getValue(destination))
    fun resourceFor(type: KClass<out Node>): SceneResource =
        requireNotNull(byType[type]) { "No frontend resource registered for ${type.simpleName}" }
}
