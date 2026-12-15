package com.minutesock.template.godot.scene

import com.minutesock.template.nav.NavDest

val sceneRegistry = SceneRegistry(
    destinations = mapOf(
        NavDest.MainMenu to SceneMainMenu::class,
        NavDest.Game to SceneGame::class,
        NavDest.Settings to SceneSettings::class,
    ),
    components = SceneComponentPath.entries.map { it.resource },
)
