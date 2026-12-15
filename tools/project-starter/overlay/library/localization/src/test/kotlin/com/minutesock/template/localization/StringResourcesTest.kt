package com.minutesock.template.localization

import com.minutesock.localekt.Language
import com.minutesock.localekt.StringArg
import kotlin.test.*

class StringResourcesTest {
    @Test
    fun menuAndSettingsResolveInBothLanguagesAndBrandNameStaysTheSame() {
        val strings = createStringResources()
        assertEquals("GodotJvmTemplate", strings.resolve(TextKeyRes.appName()))
        assertEquals("Play", strings.resolve(TextKeyRes.play()))
        strings.setLanguage(Language.Spanish)
        assertEquals("GodotJvmTemplate", strings.resolve(TextKeyRes.appName()))
        assertEquals("Jugar", strings.resolve(TextKeyRes.play()))
        assertEquals("Volumen del sonido: 0%", strings.resolve(TextKeyRes.sfxVolume(percent = StringArg.Number(0))))
    }
}
