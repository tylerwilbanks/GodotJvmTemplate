package com.minutesock.template.nav

/** Delegate this interface from an app-owned engine node or another lifecycle adapter. */
interface NavigatorProvider<N : Any> {
    val navigator: N
    fun install(create: () -> N): N
}

/** Install once on the owning lifecycle thread, before scenes access the navigator. */
class NavigatorHost<N : Any> : NavigatorProvider<N> {
    private var active: N? = null
    override val navigator: N
        get() = checkNotNull(active) { "Navigation has not started" }

    override fun install(create: () -> N): N {
        check(active == null) { "Navigation has already started" }
        return create().also { active = it }
    }
}
