package com.minutesock.template.nav

import com.minutesock.navkt.EmptyNavArg
import com.minutesock.navkt.NavArg
import com.minutesock.navkt.NavigationDestination

enum class NavDest(override val route: String) : NavigationDestination {
    MainMenu("res://scene/scene_main_menu.tscn"),
    Game("res://scene/scene_game.tscn"),
    Settings("res://scene/scene_settings.tscn");

    override val defaultArgs: NavArg = EmptyNavArg
}
