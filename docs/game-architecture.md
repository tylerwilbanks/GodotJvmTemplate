# Game Architecture

Based on the Godot JVM architecture in `SlyFisher2Client`, especially its
`AGENTS.md`, app composition, controllers, navigation, and localization modules.
Reusable navigation infrastructure is published separately as NavKt.
The local `library/nav` contains the project's navigation vocabulary and policy.
Features can navigate through an injected interface while Godot code and scene
class bindings remain in app.

## Module boundaries

- `:app` is the entry point, composition root, and only game module allowed to apply
  the Godot plugin, depend on Godot, or import Godot APIs. It owns scenes,
  rendering, input wiring, assets, engine adapters, and concrete transitions.
  The `:android:room-bridge` packaging module is the sole exception for Godot's
  Android plugin API; it exposes the native SQLite library directory only.
- `:library:data:local` owns Room entities, DAOs, database builders, and committed
  schemas. It has no Godot, domain, or feature dependencies. Repositories map
  database models into immutable domain values; a repository used only by one
  feature lives in that feature, while shared repositories live in `:library:domain`.
  Repository database operations use an injected IO dispatcher (default
  `Dispatchers.IO`), via `withContext` and `flowOn` for observations.
- `:feature:<name>:logic` contains engine-independent controllers, immutable
  state, input events, effects, optional ECS, and feature use cases. Controllers
  may request navigation through an injected `AppNavigator` from `:library:nav`. Add these
  modules as features are implemented. Features never depend on other features.
- `:library:domain` holds shared models, repository contracts, use cases, and
  controller contracts. Keep game rules independent of rendering and engines.
- `:library:nav` defines the project's `AppNavigator`, destinations, typed
  arguments, destination enum with complete resource routes, and small default facade. It exports the versioned
  NavKt Maven dependency, which owns reusable state/stack/registry/hosting code.
- `:library:localization` owns project text/plural enums, catalogs, supported languages,
  fallback, and plural selectors. It exports `com.minutesock:localekt`, which owns
  reusable resources, formatting, plural resolution, and language state. Neither has engine dependencies.
- Libraries may depend on other libraries when needed, but never on app or
  features. App depends on feature logic and libraries. Feature logic depends
  on libraries, including the local navigation facade. Keep
  dependencies acyclic.
- If generated `:shared:*` modules are introduced, treat them as read-only.
  Change their upstream source and regenerate; hand-authored contracts belong
  in libraries.

## Scenes and components

Godot scenes live under `app/scene`, named `scene_<snake_case>.tscn`, with
snake_case node names. Reusable components live in `app/scene/component` and use
`scene_component_<snake_case>.tscn`. Kotlin scene scripts belong in app and use
`Scene<PascalCase>` names. Assets live in `app/assets`.

Define persistent node hierarchies and layout in scene files. Instantiate scene
components in Kotlin only when their count changes at runtime. Keep dynamic
nodes keyed by stable domain IDs, reuse them across updates, and connect signals
once when creating them.

Scenes observe controller state, forward input through `onEvent`, render changed
properties, and execute one-time effects. They contain no game rules or direct
repository calls. Reusable scene components render state and emit input events;
they do not perform business operations.

App composition constructs repositories, use cases, and controllers. Scenes use
`val activeScope = nodeScope()` inside `_ready()`, importing `godot.coroutines.nodeScope`.
Godot JVM provides each node's shared scope and automatically cancels it on tree
exit. Pass that scope to controllers and collectors; scenes need no scope field or
cleanup override. Call `nodeScope()` only while inside the tree, never in property
initializers, and initialize render dependencies before registering bindings.
Background/resume preserves live scenes and controller state while the process
survives. Navigation creates new scene/controller pairs; do not detach and reattach
existing screens or reuse controllers whose scopes have been cancelled. Collect on
the Godot main thread before touching nodes. Keep entry work minimal and defer optional expensive UI until essential content is ready.
Fail fast on initialization order mistakes instead of guarding `lateinit` fields
with `::property.isInitialized`.

Prefer `GodotDispatchers.MainThread` for ordinary scene state collection and
rendering. Use deferred dispatch where callback ordering requires it. See
[Coroutine Dispatchers](coroutine-dispatchers.md) for timing, scope lifetime,
signal ordering, and the current starter scopes.

