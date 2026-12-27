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

## Fleks ECS simulation

- Use Fleks ECS for gameplay simulations. The owning feature's logic module owns
  its world, components, systems, and simulation lifecycle. Its controller drives
  simulation through the feature API. Only that feature's API may depend on its
  logic module, using Gradle `implementation`. Keep simulation versions isolated
  in their respective logic modules.
- Put components in a `.component` package and systems in a `.system` package.
  Prefix class and file names with `Component` and `System`, respectively, such
  as `ComponentHealth.kt`, `ComponentDmgAugment.kt`, and `SystemDamage.kt`.
  Put each concrete charm system in its own file under `.system.charms`, with
  names such as `SystemCharmSledgeHammer.kt`.
- Components contain fixed-size data only. Allow scalar fields, enums, fixed-size
  value records, and Fleks type registration. Never store arrays of any size,
  lists, maps, sets, queues, variable-sized payloads, or references to other
  components in a component. Split unrelated state into separate components.
- Components contain no gameplay logic, including initialization behavior,
  validation, normalization, computed properties, or methods that change game
  state. Systems own that behavior. For example, converting Fear stacks to
  Terrify belongs in `SystemFear`.
- Use the flyweight pattern for variable-sized data. Store only an integer index
  in the component. The owning system keeps the collection per world and resolves
  that index. Allocate, release, and reset entries with entity and world lifetimes
  so removed entities cannot leak data or reuse stale entries across simulations.
- Systems and charm hooks operate on entities without depending on the simulation
  runtime, controller, or view. Inject an internal dispatch with a convenience
  method for appending events. The simulation owner wires dispatch to its event
  buffer and hands the drained events to the controller after an update completes.
  Keep queued presentation data immutable and clear the buffer when drained.
- One simulation update resolves one complete move execution, including multi-hit
  effects, charm hooks, and immediate reactions. Order systems explicitly and
  resolve these effects within the same world update. A move does not require
  repeated world updates to finish. Turn boundaries and first-team selection are
  separate from move execution.
- Headless simulations execute moves immediately. Interactive controllers wait
  for presentation or animation completion before requesting the next move.
  Presentation acknowledgments advance playback without rerunning simulation.
- Create charm logic instances only for equipped charms on active combatants.
  Track the owning entity, pass it to hooks such as pre-turn and post-turn, and
  release instances when their owner leaves active combat. Hooks may update the
  owner's components immediately during the current update. Never eagerly create
  instances for every charm definition in the game.
- App supplies complete battle setups, including rosters and equipped decks.
  Keep demo selections in app and independent headless and unit-test fixtures in
  their respective source sets. Domain owns models and content definitions.
- Test system ordering, one-update move completion, charm ownership and lifecycle,
  flyweight cleanup, and event draining when implementing simulation behavior.

## Kotlin formatting

- Expand nested expressions and multiline calls onto separate lines. When a
  call contains a multiline `when`, `if`, lambda, or nested call, put the nested
  expression on its own indented lines. Give each closing brace, bracket, and
  parenthesis its own line instead of stacking closing delimiters such as `})`
  or `))`. Ordinary single-line calls remain compact.
- Separate local helper declarations from the following execution statements
  with a blank line.

```kotlin
val result = BattleResult(
    when {
        ally -> BattleOutcome.Victory
        enemy -> BattleOutcome.Defeat
        else -> BattleOutcome.Draw
    }
)
```
