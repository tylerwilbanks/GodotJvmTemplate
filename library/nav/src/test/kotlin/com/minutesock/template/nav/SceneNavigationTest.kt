package com.minutesock.template.nav

import kotlin.reflect.KClass
import kotlin.test.*

class SceneNavigationTest {
    private enum class Paths(override val path: String, override val sceneType: KClass<out Any>) : SceneResourcePath<Any> {
        Menu(sceneRoute("main_menu"), String::class),
        Detail(sceneRoute("detail"), Int::class),
    }

    private sealed class Dest(override val scenePath: Paths) : SceneDestination {
        data object Menu : Dest(Paths.Menu)
        data class Detail(val id: Int) : Dest(Paths.Detail)
    }

    private class AppNavigator(start: Dest) : Navigator<Dest>(Paths.entries, start, Dest.Menu) {
        fun toDetail(id: Int) { navigateTo(Dest.Detail(id)) }
    }

    @Test
    fun consumerDefinesPathsAndArgumentsWhileLibraryOwnsStackAndFallback() {
        val navigator = AppNavigator(Dest.Detail(42))
        assertEquals(Paths.Detail.path, navigator.currentDestination().route)
        assertTrue(navigator.navBack())
        assertEquals(Dest.Menu, navigator.currentDestination())
        assertFalse(navigator.navBack())
        navigator.toDetail(1)
        navigator.toDetail(2)
        assertEquals(listOf(Dest.Menu, Dest.Detail(1), Dest.Detail(2)), navigator.state.value.backStack)
        assertTrue(navigator.navBack())
        assertEquals(Dest.Detail(1), navigator.currentDestination())
    }

    @Test
    fun navigatorRetainsTransitionConfigurationAndOptionalRootBehavior() {
        val fade = NavigationTransition("fade")
        val navigator = Navigator<Dest>(Paths.entries, Dest.Menu) {
            transition(Paths.Menu.path, Paths.Detail.path, fade)
        }
        assertFalse(navigator.navBack())
        navigator.navigateTo(Dest.Detail(7))
        assertEquals(fade, navigator.state.value.transition)
        navigator.replaceWith(Dest.Detail(8))
        assertEquals(listOf(Dest.Menu, Dest.Detail(8)), navigator.state.value.backStack)
        navigator.resetTo(Dest.Menu)
        assertEquals(listOf(Dest.Menu), navigator.state.value.backStack)
        assertFailsWith<IllegalArgumentException> {
            Navigator(listOf(Paths.Menu), Dest.Menu, Dest.Detail(1))
        }
    }

    @Test
    fun registryFindsConsumerSceneAndComponentTypesAndRejectsAmbiguity() {
        val component = object : SceneResourcePath<Any> {
            override val path = sceneComponentRoute("entry")
            override val sceneType = Boolean::class
        }
        val registry = SceneRegistry<Any>(Paths.entries + component)
        assertSame(Paths.Menu, registry.pathFor(String::class))
        assertSame(component, registry.pathFor(Boolean::class))
        assertEquals("res://scene/scene_main_menu.tscn", Paths.Menu.path)
        assertEquals("res://scene/component/scene_component_entry.tscn", component.path)
        assertFailsWith<IllegalArgumentException> { registry.pathFor(Long::class) }
        assertFailsWith<IllegalArgumentException> { SceneRegistry(listOf(Paths.Menu, Paths.Menu)) }
        val duplicateType = object : SceneResourcePath<Any> {
            override val path = sceneRoute("another_menu")
            override val sceneType = String::class
        }
        assertFailsWith<IllegalArgumentException> { SceneRegistry(listOf(Paths.Menu, duplicateType)) }
    }

    @Test
    fun hostRequiresInstallationAndNeverRecreatesInstalledNavigator() {
        val provider: NavigatorProvider<AppNavigator> = NavigatorHost()
        assertFailsWith<IllegalStateException> { provider.navigator }
        var creations = 0
        val navigator = provider.install { creations++; AppNavigator(Dest.Menu) }
        assertSame(navigator, provider.navigator)
        assertFailsWith<IllegalStateException> {
            provider.install { creations++; AppNavigator(Dest.Menu) }
        }
        assertEquals(1, creations)
    }

    @Test
    fun failedFactoryLeavesHostAvailableForInstallation() {
        val provider = NavigatorHost<AppNavigator>()
        assertFailsWith<IllegalArgumentException> { provider.install { errorFactory() } }
        provider.install { AppNavigator(Dest.Menu) }
        assertEquals(Dest.Menu, provider.navigator.currentDestination())
    }

    private fun errorFactory(): AppNavigator = throw IllegalArgumentException("factory failure")
}
