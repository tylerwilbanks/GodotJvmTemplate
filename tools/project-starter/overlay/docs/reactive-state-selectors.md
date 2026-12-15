# One immutable screen state, selective rendering

Expose one authoritative immutable StateFlow for a screen. Select immutable regions
when binding so equality suppresses unchanged rendering; do not split mutable source
flows just to avoid rerendering. Replace changed values with copies, never mutate
lists or objects retained by old snapshots.

SettingsController exposes SettingsStore's immutable SettingsState. SceneSettings
selects `settings.sfxVolumePercent` for the slider/volume label and `ready to hasError`
for status and control availability. Static captions use `textBindings.bind(scope)`.
All bindings use the same source; language refresh intentionally renders the latest
selected value even when equality would otherwise suppress it.

Initialize nodes before bindings because initial rendering can run inline. Obtain
`nodeScope()` inside `_ready()`; Godot cancels it on exit. Start LocalizedTextBindings
once in SceneMain. Keep scopes/rendering on MainThread and root scene replacement
explicitly on MainThreadDeferred. Scenes must not install language collectors.

Use `setValueNoSignal` when rendering slider state so updates do not submit saves
again. Keep timers, audio, navigation, and other one-time effects out of localized
render blocks. Root-owned serialized settings saves continue when the screen exits.
