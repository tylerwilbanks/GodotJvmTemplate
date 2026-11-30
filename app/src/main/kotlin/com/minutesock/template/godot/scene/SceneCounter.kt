package com.minutesock.template.godot.scene

import com.minutesock.localekt.Language
import com.minutesock.localekt.StringArg
import com.minutesock.template.godot.*
import com.minutesock.template.nav.CounterArgs
import com.minutesock.template.nav.NavDest
import com.minutesock.navkt.NavArg
import com.minutesock.template.godot.scene.component.SceneComponentCounterPanel
import com.minutesock.template.feature.example.*
import com.minutesock.template.localization.*
import godot.annotation.Script
import godot.api.Button
import godot.api.Control
import godot.api.Label
import godot.coroutines.GodotDispatchers
import godot.extension.connectLambda
import godot.extension.getNodeAs
import kotlinx.coroutines.*

@Script
class SceneCounter : Control(), AppScreen {
    override lateinit var composition: AppComposition
    override lateinit var destination: NavDest
    override lateinit var navArgs: NavArg
    private var scope: CoroutineScope? = null

    override fun _ready() {
        val counterPanel = requireNotNull(getNodeAs<SceneComponentCounterPanel>("center/column/counter_panel"))
        val back = requireNotNull(getNodeAs<Button>("center/column/back"))
        val language = requireNotNull(getNodeAs<Button>("center/column/language"))
        val inventoryLabel = requireNotNull(getNodeAs<Label>("center/column/inventory_label"))
        val addItem = requireNotNull(getNodeAs<Button>("center/column/add_item"))
        val experienceLabel = requireNotNull(getNodeAs<Label>("center/column/experience_label"))
        val gainExperience = requireNotNull(getNodeAs<Button>("center/column/gain_experience"))
        val activeScope = CoroutineScope(SupervisorJob() + GodotDispatchers.MainThread)
        scope = activeScope
        val controller = composition.createExampleController(activeScope, navArgs as CounterArgs)
        counterPanel.onIncrement = { controller.onEvent(IncrementEvent.Increment) }
        back.pressed.connectLambda { controller.onEvent(IncrementEvent.Back) }
        addItem.pressed.connectLambda { controller.onEvent(IncrementEvent.AddInventoryItem) }
        gainExperience.pressed.connectLambda { controller.onEvent(IncrementEvent.GainExperience) }
        language.pressed.connectLambda {
            composition.strings.setLanguage(if (composition.strings.language.value == Language.English) Language.Spanish else Language.English)
        }
        // Every binding observes the same StateFlow. Equality of each selection gates its render.
        composition.textBindings.bind(activeScope, controller.state, select = { it.count }) { count ->
            counterPanel.render(
                countText = composition.strings.plural(PluralKey.ItemCount, count),
                incrementText = composition.strings.resolve(TextKeyRes.increment()),
            )
        }
        composition.textBindings.bind(activeScope, controller.state, select = { it.inventory }) { inventory ->
            inventoryLabel.text = composition.strings.resolve(
                TextKeyRes.inventorySummary(
                    used = StringArg.Number(inventory.itemIds.size),
                    capacity = StringArg.Number(inventory.capacity),
                )
            )
            addItem.disabled = inventory.isFull
        }
        composition.textBindings.bind(activeScope, controller.state, select = { it.experience }) { experience ->
            experienceLabel.text =
                composition.strings.resolve(TextKeyRes.experienceSummary(points = StringArg.Number(experience.points)))
        }
        // Static localized captions render initially and on language changes, without state-driven work.
        composition.textBindings.bind(activeScope) {
            back.text = composition.strings.resolve(TextKeyRes.back())
            language.text = composition.strings.resolve(TextKeyRes.switchLanguage())
            addItem.text = composition.strings.resolve(TextKeyRes.addInventoryItem())
            gainExperience.text = composition.strings.resolve(TextKeyRes.gainExperience())
        }
    }

    override fun _exitTree() {
        scope?.cancel()
        scope = null
    }
}
