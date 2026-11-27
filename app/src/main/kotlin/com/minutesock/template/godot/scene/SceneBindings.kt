package com.minutesock.template.godot.scene

import com.minutesock.template.nav.NavDest

/** Routes come from NavDest; app supplies only their Godot classes. */
val sceneRegistry = SceneRegistry(
    destinations = mapOf(
        NavDest.Welcome to SceneWelcome::class,
        NavDest.Counter to SceneCounter::class,
    ),
    components = SceneComponentPath.entries.map { it.resource },
)