## Asset loading

Shader scripts and other packaged assets must have a sealed class for their asset
kind in app's `com.minutesock.template.godot.asset` package, implementing the shared
`Asset<T>` interface with a typed `load(): T`. Use `ShaderAsset : Asset<Shader>` for
shaders and `SoundAsset : Asset<AudioStream>` for sounds. Introduce equivalent
classes such as `TextureAsset`, `FontAsset`, or `MaterialAsset` when those kinds
are needed. Each individual asset
is a named singleton entry, normally a `data object`, within its sealed class.

The asset class owns its resource paths, path-building helpers, loading, and
resource-type validation. Keep paths private and expose a typed `load()` method
that fails with a useful path-specific error when the resource is missing or has
the wrong type. Other app code must reference the asset entry when loading it,
rather than repeating `res://assets/...` paths, calling `ResourceLoader` directly,
or casting loaded resources at the call site. For example:

```kotlin
val shader = ShaderAsset.SceneTransitionSwipe.load()
val material = ShaderMaterial().apply { this.shader = shader }
val buttonSound = SoundAsset.ButtonPress.load()
```

When adding an asset, add its file under `app/assets`, declare its entry in the
appropriate sealed class (creating that class if needed), and use the entry from
consumers. Godot resource types and these loaders stay in app; feature logic and
libraries never load frontend assets. Scene loading continues through the existing
`SceneRegistry`, `SceneComponentPath`, and `createScene` contracts, which already
centralize scene resources; do not duplicate their definitions in asset classes.

`SceneMain` owns the button sound player and `ButtonSounds` scene-tree bindings.
Every `BaseButton.pressed` activation plays `SoundAsset.ButtonPress`, including
keyboard/controller activation and buttons added after startup. Removed buttons
are disconnected, and root exit disposes the bindings. The player remains in the
main scene across navigation, with polyphony for overlapping clicks.

## Controllers and state

Controllers coordinate feature actions, state transitions, use cases, repositories,
and any ECS world lifecycle. Keep state, events, effects, and render intents
engine independent. Prefer one immutable screen state with nested immutable
sections, and select the value needed by each render region. Value equality filters
unchanged selections before touching nodes. Independently owned data/lifetimes may
still use separate source flows. Update affected UI properties without rebuilding
entire scenes on each emission. See [reactive state selectors](reactive-state-selectors.md)
for the inventory example, equality semantics, and the working counter demonstration.

Feature controllers receive `AppNavigator` by constructor injection and request
navigation with named methods. Other one-time UI effects can still use feature
outputs. App composition supplies the same navigator instance to controllers and
the Godot autoload. Only app observes navigation state to replace scenes.
Navigation arguments carry data only, never repositories, controllers, engine
objects, or service instances.

## Localization

Use `StringRes`, `TextKey`, and `StringArg` in presentation state instead of resolved
copy. Keep model-to-text mappings in a presentation library if one becomes useful;
do not add engine types to domain. Resolve resources through `StringResources`
in app. `SceneMain` starts one LocaleKt `LocalizedTextBindings` language collector before
creating screens. Each scene binds its state to a render block; state and language
changes rerun that block without a scene-owned language subscription.

`TextKey` implements LocaleKt's `TextTemplate`; each enum entry contains its English
default template. `PluralKey` implements `PluralTemplate` with default plural forms.
`TextKey` is annotated with `@TextRes`. LocaleKt's optional Gradle plugin
generates `TextKeyRes` factories in the same package before compilation. Scene code
resolves resources such as `composition.strings.resolve(TextKeyRes.welcome())`.
Placeholder templates generate required named parameters, with String and StringArg
overloads; factories return unresolved resources suitable for presentation state.
Generated files belong under the module's build directory and are not hand-edited.
Factory parameters come only from the default templates on the enum annotated with
`@TextRes`. Translation catalogs do not generate methods or add parameters. Keep
placeholder names identical in default and translated templates; their order may
differ. A catalog-only placeholder such as `{count}` does not add a factory argument
and fails during resolution if the argument is missing. Catalog coverage validation
does not currently validate placeholder-name matching.

For reactive UI rendering, register after initializing all node references:

