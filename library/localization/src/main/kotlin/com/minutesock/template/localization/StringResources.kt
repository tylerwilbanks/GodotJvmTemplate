package com.minutesock.template.localization

import com.minutesock.localekt.Language
import com.minutesock.localekt.TextRes
import com.minutesock.localekt.languageCatalog
import com.minutesock.localekt.PluralCategory
import com.minutesock.localekt.PluralTemplate
import com.minutesock.localekt.StringResources
import com.minutesock.localekt.TextTemplate

/** Defaults belong to this project's fallback language: English. */
@TextRes
enum class TextKey(override val template: String) : TextTemplate {
    AppName("GodotJvmTemplate"),
    Back("Back"),
    Welcome("Welcome"),
    OpenCounter("Open counter (Persist)"),
    OpenPrefilledCounter("Open counter ({count}) (Non-Persist)"),
    Increment("Increment counter"),
    CounterValue("Counter: {count}"),
    LoadingCounter("Loading saved counter…"),
    CounterFailure("Could not load or save counter data."),
    SwitchLanguage("Español"),
    AddInventoryItem("Add inventory item"),
    GainExperience("Gain 10 experience"),
    InventorySummary("Inventory: {used}/{capacity} slots"),
    ExperienceSummary("Experience: {points}"),
}

enum class PluralKey(override val forms: Map<PluralCategory, String>) : PluralTemplate {
    InventoryItemCount(mapOf(PluralCategory.One to "{count} inventory item", PluralCategory.Other to "{count} inventory items")),
}

val spanishCatalog = languageCatalog(
    Language.Spanish,
    templates = TextKey.entries,
    pluralTemplates = PluralKey.entries,
) {
    TextKey.AppName("Plantilla Godot JVM")
    TextKey.Back("Volver")
    TextKey.OpenPrefilledCounter("Abrir contador ({count}) (No Persistente)")
    TextKey.Welcome("Bienvenido")
    TextKey.OpenCounter("Abrir contador (Persist)")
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

fun createStringResources(): StringResources = StringResources(
    fallbackLanguage = Language.English,
    catalogs = listOf(spanishCatalog),
)
