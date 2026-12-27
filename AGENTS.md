# Project rules

Follow [the architecture](docs/game-architecture.md).

- Only `:app` may depend on Godot or import its APIs, except
  `:android:room-bridge`, which may use Godot's Android plugin API solely to
  expose the native SQLite library directory for packaging.
- Keep Room entities, DAOs, database construction, and schemas in `:library:data:local`.
  Repositories used by one feature belong in that feature; shared repositories
  belong in `:library:domain`. Repositories map database models to immutable domain
  values and switch database work with `withContext(ioDispatcher)` (default
  `Dispatchers.IO`); database flows use `flowOn(ioDispatcher)`. App owns the
  `user://game.db` path, database lifetime, and dependency composition.
- Commit Room schema exports. Add migrations for later schema versions; never
  silently discard a user's save with destructive migration fallback.
- Features never depend on another feature. Inject the project-defined
  `AppNavigator` from `:library:nav`; features never instantiate scenes.
- Libraries never depend on app or features.
- `:library:nav` owns the project's `NavDest` enum, typed argument classes,
  and named navigator facade. Reusable mechanics come from the published
  `com.minutesock:navkt` dependency, not copied sources or a composite build.
- Arguments implement `NavArg` and stay immutable; use `EmptyNavArg` when no
  payload is needed. App injects each entry's arguments before the scene enters the tree.
- App owns component paths, frontend resource lookup, Godot class bindings,
  the `SceneNavigator` lifecycle adapter, dependency composition, and transitions.
- Define a sealed asset class per packaged asset kind in app's `godot.asset`
  package (for example, `ShaderAsset`, `TextureAsset`, or `AudioAsset`). Declare
  individual assets as named singleton entries. These classes own resource paths,
  loading, and resource-type validation; other app code loads assets through the
  entries instead of using raw paths or `ResourceLoader` directly. See the
  architecture's asset-loading convention; scenes retain their scene registry.
  Asset classes implement the shared `Asset<T>` interface with typed `load(): T`.
- Keep string catalogs and localization in `:library:localization`.
  Reusable localization mechanics come from `com.minutesock:localekt`; keep
  project templates, catalog languages/rules, fallback, and catalogs in this module.
  Use LocaleKt's `@TextRes` and generated factories for text resources;
  never edit generated Kotlin sources under build directories.
- Keep persistent node layout in app scene files and business rules in controllers
  and domain operations.
- Put companion objects at the bottom of classes. Do not guard lateinit properties
  with `::property.isInitialized`; fix initialization order.

- LocaleKt and NavKt releases use consecutive integer strings (`1`, `2`, `3`, ...).
  Increment each library independently by exactly one for its next published
  release; do not use semantic versions or suffixes. Update the matching version
  catalog entry here. Keep LocaleKt's runtime and Gradle plugin versions aligned.

- Localization catalogs are top-level `languageCatalog` values declaring their enum
  template sets. Translate every key or call `useFallback()`; keep catalog bodies
  statically checkable. StringResources infers languages and registry from catalogs.

- Start LocaleKt's LocalizedTextBindings once in SceneMain. Scenes bind their current
  StateFlow to render blocks and cancel their scope on exit; do not add scene-level
  language collectors. Keep UI scopes on MainThread and defer root scene replacement
  explicitly with MainThreadDeferred. Initialize render dependencies before binding.

- Import LocalizedTextBindings from com.minutesock.localekt; do not copy its generic
  coordinator into app. App owns node mappings, Godot dispatchers, and cancellation.

- Prefer one immutable screen StateFlow with selector bindings for independently
  rendered regions. Read docs/reactive-state-selectors.md before adding stateful UI.
  Keep selected values immutable; do not split mutable source flows solely to avoid
  rendering unchanged regions. Language refreshes intentionally rerender localized selections.

- Use textBindings.bind(activeScope) { ... } for static localized captions that
  need no controller state; use state/selector overloads only for state-driven UI.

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
