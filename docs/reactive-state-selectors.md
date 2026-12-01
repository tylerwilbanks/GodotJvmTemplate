# One screen state, selective rendering

A Godot Kotlin screen can have one authoritative immutable `StateFlow` and still
update only the UI regions whose data changed. Use a selector for each render
region and compare the selected value with its previous value before rendering.
The controller owns state and input handling; the scene owns node references and
rendering. This works with MVI-style unidirectional data flow:

**Input event → controller state update → selectors → affected render callbacks.**

Multiple subscriptions to one state do not create multiple sources of truth.
Navigation and other one-time effects remain separate from persistent screen state.
Here, rendering means the Kotlin callback that assigns node properties. Godot
continues to own drawing frames.

## Inventory example

Imagine a fishing screen with independently changing sections. These simplified
models show the structure; a real app can substitute its own domain types:

```kotlin
data class FishingState(val isCasting: Boolean = false)
data class InventoryState(val itemIds: List<Long> = emptyList())
data class ExperienceState(val points: Int = 0)

data class FishingScreenState(
    val fishing: FishingState = FishingState(),
    val inventory: InventoryState = InventoryState(),
    val experience: ExperienceState = ExperienceState(),
)
```

The controller owns one mutable source and exposes its read-only state:

```kotlin
private val mutableState = MutableStateFlow(FishingScreenState())
val state = mutableState.asStateFlow()

// Example controller update when fishing starts:
mutableState.update { current ->
    current.copy(fishing = current.fishing.copy(isCasting = true))
}
```

That update emits a new `FishingScreenState`. An inventory observer selects only
its inventory data:

```kotlin
activeScope.launch {
    controller.state
        .map { it.inventory }
        .distinctUntilChanged()
        .collect { inventory ->
            renderInventory(inventory) // Godot node updates happen only here.
        }
}
```

The selector runs when the root state emits. It returns the unchanged inventory.
`distinctUntilChanged()` sees that inventory equals the previously emitted value
and suppresses it. **The inventory render callback never runs, and no inventory
node properties are touched.** Experience can be observed the same way.

Kotlin data classes generate value equality using their primary-constructor
properties. A newly allocated `inventory.copy()` still compares equal if its
contents are unchanged. The default comparison is value equality (`==`), not
object identity (`===`). Apply `map` before `distinctUntilChanged`: filtering the
whole `StateFlow` does not narrow the observation to inventory.

