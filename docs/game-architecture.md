# Game Architecture

Based on the Godot JVM architecture in `SlyFisher2Client`, especially its
`AGENTS.md`, app composition, controllers, navigation, and localization modules.
Here `library/navigation` is named `library/nav`, and `library/strings` is named
`library/localization`. Godot rendering and scene ownership stay entirely in app.

## Module boundaries

- `:app` is the entry point, composition root, and only module allowed to apply
  the Godot plugin, depend on Godot, or import Godot APIs. It owns scenes,
  rendering, input wiring, assets, engine adapters, and concrete transitions.
- `:feature:<name>:logic` contains engine-independent controllers, immutable
  state, input events, effects, optional ECS, and feature use cases. Add these
  modules as features are implemented. Features never depend on other features.
- `:library:domain` holds shared models, repository contracts, use cases, and
  controller contracts. Keep game rules independent of rendering and engines.
- `:library:nav` holds typed data-only destinations, back-stack state, and
  transition hints. Only app composition consumes it to execute scene changes;
  feature controllers emit navigation effects with domain data instead.
- `:library:localization` owns typed text keys, string resources, catalogs, formatting,
  plural rules, and selected-language state. It has no engine dependency.
- Libraries may depend on other libraries when needed, but never on app or
  features. App depends on feature logic and libraries. Feature logic depends
  on libraries, except navigation. Keep dependencies acyclic.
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

Navigation effects contain domain values such as IDs. App maps effects to typed
navigation destinations and maps those destinations to Godot scenes. Navigation
arguments carry data only, never repositories, controllers, or service instances.
The navigation library records state and hints; app plays transitions.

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

## Consumer-defined navigation

Follow the SlyFisher2Client pattern with these app-owned definitions:

- `ScenePath` is an enum implementing `SceneResourcePath<Node>`. Entries such as
  `ScenePath.MainMenu` or `ScenePath.World` supply the path and Kotlin scene type.
  Use library helpers `sceneRoute("main_menu")` and `sceneComponentRoute("entry")`.
- `NavDest` extends `SceneDestination`; each destination supplies its `scenePath`.
  The library derives `route` automatically. Use data-class destinations for
  arguments such as a character ID; the scene root must inject those values
  before adding the scene to the tree.
- `AppNavigator` extends `Navigator<NavDest>` with `ScenePath.entries`, a starting
  destination, and an optional back fallback. It defines project policy methods
  such as `toMainMenu()` or `toWorld(id)`. Stack operations, route registration,
  transition configuration, state, and root-back fallback live in the library.
- `SceneNavigator` is a Godot autoload in app. Delegate `NavigatorProvider` to
  `NavigatorHost` for install-once behavior. App composition creates the navigator;
  the root installs it before adding screens. The `Node.navigator` extension
  accesses the autoload, so screens can call project-specific methods directly.

`SceneRegistry` accepts the consumer's scene and optional component enums and
provides typed lookup with uniqueness checks. For example, app's
`createScene<SceneMainMenu> { ... }` uses that registry. The Godot adapter loads,
instantiates, and validates the root type, configures dependencies **before**
`addChild` invokes `_ready`, and attaches the scene. The app root owns replacement
and cleanup; the library imports no Godot classes. Add a path and destination,
then a policy method only when it adds value; no route list or routing `when`
needs to be maintained separately.

Named transitions remain hints; implement animations in app when needed. The
current starters replace screens immediately. Feature controllers continue to
emit engine-independent effects instead of depending on this navigation API.

## Scene component example: counter panel

The counter screen embeds `scene_component_counter_panel.tscn` from
`app/scene/component`. Its root uses `SceneComponentCounterPanel`, with a panel,
margin, label, and button hierarchy defined entirely in the component scene.
`scene_counter.tscn` references that PackedScene as a persistent instance; Kotlin
looks it up instead of building its layout or recreating it on each state update.

The component has a deliberately small interface:

```kotlin
counterPanel.onIncrement = { controller.onEvent(ExampleEvent.Increment) }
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

`SceneComponentPath.CounterPanel` registers the resource and its Kotlin type in
the shared scene registry, alongside screen paths. Components are not navigation
destinations, so do not add them to `NavDest` or `AppNavigator`.

For components whose count changes at runtime, the same registry supports
`parent.createScene<SceneComponentCounterPanel> { onIncrement = ... }` in app.
Use that only for dynamic content; persistent instances belong in `.tscn` files.
The configuration callback runs before `_ready`, so set callbacks and injected
dependencies there, then call `render` after the component is ready. In the static
example, children are ready before the parent screen's `_ready` runs.

The engine smoke check verifies component instancing, localized rendering,
forwarded input, stable instance identity during updates, and one controller
increment per click after repeated renders.
