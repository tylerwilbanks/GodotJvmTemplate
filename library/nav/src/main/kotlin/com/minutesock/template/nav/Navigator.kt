package com.minutesock.template.nav

/** Shared navigation mechanics; subclass in app for project-specific routes and policy. */
open class Navigator<D : NavigationDestination>(
    paths: Iterable<ResourcePath>,
    startDestination: D,
    private val backFallback: D? = null,
    configure: NavManagerBuilder<D>.() -> Unit = {},
) {
    private val navigation = navManager<D> {
        routes(paths.map { it.path })
        startAt(startDestination)
        configure()
    }

    init {
        require(backFallback == null || backFallback.route in paths.map { it.path }) {
            "Back fallback must be a registered destination"
        }
    }

    val state = navigation.state
    val changes = navigation.changes

    fun navigateTo(destination: D, transition: NavigationTransition? = null): Boolean =
        navigation.navigateTo(destination, transition)

    fun replaceWith(destination: D, transition: NavigationTransition? = null): Boolean =
        navigation.replaceWith(destination, transition)

    fun resetTo(destination: D, transition: NavigationTransition? = null): Boolean =
        navigation.resetTo(destination, transition)

    /** Pop when possible; at root reset to the consumer's optional fallback. */
    fun navBack(transition: NavigationTransition? = null): Boolean =
        navigation.goBack(transition) || (backFallback?.let { navigation.resetTo(it, transition) } ?: false)

    fun currentDestination(): D = state.value.destination
}
