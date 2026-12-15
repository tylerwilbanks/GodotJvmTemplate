# Game architecture

## Boundaries

Only `:app` uses Godot, except `:android:room-bridge` may use the Android plugin API
solely to expose native SQLite's library directory. Features depend on libraries,
never other features. Libraries depend only on libraries. `verifyArchitecture`
checks these rules and runs in CI.

App owns dependency composition, Godot script registration, resource lookup,
scene bindings, transitions, database path/lifetime, and platform effects such as
Quit. Feature controllers own screen events and business rules. Persistent node
layout belongs in scene files; Kotlin scenes forward events and render state.
App injects composition, destination, and arguments before the scene enters the tree.

## Navigation

`:library:nav` owns NavDest, immutable typed NavArg classes, SceneTransition, and
AppNavigator's named methods. MainMenu, Game, and Settings use EmptyNavArg. The
published `com.minutesock:navkt` artifact owns navigation mechanics; do not copy
its implementation or add a composite source build. App's SceneRegistry supplies
Godot classes and scenes; SceneNavigator adapts the host lifecycle.

Keep scene replacement explicitly on GodotDispatchers.MainThreadDeferred. Ordinary
rendering and UI scopes use MainThread and `nodeScope()` inside `_ready()`. Scene
exit cancels that scope; never reuse controllers with cancelled scopes. MainMenu
uses Reset by default, Game and Settings use Push, and Back restores the stack.
Transitions are per navigation request, with fresh player instances and cleanup.

## Assets

Every packaged asset kind has a sealed class in app's `godot.asset` package,
implementing `Asset<out T : Resource>` with `load(): T`. Named singleton entries
own private paths, loading, and resource-type validation. Consumers use entries:

```kotlin
val shader = ShaderAsset.SceneTransitionSwipe.load()
val click = SoundAsset.ButtonPress.load()
```

Keep ResourceLoader calls and path-specific validation in asset classes. Add assets
under `app/assets` and declare their entry. Scenes keep their existing registry;
do not duplicate scene resources in asset classes. SceneMain owns ButtonSounds,
which connects BaseButton.pressed for existing/new buttons, disconnects removals,
and disposes on root exit. Its player survives navigation and supports overlapping
clicks. Root settings application controls its volume, including zero for mute.

## Localization and state

`:library:localization` owns `@TextRes` templates, top-level `languageCatalog`
values with statically checkable coverage, supported languages, and fallback.
Use LocaleKt's generated TextKeyRes factories; never edit generated build sources.
Every catalog key must be translated or call useFallback(). Brand names use fallback.
Keep LocaleKt runtime and plugin versions aligned. NavKt and LocaleKt versions
are independent consecutive integers, with their pinned artifacts in the catalog.

SceneMain starts the published LocalizedTextBindings once. Initialize node references
before binding; bind static captions with `textBindings.bind(scope) { ... }` and
state-driven regions with immutable selectors. Language refreshes intentionally
rerender localized selections. Scenes never collect language themselves or copy
the coordinator. See [reactive selectors](reactive-state-selectors.md).

## Room persistence

`:library:data:local` owns GameDatabase, ModelSettings, SettingsDao, database
construction, and committed schema exports. Version 1 stores the singleton settings
row: language and SFX volume percent. New apps start with English and 25% volume.
App resolves `user://game.db`, constructs the database including the Android native
library directory, and closes it when the root exits. Never silently discard a save;
add migrations for every later schema version and commit exports.

The shared RoomSettingsRepository lives in domain because settings are used by
both app and the settings feature. It maps database models to immutable AppSettings,
uses withContext(ioDispatcher) for operations and flowOn(ioDispatcher) for database
flows. A repository used only by one feature belongs in that feature instead.

SettingsStore exposes one immutable SettingsState. Its root-scoped worker serializes
language/volume writes and refreshes from saved values, preserving unrelated fields.
Scene cancellation does not cancel saves. Errors preserve the last saved state and
show Retry; Retry reloads, and a failed edit can be submitted again. Startup can
render defaults while loading; Settings disables editing until initialization succeeds.
App alone applies settings to LocaleKt and Godot audio. SettingsController forwards
events without owning engine objects or the database lifetime.

## Extending the starter

Add feature modules under feature/<name>/logic and inject AppNavigator. Keep
arguments immutable and use EmptyNavArg for payload-free routes. Register reusable
scene components through SceneComponentPath and sceneRegistry as they are added.
Put companion objects at the bottom of classes. Fix initialization order rather
than guarding lateinit properties with isInitialized. Use the generated tests as
examples for feature behavior, real database reopen checks, and dispatcher ownership.
