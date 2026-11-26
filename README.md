# GodotJvmTemplate

A personal Kotlin/JVM game starter based on SlyFisher2Client's architecture.
Godot lives only in `app`; feature logic and libraries remain engine independent.
This repository is a GitHub template, not a Python Cookiecutter generator.

## Requirements and run

Use JDK 17 and Godot 4.7.2. The version catalog pins
Kotlin 2.4.21, Godot JVM 1.0.1, and coroutines 1.10.2; the wrapper pins Gradle 9.1.0.
Set `JAVA_HOME` to your JDK directory, or ensure `java` and `javac` are on `PATH`.

In IntelliJ IDEA, open this repository's root folder and let Gradle sync. Set the
project SDK and Gradle JVM to JDK 17. Select the shared **GodotJvmTemplate** run
configuration and click Run. **GodotJvmTemplate Editor** builds the Kotlin code
and opens the Godot editor instead. These configurations use IntelliJ's Shell
Script support; enable that plugin if they are not recognized.

From a terminal, run:

```sh
./scripts/build_and_run_desktop.sh
```

The launcher builds Kotlin before starting Godot and installs the JVM addon if
it is missing. It looks for Godot at
`~/dev/godot/Godot_v4.7.2-stable_linux.x86_64`, then for `godot` or `godot4` on
`PATH`. Override the executable with `GODOT_BIN` if your installation is elsewhere:

```sh
GODOT_BIN=/absolute/path/to/godot ./scripts/build_and_run_desktop.sh
./scripts/build_and_run_desktop.sh --editor
```

Set `GODOT_BIN` and `JAVA_HOME` in the run configuration's environment variables
when IntelliJ does not inherit your terminal environment. The shared launcher
uses Bash, matching the Linux/macOS setup; on Windows, use a Bash environment
or build with `gradlew.bat :app:installAddon :app:build` and open
`app/project.godot` manually.

The welcome screen opens a counter; add items, switch English/Spanish on either
screen, and navigate back. Language persists during the session; counter state
resets on screen re-entry. The counter panel is a reusable scene component with
parent-provided text and an increment callback; see the
[component example](docs/game-architecture.md#scene-component-example-counter-panel).
Re-run the launcher after Kotlin changes to rebuild
before playing. The addon and compiled output are generated locally and excluded
from Git.

## Start your project

Use GitHub's **Use this template** button, then clone the new repository.
Change `rootProject.name` in settings and `config/name` in `app/project.godot`.
Rename the package root `com.minutesock.template` in Kotlin sources/tests and
move its directories; update script paths in `.tscn` files to match. Update the
catalog's app name, README, and any smoke-test expectations you change.
Run the build and smoke check after renaming. Remove or replace the example
feature and its Gradle includes/dependencies when adding your own screens.

## Structure

- `app`: Godot project, persistent scene layout, input/render adapters, composition.
- `library/domain`: shared domain and controller contracts.
- `library/nav`: data-only destinations, navigation state, transition hints.
- `library/localization`: catalogs, typed resources, formatting, plural rules.
- `feature/example/logic`: controller state, input events, and navigation effects.

Add features under `feature/<name>/logic`, include them in settings, and wire
them from app. Features never depend on Godot, nav, or another feature. Libraries
never depend on app or features. Extend the catalogs and `TextKey`/`PluralKey`
for new copy; resolve text in scenes and observe language alongside screen state.
See [Game Architecture](docs/game-architecture.md),
[Coroutine Dispatchers](docs/coroutine-dispatchers.md), and [agent rules](AGENTS.md).

No Room, Android bridges, account services, generated shared code, or game art
is included. Introduce these only when a project needs them.

## Validation

```sh
./gradlew verifyArchitecture :app:build test
/path/to/godot --headless --editor --path app --import
/path/to/godot --headless --path app --script ../scripts/smoke.gd
```

The smoke check exercises both scenes, controller updates, plurals, language
switching, back navigation, and controller recreation. Scene exit cancels its
controller/collector scope. CI builds and tests without needing a Godot binary;
run the engine smoke check locally whenever scene wiring changes.

On the local Godot 4.7.2 / JVM 1.0.1 setup used to validate this template, the
first headless editor import completed its scan but exited with code 134.
Repeating the import exited successfully, and the runtime smoke check passed
from both the working repository and a fresh clone. The cause is unresolved;
if you encounter it, repeat the import and require the smoke check to pass.

Navigation follows SlyFisher2Client: app owns `ScenePath`, `NavDest`,
`AppNavigator`, and the thin `SceneNavigator` autoload. Add project-specific
paths/destinations there; the navigation library supplies resource lookup,
registration, back-stack operations, back fallback, and installation. Scenes use
`navigator.to...()` via the app extension. See the architecture document's
consumer-defined navigation section for adding screens and typed arguments.
