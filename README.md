# GodotJvmTemplate

A personal Kotlin/JVM game starter based on SlyFisher2Client's architecture.
Godot game code lives in `app`; feature logic and libraries remain engine independent.
A small Android bridge uses Godot’s plugin API only for native SQLite packaging.
This repository includes an example game, a clean project generator, and a Codex scaffolding skill.

## Requirements and run

Use JDK 17 and Godot 4.7.2. The version catalog pins
Kotlin 2.4.21, Godot JVM 1.0.1, and coroutines 1.10.2; the wrapper pins Gradle 9.1.0.
Before the first build on each machine, publish both standalone KMP libraries:

```sh
cd ../NavKt
./gradlew check publishToMavenLocal
cd ../LocaleKt
./gradlew check publishToMavenLocal
cd ../GodotJvmTemplate
```

This template consumes `com.minutesock:navkt:1` and
`com.minutesock:localekt:5` from Maven Local. It does not build sibling sources
automatically. Clone each standalone library separately; their locations are
independent of the consumer after publication. Both libraries are KMP projects
with JVM as their only initial target. The game modules use Kotlin/JVM, including Android exports.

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

The welcome screen opens a persisted counter: count, inventory items, and
experience survive scene re-entry and app restarts in `user://game.db`.
**Open counter (5)** supplies explicit navigation values and keeps changes temporary;
reopening it resets all sections to those values. Both modes allow increments,
inventory additions, experience gains, and English/Spanish switching. Language
selection lasts for the session. The counter panel is a reusable scene component with
parent-provided text and an increment callback; see the
[component example](docs/game-architecture.md#scene-component-example-counter-panel).
Re-run the launcher after Kotlin changes to rebuild
before playing. The addon and compiled output are generated locally and excluded
from Git.

## Start your project

Use the `$new-godot-project` Codex skill, versioned in
[.agents/skills/new-godot-project](.agents/skills/new-godot-project/SKILL.md):

> Use $new-godot-project to create Smaq with package com.minutesock.smaq.

The skill collects missing name/package/destination values, generates a clean
starter from this live checkout, and builds/verifies the result. Install a personal
symlink to use it from other folders:

```sh
mkdir -p ~/.agents/skills
ln -s "$PWD/.agents/skills/new-godot-project" ~/.agents/skills/new-godot-project
```

Or run the generator directly (destination must not exist):

```sh
python3 scripts/create_project.py --name Smaq --package com.minutesock.smaq --destination ../Smaq
```

Generated projects retain app/domain/nav/localization/data modules, the Room
Android bridge, typed asset loaders, transitions, and button sounds. The example
is replaced by a main menu with Play/Settings/Quit, a placeholder game screen,
and Room-backed language and sound-volume settings. Packages, scene references,
Android export identity, run configurations, schema paths, and project docs are
renamed together. No Git history, build outputs, installed addons, machine settings,
or credentials are copied. The template's `.gitignore` is included to keep generated
build outputs, local settings, and signing keys out of version control.
The existing example project remains intact.

Generator source lives in `scripts/create_project.py`; starter-specific files live
in `tools/project-starter/overlay`. Shared app infrastructure and assets come from
the current checkout, while the overlay maintains the clean starter's behavior.
When changing shared interfaces, update the overlay and verify a generated project:

```sh
python3 -m unittest discover -s scripts -p 'test_create_project.py'
```

Generated projects consume the same pinned published NavKt and LocaleKt artifacts;
ensure their Maven Local prerequisites are available, then follow the generated
README for build, runtime smoke checks, and Android packaging.

## Structure

- `app`: Godot project, persistent scene layout, input/render adapters, composition.
- `library/domain`: shared domain and controller contracts.
- `library/nav`: project-specific destination enum, typed arguments, and named facade; reusable mechanics come from NavKt.
- `library/localization`: project template enums, Spanish catalog, supported languages,
  fallback and plural selectors; reusable resolution comes from LocaleKt.
- `library/data/local`: Room entities, DAOs, database builders, and exported schemas.
- `android/room-bridge`: native SQLite packaging bridge for Android.
- `feature/example/logic`: controller state, input events, navigation, and its feature-local counter repository.

Add features under `feature/<name>/logic`, include them in settings, and wire
them from app. Features depend on the local nav facade and receive `AppNavigator` by
constructor injection; they never depend on Godot or another feature. Libraries
never depend on app or features. Extend `TextKey`/`PluralKey` with English default
templates and account for every entry in each catalog using a translation or
`useFallback()`. `createStringResources()` infers Spanish support from
`spanishCatalog`, with English as the configured fallback. Select `Language.English` or
`Language.Spanish` rather than language-code strings. Resolve text in scenes and
bind screen state through `composition.textBindings` so language changes also
refresh the UI.

### Generated localization resources

`TextKey` opts into LocaleKt's generated resource factories with `@TextRes`.
The localization module applies `com.minutesock.localekt`; settings resolve its
plugin marker and implementation from Maven Local. Existing template resources
can be used directly:

```kotlin
val welcome = TextKeyRes.welcome()
composition.strings.resolve(welcome) // Welcome
composition.strings.setLanguage(Language.Spanish)
composition.strings.resolve(welcome) // Bienvenido
```

To add a parameterized resource, add an entry to `TextKey` and its translation
inside the top-level `spanishCatalog = languageCatalog(...) { ... }` block:

```kotlin
// TextKey enum entry:
Greeting("Hello, {name}"),

// Inside the Spanish languageCatalog block:
TextKey.Greeting("Hola, {name}")
```

Catalogs own their language, declared templates, and plural rule:

```kotlin
val spanishCatalog = languageCatalog(
    Language.Spanish,
    templates = TextKey.entries,
    pluralTemplates = PluralKey.entries,
) {
    TextKey.AppName("Plantilla Godot JVM")
    TextKey.Back("Volver")
    TextKey.OpenPrefilledCounter("Abrir contador ({count})")
    TextKey.Welcome("Bienvenido")
    TextKey.OpenCounter("Abrir contador")
    TextKey.Increment("Incrementar contador")
    TextKey.CounterValue("Contador: {count}")
    TextKey.LoadingCounter("Cargando contador guardado…")
    TextKey.CounterFailure("No se pudieron cargar o guardar los datos del contador.")
    TextKey.SwitchLanguage("English")
    TextKey.AddInventoryItem("Añadir objeto al inventario")
    TextKey.GainExperience("Ganar 10 de experiencia")
    TextKey.InventorySummary("Inventario: {used}/{capacity} espacios")
    TextKey.ExperienceSummary("Experiencia: {points}")
    PluralKey.InventoryItemCount {
        one("{count} objeto de inventario")
        other("{count} objetos de inventario")
    }
}

val strings = StringResources(
    fallbackLanguage = Language.English,
    catalogs = listOf(spanishCatalog),
)
```

Import `com.minutesock.localekt.languageCatalog` and `StringResources`.
The default plural rule returns `One` for 1 and `Other` otherwise. Override it
with the catalog's optional `pluralRule` parameter. All catalogs in one resolver
must declare matching template sets; the resolver infers languages from their
catalogs plus the fallback language. No fallback-language catalog is required.

Every key must be translated or explicitly marked, for example
`TextKey.Greeting.useFallback()` or `PluralKey.InventoryItemCount.useFallback()`.
The build fails on omitted entries, including newly added enum entries, with a
catalog and source-location diagnostic. Catalog blocks use direct declarations;
loops, conditionals, and helper-driven entries cannot be statically checked and
are rejected by the plugin. Runtime checks also enforce complete coverage.

Generated methods and their arguments come only from default templates on the
`@TextRes` enum, not from catalog translations. Keep placeholder names matched in
both; translation order may differ. For the existing prefilled-counter button:

```kotlin
// Default entry in the @TextRes TextKey enum:
OpenPrefilledCounter("Open counter ({count})"),
// Translation in spanishCatalog:
TextKey.OpenPrefilledCounter("Abrir contador ({count})")
// Generated factory:
val prefilled = TextKeyRes.openPrefilledCounter(count = StringArg.Number(5))
```

Adding `{count}` only to the translation leaves the generated factory unchanged
and causes `Missing string argument: count` when resolving that translation.
Catalog coverage checks do not currently check placeholder-name matching.

The next build generates a factory whose argument names come from the placeholders:

```kotlin
val greeting = TextKeyRes.greeting(name = "Tyler")
composition.strings.resolve(greeting) // Hola, Tyler when Spanish is selected

// Use a StringArg for a nested resource or integer:
val nested = TextKeyRes.greeting(name = StringArg.Resource(TextKeyRes.welcome()))
composition.strings.resolve(nested) // Hola, Bienvenido
```

Keep resources in presentation state and resolve them when rendering. The same
resource can be resolved again after a language change. Missing or misspelled
factory arguments fail compilation. Imports for the examples are
`com.minutesock.localekt.Language`, `com.minutesock.localekt.StringArg`, and
`com.minutesock.template.localization.TextKeyRes`.

Run `./gradlew :library:localization:generateLocaleKtResources` or build once to
make new factories available to IDE autocomplete. Generated files stay under
`build/`. The [LocaleKt usage guide](../LocaleKt/README.md#generated-named-arguments-optional)
contains complete JVM/KMP setup, multiple-argument, nested-resource, and UI-state
examples; that relative link requires the sibling LocaleKt checkout locally.

See [Game Architecture](docs/game-architecture.md),
[Coroutine Dispatchers](docs/coroutine-dispatchers.md), and [agent rules](AGENTS.md).

No Room, Android bridges, account services, generated shared code, or game art
is included. Introduce these only when a project needs them.

### Reactive text in scenes

`AppComposition` creates LocaleKt's `LocalizedTextBindings` (import
`com.minutesock.localekt.LocalizedTextBindings`). `SceneMain` starts it once using
its root UI scope. Godot JVM's `nodeScope()` (import `godot.coroutines.nodeScope`)
supplies each node's shared scope and automatically cancels it on tree exit.
Obtain `val activeScope = nodeScope()` inside `_ready()` and register bindings after
resolving node references and render dependencies:

```kotlin
val activeScope = nodeScope()
val controller = composition.createWelcomeController(activeScope)
composition.textBindings.bind(activeScope, controller.state) { state ->
    title.text = composition.strings.resolve(state.titleText)
    open.text = composition.strings.resolve(state.openCounterText)
    prefilled.text = composition.strings.resolve(state.prefilledCounterText)
    language.text = composition.strings.resolve(state.languageText)
}
```

A whole-state callback runs initially, whenever controller state changes, and whenever
the root language collector observes a change. Selector callbacks additionally filter
unchanged selected values before rendering. Language refreshes read the latest state;
no per-scene `language.collect` or `combine` is needed. The counter uses the same
helper to call its component's existing `render(...)` method, including plural text.

`WelcomeState.prefilledCount` supplies both the label's generated resource and the
navigation argument. Copying the state with a different count derives a matching
resource automatically. Tree exit automatically cancels each screen scope, removing
its bindings and releasing node references. Root shutdown disposes all bindings. Start
and bind on the UI thread; the root and scene scopes use `MainThread`, while only
root navigation uses `MainThreadDeferred` for safe tree replacement. Register only
after initializing everything that an immediate first render will touch. The shared
coordinator is published by LocaleKt; node mappings and Godot dispatcher/lifetime
choices remain in the app. It accepts a generic `bindingScope`, and consumers can
subclass it via protected `renderState` and `onLanguageChanged` hooks. See the
[LocaleKt binding guide](../LocaleKt/README.md#reactive-render-bindings) for a generic
example and customization contract.

### One state with selective rendering

The counter screen is a runnable selector example: increment the count, add an
inventory item, or gain experience. Its controller owns one immutable `StateFlow`
with independent nested sections. Each scene binding selects its own section:

```kotlin
composition.textBindings.bind(activeScope, controller.state, select = { it.inventory }) { inventory ->
    // Only runs initially, when inventory changes, or when language changes.
    renderInventoryText(inventory)
}
```

A fishing/count change still evaluates the inventory selector, but an equal selection
skips the render callback entirely. Kotlin data-class value equality supplies the
default comparison. No unrelated Godot node properties are touched. Static localized
captions use the state-free `bind(activeScope) { ... }` overload for initial and
language-only updates:

```kotlin
composition.textBindings.bind(activeScope) {
    back.text = composition.strings.resolve(TextKeyRes.back())
    language.text = composition.strings.resolve(TextKeyRes.switchLanguage())
}
```

This callback requires no controller state or selector and is removed when the
scene scope is cancelled.

Read [One screen state, selective rendering](docs/reactive-state-selectors.md) for
the fishing/inventory `map { it.inventory }.distinctUntilChanged()` example,
controller/scene responsibilities, immutable updates, callback-count expectations,
and links to the working implementation. This is the preferred starting point for
new screens that need one state and independently rendered UI regions.

## Validation

```sh
./gradlew verifyArchitecture :app:build test
./gradlew :app:buildAndroid
```

JVM tests cover controller logic, navigation arguments, localization bindings, and
the data layer using real Room databases. Persistence tests close and reopen a
temporary database to verify saved values; controller tests verify temporary-state
isolation, direct event handling, and load/write failures. CI runs these tests and Android
builds without a Godot binary.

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

`CounterArgs(initialCount, initialItemIds, initialExperience)` implements `NavArg`.
The ordinary button uses `CounterArgs()` with three null fields, selecting saved
data (zero/empty on first use). **Open counter (5)** calls
`navigator.toCounter(CounterArgs(initialCount = 5, initialItemIds = emptyList(), initialExperience = 0))`.
NavKt stores those arguments with the entry; root injects them before `_ready`.
All three fields must be null or populated together. Arguments snapshot the item
list and reject negative values, duplicate/nonpositive IDs, and overfull inventories.
Welcome uses the shared `EmptyNavArg` with no extra argument object to declare.

Named methods have compile-time argument types and Push/Reset defaults, with an
explicit `NavigationMode` override. Direct library calls also validate the
payload's concrete type against the destination defaults before modifying state.
Back restores the previous entry’s arguments; persisted routes then load their saved data.
Keep argument objects immutable. See the architecture document for full wiring.

Navigation methods accept an optional `transition: SceneTransition? = null` argument.
Omitting it keeps immediate scene replacement:

```kotlin
navigator.toCounter(transition = SceneTransition.FadeBlack)
navigator.toCounter(CounterArgs(5, emptyList(), 0), transition = SceneTransition.Swipe)
navigator.navBack(transition = SceneTransition.FadeWhite)
navigator.toWelcome() // Immediate; no animation.
```

The ordinary welcome button demonstrates a black fade; **Open counter (5)**
demonstrates a diagonal shader swipe. Back uses a black fade. Fades take 0.2 seconds
per half and Swipe takes 0.3 seconds per half. Each replaces the scene while fully
covered. Scene input stays disabled until playback completes. New navigation
cancels the active effect and handles the latest request, restoring input and
clearing the previous tween/material. Back uses its own requested effect rather
than restoring the animation of an earlier entry.

### Adding a transition

1. Add a `SceneTransition` enum value with a unique NavKt hint in `:library:nav`.
   The enum contains navigation data only; shaders and Godot objects belong in app.
2. Implement app's `SceneTransitionPlayer`. Its suspending `play(context)` controls
   the entire sequence and calls `context.replaceScene()` exactly once when it is
   ready to swap. The callback returns the configured, attached incoming scene.
   It does not enforce two phases or an overlay: players can animate custom nodes
   or capture the outgoing viewport before replacement for texture-based effects.
3. Register a factory in `AppComposition.transitions`. Each request gets a new
   player; startup validation requires every enum value to have a registration.
   Neither the runner nor the navigation collector needs a new effect branch.

The context supplies the root `host`, transition `layer`, shared `surface`, and
`outgoingScene` (valid until replacement). Persistent overlay layout lives in
`scene_main.tscn`. `FadeTransitionPlayer` demonstrates a plain surface animation;
`SwipeTransitionPlayer` loads its shader through `ShaderAsset.SceneTransitionSwipe`
into a fresh material and animates its progress. Shader scripts and other packaged
asset kinds must each have a sealed asset class owning their paths and typed
loading; consumers reference its named entries. See the
[asset-loading convention](docs/game-architecture.md#asset-loading).
The shader uses viewport coordinates
and maintains its diagonal angle on resize; it works with GL Compatibility.

Players must stop their own animations and release custom resources in `cleanup()`
or `finally`, including on cancellation before a swap. `cleanup()` runs on success,
failure, and cancellation and must not suspend. The runner resets the shared
surface and restores scene processing. The supplied tween helper awaits engine
completion and kills its tween in `finally`. Custom visual nodes belong under the
transition layer and must be freed by their player. Cleanup may resume after tree
teardown; check `GD.isInstanceValid` before touching owned nodes. Screenshot
capture is available through normal Godot APIs; no screenshot pipeline or bonfire effect is included.
NavKt already transports these hints, so its published dependency is unchanged.

Run the Godot transition smoke checks after building:

```sh
./scripts/build_and_run_desktop.sh --headless --max-fps 120 --quit-after 1800 --script "$PWD/scripts/test_scene_transitions.gd"
```

Omit `--headless` to also check shader pixels and viewport resizing with the real
GL Compatibility renderer. Expect `SCENE_TRANSITIONS_SMOKE_PASSED` and no errors.
The checks exercise forward/Back playback, interruptions before/after swapping,
material/input restoration, and owner teardown during animation. Cancelling an
animation does not undo its navigation entry; Back still follows the actual stack.

## Updating standalone libraries

LocaleKt and NavKt use consecutive integer release versions: `1`, `2`, `3`, and so
on. For the next release of a library, increase its root version by exactly one,
regardless of change size. Each library advances independently; do not use
major/minor/patch versions or suffixes. LocaleKt's runtime, Gradle plugin, and
plugin marker always share one version. The `localekt` catalog entry controls
both its runtime dependency and plugin version.

Publish changed library versions from their own repositories and update `navkt`
or `localekt` in this project's version catalog. Keep each source ref used by CI
on a version publishing those coordinates. When intentionally replacing a local
artifact at the same version, rebuild with
`./gradlew --refresh-dependencies :app:build`. Normal template builds never
republish libraries. Maven Local resolution allows only each library's root and
JVM coordinates; other dependencies resolve from Maven Central and Google Maven.

NavKt replaces KotlinNav: change `com.minutesock:kotlin-nav` to
`com.minutesock:navkt:1` and imports from `com.minutesock.nav` to
`com.minutesock.navkt`. Navigation behavior is unchanged. Previous Maven Local
artifacts are retained; there are no package aliases or source substitutions.

LocaleKt version 5 also publishes its Gradle plugin and marker; root publication checks
and publishes those alongside the runtime. Keep the plugin and runtime versions
aligned in the version catalog.

LocaleKt's reusable APIs live in `com.minutesock.localekt`. The template keeps
its own `TextKey`, `PluralKey`, and catalog configuration. See the standalone
LocaleKt README for custom enum templates, custom languages, and plural setup.

## Continuous integration

Each library has its own build/test workflow. This template checks out both
libraries into `.ci/NavKt` and `.ci/LocaleKt`, checks and publishes each to Maven
Local, then builds/tests the template against those artifacts.

Configure `NAV_KT_REPOSITORY` / `NAV_KT_REF` and `LOCALE_KT_REPOSITORY` /
`LOCALE_KT_REF` repository variables. Defaults are `tylerwilbanks/NavKt` and
`tylerwilbanks/LocaleKt`, both at `main`; pin matching tags or commits for
reproducible CI. For private cross-repository checkouts, supply
`NAV_KT_READ_TOKEN` and `LOCALE_KT_READ_TOKEN` secrets with source read access.
Otherwise checkout uses the workflow's GitHub token where it has access.

The local implementation does not create or rename hosted repositories, change
Git remotes, or push source. Publish the standalone repositories (or configure
existing sources containing the new coordinates) before hosted CI can pass.

## Room persistence example

The flow is **scene → controller → feature repository → DAO → Room database**.
Room observations flow back as immutable domain snapshots into one screen state.
Room models and SQL live in `:library:data:local`; controller state never contains
Room entities. Repositories used only by one feature live in that feature, as
`RoomCounterRepository` does here. Move shared repositories into `:library:domain`
when multiple features need them, following SlyFisher2Client’s dependency direction.

Repository suspend methods use `withContext(ioDispatcher)`, defaulting to
`Dispatchers.IO`; observed database flows and mapping use `flowOn(ioDispatcher)`.
Room also uses IO for its query coroutine context. Counter and experience increments
use atomic SQL; inventory additions check capacity and insert in one transaction.
The controller initializes and observes persisted data once. Once ready, each input
event launches its repository operation directly; Back navigates independently.
Load or write failures keep confirmed values visible and set error status.
Temporary routes are immediately ready and do not call the counter repository.

App composition owns one database at Godot’s resolved `user://game.db` and closes
it on root exit. Room exports its initial schema under
`library/data/local/schemas`; commit schema changes and provide migrations for
future versions. Never use destructive migration fallback for player saves.

## Android Room packaging

Install Android SDK platform 35 and build tools, then set `ANDROID_HOME` or use
an ignored `local.properties` containing `sdk.dir=/absolute/path/to/Sdk`. App’s
Godot JVM configuration also discovers the conventional `~/Android/Sdk` location.
Build with `./gradlew :app:buildAndroid`; it stages the bridge AAR and SQLite Maven
coordinate automatically. In Godot, install the matching Android build template
and export with the checked-in Android preset. Keep the Room SQLite editor addon
enabled. Configure your own debug/release signing outside the repository.

The bridge exposes the Android native library directory. App passes it to the
bundled SQLite driver before opening Room. The export addon packages the bridge
and matching Android SQLite dependency. Generated AARs, dependency coordinate
files, Android build trees, and signing keys do not belong in Git. Verify on a
device by changing all three sections, restarting the app, and reopening the saved
counter; the prefilled counter must remain independent.
