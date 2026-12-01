# Coroutine dispatchers in Godot JVM

Use `GodotDispatchers.MainThread` for ordinary scene state collection and rendering.
Use `GodotDispatchers.MainThreadDeferred` when an operation specifically needs to
wait until the current callback returns. Both execute on Godot's main thread;
choosing between them is a decision about timing.

This guide describes the behavior in the template's Godot JVM 1.0.1 dependency,
checked against its `godot/coroutines/GodotDispatchers.kt` source.

## Immediate and deferred execution

| Dispatcher | Called from Godot's main thread | Called from another thread |
| --- | --- | --- |
| `MainThread` | Runs inline until suspension | Queues work onto the main thread |
| `MainThreadDeferred` | Always queues work through Godot's deferred-call queue | Queues work onto the main thread |

`MainThread` behaves like `Dispatchers.Main.immediate`.
`MainThreadDeferred` behaves like a queued `Dispatchers.Main`. These are behavioral
comparisons; use the Godot dispatchers when interacting with Godot nodes.

With deferred dispatch, a normal `launch` starts at a subsequent message-queue
flush, after the launching call returns. Resumptions that need dispatch also go
through that queue. This adds a scheduling hop; it does **not** promise a full
frame delay or a particular point in the next frame. Use an explicit frame wait,
such as `awaitNextProcess()`, when the requirement is to wait for a process frame.

For example, when called on Godot's main thread:

```kotlin
println("A")
scope.launch(GodotDispatchers.MainThread) {
    println("B")
}
println("C")
// A, B, C: this coroutine does not suspend.
```

Replacing the dispatcher with `MainThreadDeferred` gives `A, C, B`. A `suspend`
function is not guaranteed to suspend: cached results or already-completed
operations can return immediately. Do not rely on an incidental suspension to
establish ordering.

## Default for scene scopes

Use Godot JVM's `nodeScope()` directly and keep a local reference for repeated use:

```kotlin
import godot.coroutines.nodeScope

// Inside _ready(), after initializing render dependencies:
val activeScope = nodeScope()
val controller = composition.createWelcomeController(activeScope)
composition.textBindings.bind(activeScope, controller.state) { state ->
    title.text = composition.strings.resolve(state.titleText)
}
```

Each node gets a shared scope with `SupervisorJob` and `MainThread`, automatically
canceled when the node exits the tree. Scenes need no scope field or manual
cancellation override. Call `nodeScope()` only while inside the tree, such as in
`_ready()` or later callbacks; never call it in a property initializer.

This keeps updates on the correct thread without unnecessarily queueing each
resumption. For example, a `StateFlow` collector can receive its initial value
inside the call to `launch`. Initialize every node reference and dependency that
the collector uses **before** launching it. Inject scene dependencies before
`addChild` triggers `_ready`.

The root and screen UI scopes use `MainThread`. `SceneMain` starts the app's single
language collector through LocaleKt's `LocalizedTextBindings` and launches its navigation
collector explicitly with `MainThreadDeferred`. Text updates can therefore run
inline, while scene-tree replacement waits until the requesting callback returns.
Initialize all node references and controller state before calling
`composition.textBindings.bind(...)`; its first render may run inside that call.
Cancelling a screen scope disposes its binding. Root cancellation also stops the
language collector and disposes any remaining bindings.

## Scene and controller lifetime

`SceneMain` and each screen have separate node scopes. Main's scope owns navigation
collection and the localization coordinator. A screen's scope owns its controller
work and render bindings; it ends when navigation removes that screen.

Background/resume and focus changes do not remove these nodes from the tree, so
controllers, scopes, navigation, and in-memory state remain alive while the process
survives. This does not guarantee coroutine execution while the OS suspends the app.
Process termination discards in-memory state. The normal counter route commits count,
inventory, and experience to Room through repository methods on `Dispatchers.IO`;
reopening reloads those values. The explicit-argument counter remains temporary.
Each persisted event launches its repository operation directly from `onEvent`.
Back navigates independently; scene removal cancels in-flight controller work.
Scene cancellation and IO dispatching are separate concerns: `withContext(IO)` does
not by itself make a scene-owned operation survive scene removal.

