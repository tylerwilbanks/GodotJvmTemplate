package com.minutesock.template.godot.nav

import com.minutesock.navkt.NavigationTransition
import com.minutesock.template.nav.SceneTransition

/** Composition supplies factories; the runner never branches on an individual effect. */
class SceneTransitionRegistry(factories: Map<SceneTransition, () -> SceneTransitionPlayer>) {
    private val factories = factories.toMap()

    init {
        require(this.factories.keys == SceneTransition.entries.toSet()) {
            "Register a player factory for every SceneTransition"
        }
    }

    fun create(hint: NavigationTransition): SceneTransitionPlayer {
        val transition = requireNotNull(SceneTransition.entries.singleOrNull { it.navigationTransition == hint }) {
            "Unknown scene transition: $hint"
        }
        return factories.getValue(transition)()
    }
}