See the official [data-class equality documentation](https://kotlinlang.org/docs/data-classes.html)
and [distinctUntilChanged reference](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/distinct-until-changed.html).

## Localized selectors in LocaleKt

For localized UI, use LocaleKt's selector overload instead of making
a separate derived `StateFlow` for every region:

```kotlin
composition.textBindings.bind(
    bindingScope = activeScope,
    state = controller.state,
    select = { it.inventory },
) { inventory ->
    renderInventoryText(inventory)
}
```

Its state-change filtering follows the same selector/equality idea as
`map(select).distinctUntilChanged()`. It also handles language invalidation:

- Render the initial selection, including a legitimately selected `null`.
- For state changes, render only when the selected value differs.
- For language changes, force a render using the latest selected value, even if
  the selection compares equal. An unchanged resource can resolve to different text.
- Cancel the binding when its scope or returned Job is cancelled. Owner shutdown
  disposes all bindings.

The coordinator keeps its comparison baseline in sync with language-forced renders.
It does not allocate another shared state flow for each binding. The existing
whole-state `bind(scope, state) { ... }` API remains available.

`SceneMain` starts one shared language observer. Use `GodotDispatchers.MainThread`
for UI scopes and initialize every referenced node before binding: the initial
render may run inline. Keep root scene replacement on `MainThreadDeferred`, and
use `val activeScope = nodeScope()` inside `_ready()` for automatic cancellation
on tree exit.

These are localized render bindings. Use ordinary selected flow collectors for
nonlocalized visuals. Keep phase-entry effects, timers, sound, navigation, and
frame-driven animation out of callbacks that language changes can rerun.

## Working template example

Open the counter from either welcome button. The normal route loads saved Room
values; “Open counter (5)” explicitly supplies all values and keeps changes local. The screen contains three independently
changing sections, with buttons to increment the counter, add an inventory item,
and gain experience.

The implementation lives in:

- [IncrementController](../feature/example/logic/src/main/kotlin/com/minutesock/template/feature/example/IncrementController.kt):
  one `IncrementState`, containing `count`, `inventory`, and `experience`.
- [SceneCounter](../app/src/main/kotlin/com/minutesock/template/godot/scene/SceneCounter.kt):
  separate selectors feeding the existing counter component and the inventory/experience labels.
- [Counter scene](../app/scene/scene_counter.tscn): persistent node layout.

The inventory update replaces only the changed immutable branch:

```kotlin
mutableState.update { current ->
    if (current.inventory.isFull) current else current.copy(
        inventory = current.inventory.copy(
            itemIds = current.inventory.itemIds + (current.inventory.itemIds.size + 1),
        ),
    )
}
```

The temporary-state capacity check belongs to the controller; persisted mutations also enforce it transactionally through the repository and DAO. Disabling the add button is a visual
reflection of that rule; sending the event directly still cannot exceed capacity.
The previous state's list remains unchanged.

The scene binds that branch directly:

```kotlin
composition.textBindings.bind(activeScope, controller.state, select = { it.inventory }) { inventory ->
    inventoryLabel.text = composition.strings.resolve(TextKeyRes.inventorySummary(
        used = StringArg.Number(inventory.itemIds.size),
        capacity = StringArg.Number(inventory.capacity),
    ))
    addItem.disabled = inventory.isFull
}
```

The other bindings select `it.count` and `it.experience`. Static localized captions
use the state-free overload, introduced in LocaleKt `5`:

```kotlin
composition.textBindings.bind(activeScope) {
    back.text = composition.strings.resolve(TextKeyRes.back())
    language.text = composition.strings.resolve(TextKeyRes.switchLanguage())
}
```

It renders initially and on language changes without observing controller state or
requiring a selector. Scope/Job cancellation unregisters it like any other binding.
`select = { Unit }` remains valid when using a state flow, but captions need no
state argument at all.

| Trigger | Counter render | Inventory render | Experience render | Static captions |
| --- | --- | --- | --- | --- |
| Initial binding | Yes | Yes | Yes | Yes |
| Increment counter | Yes | No | No | No |
| Add inventory item | No | Yes | No | No |
| Gain experience | No | No | Yes | No |
| Add item when full | No | No | No | No |
| Change language | Yes | Yes | Yes | Yes |

The JVM localization binding test counts callback invocations against the real
controller and published LocaleKt artifact. Controller unit tests cover inventory
capacity, navigation, and temporary-state initialization.

## Placement and granularity

Keep state models, business rules, and reusable selectors that derive screen meaning
in feature logic or an engine-independent presentation library. A selector can be a
property access, property reference, or pure function such as `FishingSelectors.controls`.
Scenes choose which selection feeds which nodes. Godot-specific layout and local
animation/overlay presentation stay in app.

Selectors are evaluated on root-state emissions, so keep them cheap and free of
side effects. Equality filtering avoids render callbacks; it does not automatically
avoid selector computation. Cache expensive derived calculations separately if needed.

A selector defines render-block granularity. Selecting a whole inventory means
one callback may update several inventory widgets. Select a smaller immutable
projection or individual field for finer updates. Inside a callback, component
render methods can still compare individual properties, as the counter panel does.
For dynamic inventory grids, retain nodes by stable item/slot IDs and create/free
only added/removed entries. This pattern does not rebuild a UI tree or perform a
virtual-DOM comparison.

Use immutable snapshots throughout. A `val` holding a `MutableList` is still mutable:
changing its contents in place can change the old snapshot too and defeat equality
filtering. Create new lists and nested data-class copies for changes. Equality-relevant
state belongs in primary-constructor properties; derive computed properties from them.

The default equality comparison is normally sufficient. The optional
`areEquivalent = { old, new -> ... }` parameter can define special equivalence rules.
It intentionally controls which changes the UI ignores; language refreshes always
render the latest selection regardless of this comparator.

`StateFlow` represents the latest snapshot and can conflate rapid updates. Use an
explicit effect/event stream for transient operations that must each be handled.
Independent source flows can still make sense for separately owned data or lifetimes;
selective rendering alone does not require splitting the authoritative screen state.

## Persistence and selector state

Persisted actions go through the feature-local repository on its injected IO
dispatcher. Room observation maps database models to immutable snapshots, which
update the same screen state used by the temporary route. Status is another
immutable screen field: loading/error UI binds it separately, preserving the
counter, inventory, and experience selectors. Events directly launch repository
operations once the screen is ready; Back navigates independently.
Data-layer tests verify saved values by closing and reopening a real Room database.
Controller unit tests verify that temporary actions never access the repository
and that reopening a temporary controller restores its navigation arguments.
