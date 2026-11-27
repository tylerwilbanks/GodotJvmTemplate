# Game Architecture

Based on the Godot JVM architecture in `SlyFisher2Client`, especially its
`AGENTS.md`, app composition, controllers, navigation, and localization modules.
Reusable navigation infrastructure is published separately as KotlinNav.
The local `library/nav` contains the project's navigation vocabulary and policy.
Features can navigate through an injected interface while Godot code and scene
class bindings remain in app.

## Module boundaries

- `:app` is the entry point, composition root, and only module allowed to apply
  the Godot plugin, depend on Godot, or import Godot APIs. It owns scenes,
  rendering, input wiring, assets, engine adapters, and concrete transitions.
- `:feature:<name>:logic` contains engine-independent controllers, immutable
  state, input events, effects, optional ECS, and feature use cases. Controllers
  may request navigation through an injected `AppNavigator` from `:library:nav`. Add these
  modules as features are implemented. Features never depend on other features.
- `:library:domain` holds shared models, repository contracts, use cases, and
  controller contracts. Keep game rules independent of rendering and engines.
- `:library:nav` defines the project's `AppNavigator`, destinations, typed
  arguments, destination enum with complete resource routes, and small default facade. It exports the versioned
  KotlinNav Maven dependency, which owns reusable state/stack/registry/hosting code.
- `:library:localization` owns typed text keys, string resources, catalogs, formatting,
  plural rules, and selected-language state. It has no engine dependency.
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

App composition constructs repositories, use cases, controllers, and scopes.
Tie controllers and collectors to scene lifetime and cancel their work when the
scene exits. Collect on the Godot main thread before touching nodes. Keep entry
work minimal and defer optional expensive UI until essential content is ready.
Fail fast on initialization order mistakes instead of guarding `lateinit` fields
with `::property.isInitialized`.

Prefer `GodotDispatchers.MainThread` for ordinary scene state collection and
rendering. Use deferred dispatch where callback ordering requires it. See
[Coroutine Dispatchers](coroutine-dispatchers.md) for timing, scope lifetime,
signal ordering, and the current starter scopes.

## Controllers and state

Controllers coordinate feature actions, state transitions, use cases, repositories,
and any ECS world lifecycle. Keep state, events, effects, and render intents
engine independent. Prefer one immutable state when fields change together;
use separate flows for independent areas. Update affected UI properties without
rebuilding entire scenes on each emission.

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
in app and observe its language flow alongside screen state so existing scenes
update when language changes.

English is the default catalog and fallback for missing translations. Add new
languages and plural rules in `:library:localization`. Use plural resources for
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

KotlinNav is a standalone repository publishing `com.minutesock:kotlin-nav` to
Maven Local. It is a KMP library with JVM as its only initial target;
this Godot project remains JVM-only and consumes the JVM variant. It owns generic resource contracts, navigation state, stack updates,
mode dispatch and install-once hosting. No Godot dependencies or
project-specific destinations belong there. The template resolves the artifact,
not a sibling source checkout or composite-build substitution.

The single local `:library:nav` module has two project-owned files:

- `NavDest`: an enum implementing KotlinNav's `NavigationDestination`. Welcome
  and Counter define their full Godot resource routes. `defaultArgs` defaults to
  the shared `EmptyNavArg`; Counter declares `CounterArgs()` instead. Immutable
  argument classes implement `NavArg`; negative initial counts are rejected.
- `AppNavigator`: the feature-facing interface and small default facade. Its
  methods delegate to KotlinNav's `navigate(destination, mode)` instead of
  repeating stack dispatch logic.

```kotlin
navigator.toWelcome() // Reset by default.
navigator.toWelcome(mode = NavigationMode.Push)
navigator.toCounter(CounterArgs(initialCount = 5)) // Push by default.
navigator.toCounter(CounterArgs(initialCount = 5), mode = NavigationMode.Replace)
navigator.navBack()
```

`NavigationMode` is provided by KotlinNav. The project defines each named method's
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
KotlinNav does not define frontend resource lookup types or naming conventions.

Each call stores a `NavigationEntry(destination, args)` rather than mutating the
enum or its defaults. `state.entry`, `state.destination`, and `state.args` expose
the current values; `state.backStack` contains complete entries. The library
requires the payload's concrete class to match the destination default's class,
including at startup, and rejects mismatches before changing state. Named methods
still provide compile-time argument checking. Use immutable payloads; the library
does not deep-copy consumer objects.

The welcome controller opens a default counter or a counter starting at 5.
`IncrementController` increments state and requests Back through its injected
navigator. The stack retains destinations and arguments, not controller edits or
live screens. Returning reconstructs the controller from its original arguments.
Back pops when possible and otherwise falls back to Welcome. Repeated requests
for the current destination and equal arguments are ignored, except Reset still collapses the stack.
Transition hints remain data; app currently replaces scenes immediately.

## Dependencies and validation

`:library:nav` exports KotlinNav with `api(...)`. Features depend on the local
facade module, app wires the implementation, and no feature depends on another
feature. `verifyArchitecture` checks those project boundaries and rejects Godot
plugins, resolved dependencies, or imports outside app.

Publish KotlinNav locally before building the template. Generic tests live in the
library repository; this project tests named policy, typed arguments, and feature
controllers with fake navigators. The Godot smoke check covers the default and
prefilled routes, component rendering, language changes, input, and scene teardown.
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
counterPanel.render(
    countText = composition.strings.plural(PluralKey.ItemCount, state.count),
    incrementText = composition.strings.text(TextKey.Increment),
)
```

Set the input callback once during the parent screen's `_ready`. The component
connects its button signal once in its own `_ready`; renders only update text.
The parent observes controller state and language, resolves the localized copy,
and calls `render`. The component owns no controller, navigation, count state,
coroutine scope, or localization service. Embed another instance wherever this
presentation is useful and provide that instance's text and callback separately.

App's `SceneComponentPath.CounterPanel` defines the resource and its Kotlin type
for the app's frontend registry. Components are not navigation destinations;
they have no entries in `NavDest`, `AppNavigator`, or KotlinNav.

For components whose count changes at runtime, the app-owned frontend registry
supports
`parent.createScene<SceneComponentCounterPanel> { onIncrement = ... }` in app.
Use that only for dynamic content; persistent instances belong in `.tscn` files.
The configuration callback runs before `_ready`, so set callbacks and injected
dependencies there, then call `render` after the component is ready. In the static
example, children are ready before the parent screen's `_ready` runs.

The engine smoke check verifies component instancing, localized rendering,
forwarded input, stable instance identity during updates, and one controller
increment per click after repeated renders.
