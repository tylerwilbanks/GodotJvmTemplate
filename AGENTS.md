# Project rules

Follow [the architecture](docs/game-architecture.md).

- Only `:app` may depend on Godot or import its APIs.
- Features never depend on another feature. Inject the project-defined
  `AppNavigator` from `:library:nav`; features never instantiate scenes.
- Libraries never depend on app or features.
- `:library:nav` owns the project's `NavDest` enum, typed argument classes,
  and named navigator facade. Reusable mechanics come from the published
  `com.minutesock:kotlin-nav` dependency, not copied sources or a composite build.
- Arguments implement `NavArg` and stay immutable; use `EmptyNavArg` when no
  payload is needed. App injects each entry's arguments before the scene enters the tree.
- App owns component paths, frontend resource lookup, Godot class bindings,
  the `SceneNavigator` lifecycle adapter, dependency composition, and transitions.
- Keep string catalogs and localization in `:library:localization`.
- Keep persistent node layout in app scene files and business rules in controllers
  and domain operations.
- Put companion objects at the bottom of classes. Do not guard lateinit properties
  with `::property.isInitialized`; fix initialization order.
