package com.minutesock.template.nav

import com.minutesock.navkt.*
import kotlin.test.*

class NavigationContractTest {
    @Test
    fun enumDefinesCompleteRoutesAndTypedDefaults() {
        assertEquals("res://scene/scene_welcome.tscn", NavDest.Welcome.route)
        assertEquals("res://scene/scene_counter.tscn", NavDest.Counter.route)
        assertSame(EmptyNavArg, NavDest.Welcome.defaultArgs)
        assertEquals(CounterArgs(), NavDest.Counter.defaultArgs)
        assertFailsWith<IllegalArgumentException> { CounterArgs(-1) }
        assertFailsWith<IllegalArgumentException> { NavigationEntry(NavDest.Welcome, CounterArgs(1)) }
    }
}
