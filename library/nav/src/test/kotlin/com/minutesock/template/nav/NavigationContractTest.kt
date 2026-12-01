package com.minutesock.template.nav

import com.minutesock.navkt.*
import kotlin.test.*

class NavigationContractTest {
    @Test
    fun argumentsSnapshotInventoryAndCannotBeMutatedThroughAListCast() {
        val original = mutableListOf(2)
        val args = CounterArgs(5, original, 10)
        original += 3
        assertEquals(listOf(2), args.initialItemIds)
        assertFailsWith<UnsupportedOperationException> { (args.initialItemIds as MutableList<Int>).add(4) }
        assertEquals(CounterArgs(5, listOf(2), 10), args)
        assertEquals(CounterArgs(5, listOf(2), 10).hashCode(), args.hashCode())
    }

    @Test
    fun enumDefinesCompleteRoutesAndTypedDefaults() {
        assertEquals("res://scene/scene_welcome.tscn", NavDest.Welcome.route)
        assertEquals("res://scene/scene_counter.tscn", NavDest.Counter.route)
        assertSame(EmptyNavArg, NavDest.Welcome.defaultArgs)
        assertEquals(CounterArgs(), NavDest.Counter.defaultArgs)
        assertTrue(CounterArgs().isPersisted)
        assertNull(CounterArgs().initialCount)
        assertNull(CounterArgs().initialItemIds)
        assertNull(CounterArgs().initialExperience)
        assertFalse(CounterArgs(5, listOf(2), 10).isPersisted)
        assertFailsWith<IllegalArgumentException> { CounterArgs(5) }
        assertFailsWith<IllegalArgumentException> { CounterArgs(initialExperience = 10) }
        assertFailsWith<IllegalArgumentException> { CounterArgs(-1, emptyList(), 0) }
        assertFailsWith<IllegalArgumentException> { CounterArgs(0, emptyList(), -1) }
        assertFailsWith<IllegalArgumentException> { CounterArgs(0, listOf(1, 1), 0) }
        assertFailsWith<IllegalArgumentException> { CounterArgs(0, listOf(0), 0) }
        assertFailsWith<IllegalArgumentException> { CounterArgs(0, listOf(1, 2, 3, 4), 0) }
        assertFailsWith<IllegalArgumentException> { NavigationEntry(NavDest.Welcome, CounterArgs(1, emptyList(), 0)) }
    }
}
