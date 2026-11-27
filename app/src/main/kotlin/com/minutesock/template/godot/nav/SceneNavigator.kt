package com.minutesock.template.godot.nav

import com.minutesock.nav.NavigatorHost
import com.minutesock.nav.NavigatorProvider
import com.minutesock.template.nav.AppNavigator
import godot.annotation.Script
import godot.api.Node

/** Godot adapter only; installation and access checks are delegated to the library. */
@Script
class SceneNavigator : Node(), NavigatorProvider<AppNavigator> by NavigatorHost<AppNavigator>()
