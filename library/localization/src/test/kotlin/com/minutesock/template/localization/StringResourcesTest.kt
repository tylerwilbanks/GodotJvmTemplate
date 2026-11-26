package com.minutesock.template.localization

import kotlin.test.Test
import kotlin.test.assertEquals

class StringResourcesTest {
    @Test
    fun selectedLanguageAndMissingTranslationsUseEnglishFallback() {
        val resources = StringResources(mapOf(
            "en" to EnglishCatalog.value,
            "es" to LanguageCatalog(
                text = mapOf(TextKey.Back to "Atrás"),
                plurals = emptyMap(),
                pluralCategory = EnglishCatalog.value.pluralCategory,
            ),
        ))
        resources.setLanguage("ES")
        assertEquals("es", resources.language.value)
        assertEquals("Atrás", resources.resolve(StringRes(TextKey.Back)))
        assertEquals("Godot JVM Template", resources.resolve(StringRes(TextKey.AppName)))
        assertEquals("2 items", resources.plural(PluralKey.ItemCount, 2))
        resources.setLanguage("unknown")
        assertEquals("Back", resources.text(TextKey.Back))
    }

    @Test
    fun spanishUsesItsOwnCatalogAndPluralForms() {
        val resources = StringResources()
        resources.setLanguage("es")
        assertEquals("Volver", resources.text(TextKey.Back))
        assertEquals("1 elemento", resources.plural(PluralKey.ItemCount, 1))
        assertEquals("2 elementos", resources.plural(PluralKey.ItemCount, 2))
    }

    @Test
    fun formatsNestedResourcesAndUsesPluralRules() {
        val resources = StringResources(mapOf("en" to EnglishCatalog.value.copy(
            text = EnglishCatalog.value.text + (TextKey.AppName to "{label}: {count}"),
        )))
        assertEquals("Back: 3", resources.resolve(StringRes(TextKey.AppName, mapOf(
            "label" to StringArg.Resource(StringRes(TextKey.Back)),
            "count" to StringArg.Number(3),
        ))))
        assertEquals("1 item", resources.plural(PluralKey.ItemCount, 1))
        assertEquals("0 items", resources.plural(PluralKey.ItemCount, 0))
    }
}
