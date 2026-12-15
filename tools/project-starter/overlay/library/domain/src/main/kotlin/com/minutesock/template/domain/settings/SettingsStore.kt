package com.minutesock.template.domain.settings

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsState(
    val settings: AppSettings = AppSettings(),
    val ready: Boolean = false,
    val hasError: Boolean = false,
)

sealed interface SettingsChange {
    data class Language(val value: AppLanguage) : SettingsChange
    data class SfxVolume(val value: Int) : SettingsChange {
        init { require(value in 0..100) }
    }
    data object Retry : SettingsChange
}

/** Root-scoped serialized saves finish even after the settings screen exits. */
class SettingsStore(private val repository: SettingsRepository) {
    private val mutableState = MutableStateFlow(SettingsState())
    val state = mutableState.asStateFlow()
    private val changes = Channel<SettingsChange>(Channel.UNLIMITED)
    private var started = false

    fun start(scope: CoroutineScope) {
        check(!started) { "Start settings once per composition" }
        started = true
        scope.launch {
            refresh()
            for (change in changes) {
                if (!state.value.ready && change != SettingsChange.Retry) continue
                try {
                    when (change) {
                        is SettingsChange.Language -> repository.setLanguage(change.value)
                        is SettingsChange.SfxVolume -> repository.setSfxVolume(change.value)
                        SettingsChange.Retry -> Unit
                    }
                    refresh()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    mutableState.value = state.value.copy(hasError = true)
                }
            }
        }.invokeOnCompletion { changes.close() }
    }

    fun submit(change: SettingsChange) {
        check(started) { "Start settings before handling input" }
        changes.trySend(change)
    }

    private suspend fun refresh() {
        try {
            mutableState.value = SettingsState(repository.initialize(), ready = true)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            mutableState.value = state.value.copy(hasError = true)
        }
    }
}