```kotlin
composition.textBindings.bind(activeScope, controller.state) { state ->
    title.text = composition.strings.resolve(state.titleText)
    prefilled.text = composition.strings.resolve(state.prefilledCounterText)
}
```

Bindings render initially and on root language emissions using the current
`StateFlow.value`. Selector bindings (`select = { it.inventory }`, for example)
render on state emissions only when the selected value changes; whole-state
bindings observe the entire state. State-free captions use
`composition.textBindings.bind(activeScope) { ... }` and render initially and on
language changes without observing a state flow. Cancelling the scene scope unregisters the callback;
root cancellation disposes all bindings, including pending registrations. Start the
service once before binding and do not reuse it after disposal. Registration,
rendering, and cancellation use the UI thread, with `GodotDispatchers.MainThread`
scopes. Scene replacement remains explicitly deferred in the root navigation
collector. Components retain their plain string-based rendering API. The coordinator is imported from
`com.minutesock.localekt`; it has no Godot dependency. App supplies the owner and
binding scopes plus render callbacks. Consumers can subclass the open coordinator
through protected `renderState` and `onLanguageChanged` hooks while its lifecycle
operations stay final.

`WelcomeState.prefilledCount` is the source for both its derived
`prefilledCounterText` and the controller's `CounterArgs`. Derive the resource from
the count rather than storing a second independently copied value.

`spanishCatalog` is a top-level `languageCatalog(Language.Spanish, templates =
TextKey.entries, pluralTemplates = PluralKey.entries) { ... }` value. Its language,
resource sets, translations, explicit fallback entries, and plural rule stay together.
`createStringResources()` passes `catalogs = listOf(spanishCatalog)` and English as
fallback; supported languages and the resource registry are inferred. Every catalog
in one resolver declares matching template sets. Without a fallback catalog, enum
defaults provide fallback copy and the default plural rule.

Every key must be translated or marked `useFallback()`. The Gradle plugin validates
direct top-level catalog declarations against enum entries during the build; adding
a key fails until all affected catalogs account for it. Runtime checks also reject
missing coverage, unknown entries, duplicates, and translation/fallback conflicts.
Nested plural blocks require `other`. The default rule is One for 1 and Other for
all other counts; supply a catalog `pluralRule` for custom behavior. Fallback plural
resources use the rule of the language supplying their forms. The library has no
implicit English fallback. Custom language enums implement `LocaleLanguage`.

Keep project catalogs and rules in `:library:localization`. Use plural resources for
quantities instead of assembling English suffixes. Keep visible UI copy in
catalogs rather than Kotlin scene scripts or scene files. Literal string arguments
are for dynamic data such as player names, not translatable UI copy.

## Optional ECS

Use ECS only for features that benefit from simulation. Controllers own actions
such as spawning; systems process runtime data each tick/frame. Simple features
call use cases and repositories directly.

Components hold fixed-size, value-like data: primitives, enums, and small value
objects. Keep lambdas, dynamic collections, runtime behavior, and engine objects
outside components. Store stable IDs and resolve behavior in an external registry.
Systems emit typed render intents; app maps them to nodes, textures, and updates
only when render state changes. Do not construct injected systems outside their
world configuration scope.

For interactions, store a stable interaction ID and flags on the component.
Evaluate the target tile through a registry before enqueueing movement; a consumed
or blocked interaction stops movement. Emit effects for dialogs, loot, or scene
changes rather than storing behavior in components.

## Typical flows

1. An app scene forwards player input to a feature controller.
2. The controller updates state or the ECS world and calls domain operations.
3. Systems emit render intents where ECS is used; controllers emit state/effects.
4. App renders the affected nodes/components and handles navigation effects.

Use `<Feature>Controller`, `<Verb><Noun>UseCase`, and `<Behavior>System` names.
Place companion objects at the bottom of classes.

## Published navigation and consumer facade

NavKt is a standalone repository publishing `com.minutesock:navkt` to
Maven Local. It is a KMP library with JVM as its only initial target;
this Godot project remains JVM-only and consumes the JVM variant. It owns generic resource contracts, navigation state, stack updates,
mode dispatch and install-once hosting. No Godot dependencies or
project-specific destinations belong there. The template resolves the artifact,
not a sibling source checkout or composite-build substitution.

