package com.minutesock.template.localization

import com.minutesock.localekt.Language
import kotlin.test.Test
import kotlin.test.assertEquals

class StringResourcesTest {
    @Test
    fun projectDefaultsAndSpanishCatalogResolveThroughLocaleKt() {
        val strings = createStringResources()
        assertEquals(Language.English, strings.language.value)
        assertEquals("GodotJvmTemplate", strings.resolve(TextKeyRes.appName()))
        assertEquals("1 inventory item", strings.plural(PluralKey.InventoryItemCount, 1))
        assertEquals("2 inventory items", strings.plural(PluralKey.InventoryItemCount, 2))
        strings.setLanguage(Language.Spanish)
        assertEquals("Volver", strings.resolve(TextKeyRes.back()))
        assertEquals("Plantilla Godot JVM", strings.resolve(TextKeyRes.appName()))
        assertEquals("1 objeto de inventario", strings.plural(PluralKey.InventoryItemCount, 1))
        assertEquals("2 objetos de inventario", strings.plural(PluralKey.InventoryItemCount, 2))
        assertEquals("English", strings.resolve(TextKeyRes.switchLanguage()))
    }

    @Test
    fun unsupportedLanguageUsesProjectFallback() {
        val strings = createStringResources()
        strings.setLanguage(Language.Spanish)
        strings.setLanguage(Language.French)
        assertEquals(Language.English, strings.language.value)
        assertEquals("Back", strings.resolve(TextKeyRes.back()))
        assertEquals("Español", strings.resolve(TextKeyRes.switchLanguage()))
    }
}
