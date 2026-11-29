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

For normal state observers and UI updates, prefer:

```kotlin
val activeScope = CoroutineScope(
    SupervisorJob() + GodotDispatchers.MainThread,
)
```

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

## When deferred dispatch is useful

### Returning a result through a signal

A GDScript caller might start an operation and then await its completion signal:

```gdscript
worker.start_work()
var result = await worker.work_finished
```

If the Kotlin coroutine starts immediately and finishes without suspending, it
can emit `work_finished` before the caller reaches `await`. The caller misses the
signal and keeps waiting. Launching that operation with `MainThreadDeferred`
allows `start_work()` to return before the coroutine emits its result. Explicitly
connecting the listener before starting work is another way to establish ordering.

This is a reason to defer that operation, not every coroutine in the scene.

### Scene-tree changes during callbacks

Immediate execution can resume observers inside the callback that changes their
state. For example, a button callback updates navigation state and the navigation
collector may immediately begin replacing the screen that owns the button.

When an engine callback or tree operation requires postponing those changes,
defer the actual scene-tree mutation in the app's navigation adapter. Keep this
policy centralized. Deferred execution is not a substitute for correct lifecycle
ownership, and ordinary UI property updates do not all need to be deferred.

A specific coroutine can override its scope's default dispatcher:

```kotlin
scope.launch(GodotDispatchers.MainThreadDeferred) {
    navigator.toCounter()
}
```

This example queues a navigation request until after the launching callback.
If scene replacement must always be deferred regardless of the caller, enforce
that at the root scene's navigation collector instead.

## Lifetime, failures, and expensive work

The other parts of the scope serve separate purposes:

- `CoroutineScope` owns the launched work. A manually created scope must be
  cancelled in `_exitTree`, as the starter scenes do. Selecting a Godot
  dispatcher does not automatically tie a custom scope to a node's lifetime.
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
