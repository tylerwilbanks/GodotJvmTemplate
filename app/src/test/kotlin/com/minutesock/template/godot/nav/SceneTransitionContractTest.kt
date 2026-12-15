package com.minutesock.template.godot.nav

import com.minutesock.navkt.NavigationTransition
import com.minutesock.template.nav.SceneTransition
import kotlin.test.*

class SceneTransitionContractTest {
    @Test
    fun registrationRequiresEveryChoiceBeforePlayback() {
        assertFailsWith<IllegalArgumentException> {
            SceneTransitionRegistry(mapOf(SceneTransition.FadeBlack to { TestPlayer() }))
        }
    }

    @Test
    fun factoriesAreLazyCopiedAndCreateIndependentPlayersForEveryChoice() {
        var creations = 0
        val factories: MutableMap<SceneTransition, () -> SceneTransitionPlayer> = SceneTransition.entries.associateWith {
            { creations++; TestPlayer() }
        }.toMutableMap()
        val registry = SceneTransitionRegistry(factories)
        factories.clear()
        assertEquals(0, creations)
        for (choice in SceneTransition.entries) {
            assertNotSame(registry.create(choice.navigationTransition), registry.create(choice.navigationTransition))
        }
        assertEquals(SceneTransition.entries.size * 2, creations)
        assertFailsWith<IllegalArgumentException> { registry.create(NavigationTransition("unknown")) }
    }

    @Test
    fun replacementReturnsTheIncomingSceneAndRejectsDoubleSwap() {
        var replacements = 0
        val incoming = Any()
        val replacement = SceneReplacement { replacements++; incoming }
        assertFailsWith<IllegalStateException> { replacement.requireReplaced() }
        assertSame(incoming, replacement.replace())
        replacement.requireReplaced()
        assertFailsWith<IllegalStateException> { replacement.replace() }
        assertEquals(1, replacements)
    }

    @Test
    fun failingReplacementCannotBeRetriedByTheSamePlayer() {
        var attempts = 0
        val replacement = SceneReplacement<Unit> { attempts++; error("Scene failed to load") }
        assertFailsWith<IllegalStateException> { replacement.replace() }
        assertFailsWith<IllegalStateException> { replacement.replace() }
        assertFailsWith<IllegalStateException> { replacement.requireReplaced() }
        assertEquals(1, attempts)
    }

    private class TestPlayer : SceneTransitionPlayer {
        override suspend fun play(context: SceneTransitionContext) = Unit
    }
}
