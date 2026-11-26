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
