package com.minutesock.template.godot.nav

import com.minutesock.template.godot.scene.ScenePath
import com.minutesock.template.nav.SceneDestination

/** Arguments belong in data-class destinations here; never pass services or controllers. */
sealed class NavDest(override val scenePath: ScenePath) : SceneDestination {
    data object Welcome : NavDest(ScenePath.Welcome)
    data object Counter : NavDest(ScenePath.Counter)
}