Navigation creates a fresh scene/controller pair from its entry arguments. Do not
reuse controllers with canceled scopes or detach and reattach existing screens:
`_ready()` normally runs once per node, so reattachment does not recreate the
controller and bindings. A subsequent scope lookup cannot update a scope already
injected into an existing controller.

## When deferred dispatch is useful

Use deferred dispatch when another callback must finish before the operation
starts. The template uses it for navigation; a completion signal awaited by another
script is another case where that ordering matters.

### Replacing the current screen

A button callback calls a controller, which updates navigation state. With an
immediate navigation collector, that update can resume the collector inside the
button callback and remove the screen that owns the button before the callback
returns.

`SceneMain` defers its navigation collector so screen replacement happens after
the requesting callback returns. Keep this policy at the consumer that changes
the tree, covering navigation requests from every controller:

```kotlin
// In SceneMain._ready(), after installing the navigator and starting text bindings:
val activeScope = nodeScope()
activeScope.launch(GodotDispatchers.MainThreadDeferred) {
    navigator.state.collect { state ->
        currentScene?.let { removeChild(it); it.queueFree() }
        currentScene = createScene(sceneRegistry.resourceFor(state.destination)) { next ->
            (next as AppScreen).apply {
                composition = this@SceneMain.composition
                destination = state.destination
                navArgs = state.args
            }
        }
    }
}
```

The collector belongs to Main's scope, so it survives removing an individual
screen. Screens and controllers can request navigation directly; they need no
extra deferred launch. Arguments and composition are still injected before the
new scene enters the tree and runs `_ready()`.

This queues the initial collection and later resumptions that require dispatch.
It does not guarantee a frame delay or that every intermediate navigation state
will be rendered: `StateFlow` exposes the latest state and may conflate updates.

### Letting a caller await a completion signal

A script might start an operation and then await its completion signal:

```gdscript
worker.start_work()
await worker.work_finished
```

If `start_work()` launches an immediate coroutine that finishes without suspending,
it can emit `work_finished` before the caller reaches `await`. A cached result can
make this happen even if the operation calls a suspending function.

For an API with this calling pattern, launch the operation with deferred dispatch
inside `start_work()`:

```kotlin
nodeScope().launch(GodotDispatchers.MainThreadDeferred) {
    // Perform the operation, then emit its completion signal.
    workFinished.emit()
}
```

Here `workFinished` represents an already declared completion signal. The deferred
launch lets the method return and the caller subscribe before the body starts.
The starter currently has no such worker API; apply this pattern when adding one.
Connecting the listener before starting the operation also establishes the order.

Keep ordinary state collection and rendering on `MainThread`. Deferred dispatch
cannot fix uninitialized render dependencies, extend a node's lifetime, or move
expensive work off the main thread. When an operation must wait for a process
frame, use an explicit frame wait such as `awaitNextProcess()` instead.

## Lifetime, failures, and expensive work

The other parts of the scope serve separate purposes:

- `CoroutineScope` owns the launched work. `nodeScope()` delegates lifecycle
  ownership to Godot JVM. Any separately created custom scope still needs
  explicit cancellation by its owner; choosing a dispatcher alone does not tie it
  to a node's lifetime.
- `SupervisorJob` prevents one failing child coroutine from cancelling its
  siblings. It does not catch or hide exceptions; handle expected failures and
  render an appropriate state.
- The dispatcher determines where and when coroutine execution happens. Neither
  main-thread dispatcher makes blocking I/O or expensive computation asynchronous.

Keep long CPU work and blocking I/O off the main thread using suitable injected
worker dispatchers. Pass plain data to that work, then return to the Godot main
thread before accessing nodes or the scene tree. Feature and library modules must
remain engine independent: app supplies their scopes and dispatchers without
adding Godot imports to those modules.

## Checking a dispatcher change

Check the first state render, button callbacks, navigation in both directions,
scene exit while work is pending, and any signal-based completion contract.
Pay attention to initialization assumptions exposed by immediate execution.
Build and run unit tests, then try navigation, localization, and counter updates
in the app:

```sh
./gradlew :app:build test
./scripts/build_and_run_desktop.sh
```

For upstream details, see the Godot JVM
[coroutine reference](https://godot-kotl.in/en/stable/reference/binding/coroutines/)
and [coroutine guide](https://godot-kotl.in/en/stable/guide/coroutines/).
