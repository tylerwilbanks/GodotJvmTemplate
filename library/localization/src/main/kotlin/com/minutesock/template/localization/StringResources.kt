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
    OpenCounter("Open counter"),
    OpenPrefilledCounter("Open counter with {count} items"),
    Increment("Add item"),
    SwitchLanguage("Español"),
    AddInventoryItem("Add inventory item"),
    GainExperience("Gain 10 experience"),
    InventorySummary("Inventory: {used}/{capacity} slots"),
    ExperienceSummary("Experience: {points}"),
}

enum class PluralKey(override val forms: Map<PluralCategory, String>) : PluralTemplate {
    ItemCount(mapOf(PluralCategory.One to "{count} item", PluralCategory.Other to "{count} items")),
}

val spanishCatalog = languageCatalog(
    Language.Spanish,
    templates = TextKey.entries,
    pluralTemplates = PluralKey.entries,
) {
    TextKey.AppName("Plantilla Godot JVM")
    TextKey.Back("Volver")
    TextKey.OpenPrefilledCounter("Abrir contador con {count} elementos")
    TextKey.Welcome("Bienvenido")
    TextKey.OpenCounter("Abrir contador")
    TextKey.Increment("Añadir elemento")
    TextKey.SwitchLanguage("English")
    TextKey.AddInventoryItem("Añadir objeto al inventario")
    TextKey.GainExperience("Ganar 10 de experiencia")
    TextKey.InventorySummary("Inventario: {used}/{capacity} espacios")
    TextKey.ExperienceSummary("Experiencia: {points}")

    PluralKey.ItemCount {
        one("{count} elemento")
        other("{count} elementos")
    }
}

fun createStringResources(): StringResources = StringResources(
    fallbackLanguage = Language.English,
    catalogs = listOf(spanishCatalog),
)
