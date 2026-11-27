# GodotJvmTemplate

A personal Kotlin/JVM game starter based on SlyFisher2Client's architecture.
Godot lives only in `app`; feature logic and libraries remain engine independent.
This repository is a GitHub template, not a Python Cookiecutter generator.

## Requirements and run

Use JDK 17 and Godot 4.7.2. The version catalog pins
Kotlin 2.4.21, Godot JVM 1.0.1, and coroutines 1.10.2; the wrapper pins Gradle 9.1.0.
Before the first build on each machine, publish the standalone KotlinNav library:

```sh
cd ../KotlinNav
./gradlew check publishToMavenLocal
cd ../GodotJvmTemplate
```

This template consumes `com.minutesock:kotlin-nav:0.4.0` from Maven Local. It does
not build sibling sources automatically. Clone KotlinNav separately if it is not
already present; its location is independent of the consumer after publication.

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
- `library/nav`: project-specific destination enum, typed arguments, and named facade; reusable mechanics come from KotlinNav.
- `library/localization`: catalogs, typed resources, formatting, plural rules.
- `feature/example/logic`: controller state, input events, and navigation effects.

Add features under `feature/<name>/logic`, include them in settings, and wire
them from app. Features depend on the local nav facade and receive `AppNavigator` by
constructor injection; they never depend on Godot or another feature. Libraries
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

Navigation uses two local source files: `NavDest` declares destinations and typed
arguments, and `AppNavigator` declares named policies. Each destination contains
the actual resource route; the app registry maps it to a scene class without
repeating its file path. Components and their resource definitions remain app-only.

## Navigation arguments example

```kotlin
enum class NavDest(
    override val route: String,
    override val defaultArgs: NavArg = EmptyNavArg,
) : NavigationDestination {
    Welcome("res://scene/scene_welcome.tscn"),
    Counter("res://scene/scene_counter.tscn", CounterArgs()),
}
```

`CounterArgs(initialCount)` implements `NavArg`. Run the template, choose
**Open prefilled counter**, and the welcome controller calls
`navigator.toCounter(CounterArgs(initialCount = 5))`. KotlinNav stores those args
with that navigation entry; the root injects them before the screen's `_ready`,
and `IncrementController` starts at 5. The ordinary counter button starts at 0.
Welcome uses the shared `EmptyNavArg` with no extra argument object to declare.

Named methods have compile-time argument types and Push/Reset defaults, with an
explicit `NavigationMode` override. Direct library calls also validate the
payload's concrete type against the destination defaults before modifying state.
Back restores the previous entry's arguments, not later edits to controller state.
Keep argument objects immutable. See the architecture document for full wiring.

## Updating KotlinNav

Publish changed library versions from its own repository and update `kotlin-nav`
in this project's version catalog. Keep the source ref used by CI on a version
that publishes those same coordinates. When intentionally replacing a local
artifact at the same version during development, rebuild with
`./gradlew --refresh-dependencies :app:build`. A normal template build never
republishes the library. Maven Local resolution is restricted to the KotlinNav
root and JVM coordinates; other dependencies continue to resolve from Maven Central.

## Continuous integration

KotlinNav has its own build/test workflow. This template's workflow checks out
KotlinNav into `.ci/KotlinNav`, tests and publishes it to the runner's Maven Local
repository, then builds/tests the template against that Maven artifact.

Configure repository variables `KOTLIN_NAV_REPOSITORY` and `KOTLIN_NAV_REF` to
choose the source repository and revision. Defaults are `tylerwilbanks/KotlinNav`
and `main`; pin a matching tag or commit for reproducible CI. For a private
cross-repository checkout, set `KOTLIN_NAV_READ_TOKEN` to a token with read access
to that repository. Without it, checkout uses the workflow's normal GitHub token,
which works only where it has access. The remote must exist before hosted CI can
pass. No hosted KotlinNav repository is created by the local extraction workflow.
