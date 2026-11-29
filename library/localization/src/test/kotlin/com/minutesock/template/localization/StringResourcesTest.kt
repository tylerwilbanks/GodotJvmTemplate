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
        assertEquals("1 item", strings.plural(PluralKey.ItemCount, 1))
        assertEquals("2 items", strings.plural(PluralKey.ItemCount, 2))
        strings.setLanguage(Language.Spanish)
        assertEquals("Volver", strings.resolve(TextKeyRes.back()))
        assertEquals("Plantilla Godot JVM", strings.resolve(TextKeyRes.appName()))
        assertEquals("1 elemento", strings.plural(PluralKey.ItemCount, 1))
        assertEquals("2 elementos", strings.plural(PluralKey.ItemCount, 2))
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
