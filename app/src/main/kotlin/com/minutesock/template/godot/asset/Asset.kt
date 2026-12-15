package com.minutesock.template.godot.asset

import godot.api.Resource

interface Asset<out T : Resource> {
    fun load(): T
}
