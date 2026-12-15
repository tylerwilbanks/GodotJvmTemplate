# GodotJvmTemplate

Kotlin/JVM Godot starter with a main menu, localization, navigation, typed assets,
and Room persistence on desktop and Android. Start game work in `SceneGame`.

## Build and run

Use JDK 17, Python 3 for the template generator, and the Godot/JVM-compatible Godot
version pinned by the source template. Dependency/tool versions live in
`gradle/libs.versions.toml` and the Gradle wrapper. Install Android SDK platform 35
and build-tools 35.0.0 for Android, setting `ANDROID_HOME` or `sdk.dir` in your own
untracked `local.properties`.

NavKt and LocaleKt (including LocaleKt's Gradle plugin) must already be published
to Maven Local at the pinned versions. They remain independent published libraries;
this game does not include their sources or build them automatically. If resolution
fails, publish the matching releases from their own checkouts as a separate setup step.

```sh
./gradlew verifyArchitecture :app:build test :app:buildAndroid
./scripts/build_and_run_desktop.sh
./scripts/build_and_run_desktop.sh --editor
```

The launcher installs the Godot JVM addon when missing. Override its Godot lookup
with `GODOT_BIN=/path/to/godot`. Open the root in IntelliJ, use JDK 17, and select
the shared **GodotJvmTemplate** or **GodotJvmTemplate Editor** run configuration.
Windows users can run `gradlew.bat :app:installAddon :app:build` and open
`app/project.godot` with the matching engine; the launcher uses Bash.

## Starter behavior

Play opens a placeholder game screen; Back returns to the menu. Settings changes
English/Spanish and sound volume (0–100%, with 0 muted); Back returns to the menu.
Quit exits. Fresh installations use English and 25% sound volume. Language and
volume survive navigation and restarts in `user://game.db`. App name is preserved
across translations. Buttons play the packaged click sound through `SoundAsset`.
Settings expose loading/failure status and Retry; a failed save keeps the last saved
value, and the user can repeat the change. Saves run in the root scope and are
serialized, so leaving Settings does not cancel a pending save.

## Modules and development

- `app`: Godot scenes, frontend bindings, assets, platform effects, composition.
- `feature/main-menu/logic`, `feature/settings/logic`: engine-independent input/controllers.
- `library/nav`: destinations and named AppNavigator facade over published NavKt.
- `library/localization`: `@TextRes` templates, complete Spanish catalog, LocaleKt factories.
- `library/domain`: shared immutable settings, repository, root-scoped settings store.
- `library/data/local`: Room entities, DAO, builders, committed version-1 schema.
- `android/room-bridge`: exposes the native SQLite directory through the Android plugin.

Read [AGENTS.md](AGENTS.md) and [architecture](docs/game-architecture.md) before
adding features. Keep module boundaries and immutable screen state, load frontend
assets through `Asset<T>` entries, and keep layout in `.tscn` files.

For a new screen, add its destination and navigator method, create its scene and
app binding in `sceneRegistry`, and inject arguments before adding it to the tree.
Use `EmptyNavArg` unless the route requires immutable typed arguments. Put gameplay
rules in a new feature logic module; keep the placeholder scene as an app adapter.

For persistence, add entities/DAOs only in data/local. Repositories map database
models to immutable values and move database calls to their injected IO dispatcher.
App owns `user://game.db` and closes the database. After releasing this project's
schema version 1, increment the version with explicit migrations; never delete
schemas or use destructive migration fallback. This starter's schema is independent
of the source template's example database.

## Runtime smoke test

With the compatible Godot binary available:

```sh
./scripts/build_and_run_desktop.sh --headless --max-fps 120 --script "$PWD/scripts/test_starter.gd"
```

The smoke test uses a temporary database directory, exercises menu/game/settings,
language, button audio, volume/muting, and scene cleanup, then removes its test save.
JVM tests additionally close and reopen a real Room database to verify persistence.

## Android

`:app:buildAndroid` stages the Room bridge AAR and native SQLite dependency for the
Godot export plugin. Install the matching Godot Android build template and configure
export SDK/signing locally. The Android export package is `com.minutesock.template`.
Do not commit build trees, local SDK settings, signing keys, or user saves.
Building the Android artifacts does not replace an on-device install/export check.