The single local `:library:nav` module has two project-owned files:

- `NavDest`: an enum implementing NavKt's `NavigationDestination`. Welcome
  and Counter define their full Godot resource routes. `defaultArgs` defaults to
  the shared `EmptyNavArg`; Counter declares `CounterArgs()` instead. Immutable
  argument classes implement `NavArg`. Counter's all-null parameters select
  persistence; complete parameters select temporary state. Partial payloads,
  negative values, and invalid inventories are rejected. Inventory arguments are
  defensively copied into an unmodifiable list.
- `AppNavigator`: the feature-facing interface and small default facade. Its
  methods delegate to NavKt's `navigate(destination, mode)` instead of
  repeating stack dispatch logic.

```kotlin
navigator.toWelcome() // Reset by default.
navigator.toWelcome(mode = NavigationMode.Push)
navigator.toCounter(CounterArgs(initialCount = 5, initialItemIds = emptyList(), initialExperience = 0)) // Push by default.
navigator.toCounter(CounterArgs(initialCount = 5, initialItemIds = emptyList(), initialExperience = 0), mode = NavigationMode.Replace)
navigator.navBack()
```

`NavigationMode` is provided by NavKt. The project defines each named method's
normal policy, with explicit Push, Replace, and Reset overrides. Features receive
only `AppNavigator` by constructor injection. App composition creates one concrete
facade, injects it into controllers, and installs it in the Godot autoload. Only
app observes navigation state and executes scene transitions.

App's `SceneBindings.kt` maps `NavDest` entries to their Godot classes only.
`SceneRegistry` derives the navigable resource path from `destination.route`;
there is no separate `NavPath` enum or duplicated path string in the binding.
The root injects composition, the destination enum, and the entry's `navArgs`
before `addChild` invokes `_ready`. Counter casts the validated payload to
`CounterArgs` and passes it to `IncrementController` through its factory.
`SceneComponentPath` remains app-only and never enters the navigation graph.
NavKt does not define frontend resource lookup types or naming conventions.

Each call stores a `NavigationEntry(destination, args)` rather than mutating the
enum or its defaults. `state.entry`, `state.destination`, and `state.args` expose
the current values; `state.backStack` contains complete entries. The library
requires the payload's concrete class to match the destination default's class,
including at startup, and rejects mismatches before changing state. Named methods
still provide compile-time argument checking. Use immutable payloads; the library
does not deep-copy consumer objects.


Navigation methods also accept `transition: SceneTransition? = null`. The project
choices are FadeBlack, FadeWhite, and Swipe, mapped to NavKt's existing per-call
hints. Null preserves immediate replacement; Back uses its own requested effect.
Welcome's ordinary button and Counter's Back request FadeBlack; the prefilled
button requests Swipe. Hints stay separate from destination payloads/back-stack arguments.

App composition registers a fresh `SceneTransitionPlayer` factory per enum value.
`SceneTransitionRunner` handles input, cleanup, and the null path, without branching
on individual effects. Players control the full sequence through `play(context)`
and call `context.replaceScene()` exactly once on successful completion. The
context supplies the root host, transition layer, shared surface, and outgoing
scene. A player may use shaders, custom nodes, or capture textures before swapping;
it is not constrained to an overlay or two phases. The callback returns the
configured, attached incoming scene. Persistent layout stays in `scene_main.tscn`.

Fades take 0.2 seconds per half; Swipe uses a viewport-aware diagonal mask shader
for 0.3 seconds per half. Both swap only when fully covered. The deferred root
`collectLatest` cancels superseded playback. Players release custom resources in
non-suspending `cleanup()`/`finally`; the runner clears the shared material/surface
and restores current-scene processing on completion, cancellation, or failure.
See README's transition extension example; no NavKt release is required.

The welcome controller opens a persisted counter or a temporary counter starting
at 5 with explicitly empty inventory and zero experience. The
counter also demonstrates inventory and experience sections selected from one
immutable state; each input event changes only its relevant branch.
`IncrementController` updates temporary state locally. Persisted mode loads and
observes the repository once during initialization. Each event directly launches
its repository operation; Back navigates independently. Mutation controls are
enabled only in Ready state. Back is disabled during initialization and loading,
and remains available after errors.
App opens one Room database at `user://game.db` and closes it on root exit.
The stack retains destinations and arguments, not controllers or live screens.
Returning to a persisted counter reloads its saved values; temporary screens
reconstruct their original arguments.
Back pops when possible and otherwise falls back to Welcome. Repeated requests
for the current destination and equal arguments are ignored, except Reset still collapses the stack.
Transition hints remain data; only app interprets and plays them.

