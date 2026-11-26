package com.minutesock.template.domain

import kotlinx.coroutines.CoroutineScope

/** Engine-independent controller; app composition owns and cancels its scope. */
interface Controller {
    val controllerScope: CoroutineScope
}
