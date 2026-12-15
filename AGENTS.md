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