## Dependencies and validation

`:library:nav` exports NavKt with `api(...)`. Features depend on the local
facade module, app wires the implementation, and no feature depends on another
feature. `verifyArchitecture` checks those project boundaries and rejects Godot
plugins, resolved dependencies, or imports outside app.

Publish NavKt and LocaleKt locally before building the template. Generic tests live in their
library repositories; this project tests catalogs, named policy, typed arguments, and feature
controllers with fake navigators. Run the app to check the default and prefilled
routes, component rendering, language changes, and input.
See the README for publishing, version updates, and CI source checkout setup.

## Scene component example: counter panel

The counter screen embeds `scene_component_counter_panel.tscn` from
`app/scene/component`. Its root uses `SceneComponentCounterPanel`, with a panel,
margin, label, and button hierarchy defined entirely in the component scene.
`scene_counter.tscn` references that PackedScene as a persistent instance; Kotlin
looks it up instead of building its layout or recreating it on each state update.

The component has a deliberately small interface:

```kotlin
counterPanel.onIncrement = { controller.onEvent(IncrementEvent.Increment) }
composition.textBindings.bind(activeScope, controller.state) { state ->
    counterPanel.render(
        countText = composition.strings.resolve(TextKeyRes.counterValue(count = StringArg.Number(state.count))),
        incrementText = composition.strings.resolve(TextKeyRes.increment()),
    )
}
```

Set the input callback once during the parent screen's `_ready`. The component
connects its button signal once in its own `_ready`; renders only update text.
The parent's binding responds to state changes and the root language subscription,
resolves the localized copy, and calls `render`. The component owns no controller, navigation, count state,
coroutine scope, or localization service. Embed another instance wherever this
presentation is useful and provide that instance's text and callback separately.

App's `SceneComponentPath.CounterPanel` defines the resource and its Kotlin type
for the app's frontend registry. Components are not navigation destinations;
they have no entries in `NavDest`, `AppNavigator`, or NavKt.

For components whose count changes at runtime, the app-owned frontend registry
supports
`parent.createScene<SceneComponentCounterPanel> { onIncrement = ... }` in app.
Use that only for dynamic content; persistent instances belong in `.tscn` files.
The configuration callback runs before `_ready`, so set callbacks and injected
dependencies there, then call `render` after the component is ready. In the static
example, children are ready before the parent screen's `_ready` runs.

When trying the component in the app, check localized rendering and that each
click increments the counter once, including after switching languages.

## Room persistence and Android packaging

The example uses a singleton counter row (count and experience) and related
inventory item rows. DAOs own SQL and transactional consistency, including the
inventory capacity guard; repositories supply the capacity rule and map sorted
item IDs into immutable feature snapshots. Room flows feed one controller state.
Writes start directly from input events, never from scene disposal. Back does not
wait for in-flight writes; scene exit cancels its controller scope. Language
switching and rendering perform no writes.

`RoomCounterRepository` belongs in `:feature:example:logic` because no other
feature uses it. Shared repository implementations may depend on data:local from
`:library:domain`, following SlyFisher2Client; dependencies never point back from
data:local to domain/features. Scenes call controllers, never repositories or DAOs.

Android's `RoomSQLiteBridge` exposes `applicationInfo.nativeLibraryDir`. App
passes it to the database builder, which configures the bundled SQLite driver.
`stageRoomBridge` builds/stages the AAR and matching Maven dependency coordinate;
the Godot editor export addon packages both. `:app:buildAndroid` depends on staging.
The bridge contains no game rules, DAOs, or database lifecycle code.

Room exports version 1 into `library/data/local/schemas`. Commit schema changes and
provide migrations when increasing the schema version; do not use destructive
fallback. Temporary routes never initialize or access the counter repository.
See README for Android prerequisites and JVM tests covering persistence and controller logic.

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
