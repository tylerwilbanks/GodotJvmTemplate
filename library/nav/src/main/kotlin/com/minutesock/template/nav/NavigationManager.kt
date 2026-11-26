package com.minutesock.template.nav

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlin.time.Duration

/** A hint for the UI. The navigation library does not play or wait for an animation. */
data class NavigationTransition(val name: String, val duration: Duration? = null) {
    init {
        require(name.isNotBlank()) { "A transition needs a name" }
        require(duration == null || duration >= Duration.ZERO) { "A transition duration cannot be negative" }
    }
}

enum class NavigationAction { Start, Push, Pop, Replace, Reset }

data class NavigationState<D : NavigationDestination>(
    val backStack: List<D>,
    val action: NavigationAction,
    val transition: NavigationTransition?,
) {
    init {
        require(backStack.isNotEmpty()) { "The back stack cannot be empty" }
    }

    val destination: D get() = backStack.last()
    val canGoBack: Boolean get() = backStack.size > 1
}

/** Owns navigation state after its routes and start destination have been configured. */
class NavigationManager<D : NavigationDestination> internal constructor(
    private val destinations: Set<String>,
    private val transitions: Map<Pair<String, String>, NavigationTransition>,
    startDestination: D,
) {
    private val mutableState = MutableStateFlow(
        NavigationState(listOf(startDestination), NavigationAction.Start, null),
    )
    val state: StateFlow<NavigationState<D>> = mutableState.asStateFlow()
    /** Navigation after startup. The initial destination is already present in [state]. */
    val changes: Flow<NavigationState<D>> = state.filter { it.action != NavigationAction.Start }

    /** Add a destination to the back stack. Returns false if it is already current. */
    fun navigateTo(destination: D, transition: NavigationTransition? = null): Boolean = change(
        destination = destination,
        action = NavigationAction.Push,
        transition = transition,
    ) { it + destination }

    /** Replace the current destination while retaining earlier back stack entries. */
    fun replaceWith(destination: D, transition: NavigationTransition? = null): Boolean = change(
        destination = destination,
        action = NavigationAction.Replace,
        transition = transition,
    ) { it.dropLast(1) + destination }

    /** Make a destination the only back stack entry. */
    fun resetTo(destination: D, transition: NavigationTransition? = null): Boolean = change(
        destination = destination,
        action = NavigationAction.Reset,
        transition = transition,
    ) { listOf(destination) }

    /** Return false at the root destination. */
    fun goBack(transition: NavigationTransition? = null): Boolean {
        var changed = false
        mutableState.update { value ->
            val current = value
            if (!current.canGoBack) {
                changed = false
                current
            } else {
                changed = true
                val destination = current.backStack[current.backStack.lastIndex - 1]
                NavigationState(
                    backStack = current.backStack.dropLast(1),
                    action = NavigationAction.Pop,
                    transition = transition ?: transitions[current.destination.route to destination.route],
                )
            }
        }
        return changed
    }

    private fun change(
        destination: D,
        action: NavigationAction,
        transition: NavigationTransition?,
        stack: (List<D>) -> List<D>,
    ): Boolean {
        requireDestinationRegistered(destination)
        var changed = false
        mutableState.update { value ->
            val current = value
            if (current.destination == destination &&
                (action != NavigationAction.Reset || current.backStack.size == 1)
            ) {
                changed = false
                current
            } else {
                changed = true
                NavigationState(
                    backStack = stack(current.backStack),
                    action = action,
                    transition = transition ?: transitions[current.destination.route to destination.route],
                )
            }
        }
        return changed
    }

    private fun requireDestinationRegistered(destination: D) {
        require(destination.route in destinations) { "Destination is not registered: ${destination.route}" }
    }
}
