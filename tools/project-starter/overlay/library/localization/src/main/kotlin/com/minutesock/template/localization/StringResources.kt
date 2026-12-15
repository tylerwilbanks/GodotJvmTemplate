package com.minutesock.template.localization

import com.minutesock.localekt.Language
import com.minutesock.localekt.TextRes
import com.minutesock.localekt.TextTemplate
import com.minutesock.localekt.StringResources
import com.minutesock.localekt.languageCatalog

@TextRes
enum class TextKey(override val template: String) : TextTemplate {
    AppName("GodotJvmTemplate"),
    Play("Play"),
    Settings("Settings"),
    Quit("Quit"),
    Back("Back"),
    GamePlaceholder("Your game starts here."),
    SwitchLanguage("Español"),
    SfxVolume("Sound volume: {percent}%"),
    LoadingSettings("Loading settings…"),
    SettingsFailure("Could not load or save settings. Try your change again."),
    Retry("Retry"),
}

val spanishCatalog = languageCatalog(Language.Spanish, templates = TextKey.entries) {
    TextKey.AppName.useFallback()
    TextKey.Play("Jugar")
    TextKey.Settings("Ajustes")
    TextKey.Quit("Salir")
    TextKey.Back("Volver")
    TextKey.GamePlaceholder("Tu juego comienza aquí.")
    TextKey.SwitchLanguage("English")
    TextKey.SfxVolume("Volumen del sonido: {percent}%")
    TextKey.LoadingSettings("Cargando ajustes…")
    TextKey.SettingsFailure("No se pudieron cargar o guardar los ajustes. Intenta el cambio de nuevo.")
    TextKey.Retry("Reintentar")
}

fun createStringResources(): StringResources = StringResources(
    fallbackLanguage = Language.English,
    catalogs = listOf(spanishCatalog),
)
