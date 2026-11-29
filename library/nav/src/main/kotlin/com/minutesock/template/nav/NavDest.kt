package com.minutesock.template.nav

import com.minutesock.navkt.EmptyNavArg
import com.minutesock.navkt.NavArg
import com.minutesock.navkt.NavigationDestination

data class CounterArgs(val initialCount: Int = 0) : NavArg {
    init { require(initialCount >= 0) { "Initial count cannot be negative" } }
}

/** App consumes these complete resource routes directly; arguments are immutable per-call values. */
enum class NavDest(
    override val route: String,
    override val defaultArgs: NavArg = EmptyNavArg,
) : NavigationDestination {
    Welcome("res://scene/scene_welcome.tscn"),
    Counter("res://scene/scene_counter.tscn", CounterArgs());
}
