package com.minutesock.template.godot.android

import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.UsedByGodot

/** Exposes one Android Context value through Godot's supported plugin interface. */
class RoomSQLiteBridge(godot: Godot) : GodotPlugin(godot) {
    override fun getPluginName(): String = PLUGIN_NAME

    @UsedByGodot
    fun getNativeLibraryDirectory(): String = context.applicationInfo.nativeLibraryDir

    companion object {
        const val PLUGIN_NAME = "RoomSQLiteBridge"
    }
}
