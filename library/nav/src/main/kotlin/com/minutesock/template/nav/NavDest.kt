package com.minutesock.template.nav

import com.minutesock.navkt.EmptyNavArg
import com.minutesock.navkt.NavArg
import com.minutesock.navkt.NavigationDestination

/** All-null means persisted data; a complete payload means temporary state. */
class CounterArgs(
    val initialCount: Int? = null,
    initialItemIds: List<Int>? = null,
    val initialExperience: Int? = null,
) : NavArg {
    val initialItemIds: List<Int>? = initialItemIds?.let { java.util.Collections.unmodifiableList(ArrayList(it)) }
    val isPersisted: Boolean get() = initialCount == null

    override fun equals(other: Any?): Boolean = other is CounterArgs &&
        initialCount == other.initialCount && initialItemIds == other.initialItemIds && initialExperience == other.initialExperience

    override fun hashCode(): Int = java.util.Objects.hash(initialCount, initialItemIds, initialExperience)
    override fun toString(): String = "CounterArgs(initialCount=$initialCount, initialItemIds=$initialItemIds, initialExperience=$initialExperience)"

    init {
        require(listOf(initialCount, initialItemIds, initialExperience).count { it == null } in listOf(0, 3)) {
            "Supply all counter arguments for temporary state, or none for persisted state"
        }
        require(initialCount == null || initialCount >= 0) { "Initial count cannot be negative" }
        require(initialExperience == null || initialExperience >= 0) { "Experience cannot be negative" }
        require(initialItemIds == null || (initialItemIds.size <= 3 && initialItemIds.all { it > 0 } && initialItemIds.distinct().size == initialItemIds.size)) {
            "Inventory must contain at most three unique positive item IDs"
        }
    }
}

/** App consumes these complete resource routes directly; arguments are immutable per-call values. */
enum class NavDest(
    override val route: String,
    override val defaultArgs: NavArg = EmptyNavArg,
) : NavigationDestination {
    Welcome("res://scene/scene_welcome.tscn"),
    Counter("res://scene/scene_counter.tscn", CounterArgs());
}
