package com.minutesock.template.localization

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TextKey { AppName, Back, Welcome, OpenCounter, OpenPrefilledCounter, Increment, SwitchLanguage }

data class StringRes(val key: TextKey, val arguments: Map<String, StringArg> = emptyMap())

sealed interface StringArg {
    data class Resource(val value: StringRes) : StringArg
    data class Number(val value: Int) : StringArg
    data class Literal(val value: String) : StringArg
}

enum class PluralKey { ItemCount }
enum class PluralCategory { Zero, One, Two, Few, Many, Other }

data class LanguageCatalog(
    val text: Map<TextKey, String>,
    val plurals: Map<PluralKey, Map<PluralCategory, String>>,
    val pluralCategory: (Int) -> PluralCategory,
)

object EnglishCatalog {
    val value = LanguageCatalog(
        text = mapOf(
            TextKey.AppName to "GodotJvmTemplate", TextKey.Back to "Back",
            TextKey.OpenPrefilledCounter to "Open prefilled counter",
            TextKey.Welcome to "Welcome", TextKey.OpenCounter to "Open counter",
            TextKey.Increment to "Add item", TextKey.SwitchLanguage to "Español",
        ),
        plurals = mapOf(
            PluralKey.ItemCount to mapOf(
                PluralCategory.One to "{count} item",
                PluralCategory.Other to "{count} items",
            ),
        ),
        pluralCategory = { if (it == 1) PluralCategory.One else PluralCategory.Other },
    )
}

object SpanishCatalog {
    val value = LanguageCatalog(
        text = mapOf(
            TextKey.AppName to "Plantilla Godot JVM", TextKey.Back to "Volver",
            TextKey.OpenPrefilledCounter to "Abrir contador con 5 elementos",
            TextKey.Welcome to "Bienvenido", TextKey.OpenCounter to "Abrir contador",
            TextKey.Increment to "Añadir elemento", TextKey.SwitchLanguage to "English",
        ),
        plurals = mapOf(PluralKey.ItemCount to mapOf(
            PluralCategory.One to "{count} elemento",
            PluralCategory.Other to "{count} elementos",
        )),
        pluralCategory = { if (it == 1) PluralCategory.One else PluralCategory.Other },
    )
}

class StringResources(
    private val catalogs: Map<String, LanguageCatalog> = mapOf("en" to EnglishCatalog.value, "es" to SpanishCatalog.value),
) {
    private val mutableLanguage = MutableStateFlow("en")
    val language = mutableLanguage.asStateFlow()

    fun setLanguage(tag: String) {
        mutableLanguage.value = tag.lowercase()
    }

    fun text(key: TextKey, arguments: Map<String, Any> = emptyMap(), languageTag: String = language.value): String {
        val template = catalog(languageTag).text[key] ?: english().text.getValue(key)
        return format(template, arguments)
    }

    fun resolve(resource: StringRes, languageTag: String = language.value): String = text(
        resource.key,
        resource.arguments.mapValues { (_, argument) ->
            when (argument) {
                is StringArg.Resource -> resolve(argument.value, languageTag)
                is StringArg.Number -> argument.value
                is StringArg.Literal -> argument.value
            }
        },
        languageTag,
    )

    fun plural(key: PluralKey, count: Int, arguments: Map<String, Any> = emptyMap(), languageTag: String = language.value): String {
        val catalog = catalog(languageTag)
        val forms = catalog.plurals[key]
        val template = if (forms == null) {
            english().plurals.getValue(key).let { it[english().pluralCategory(count)] ?: it.getValue(PluralCategory.Other) }
        } else {
            forms[catalog.pluralCategory(count)] ?: forms[PluralCategory.Other]
                ?: error("Missing plural form for $key")
        }
        return format(template, arguments + ("count" to count))
    }

    private fun catalog(tag: String): LanguageCatalog = catalogs[tag.lowercase()] ?: english()
    private fun english(): LanguageCatalog = catalogs.getValue("en")

    private fun format(template: String, arguments: Map<String, Any>): String = PLACEHOLDER.replace(template) { match ->
        arguments[match.groupValues[1]]?.toString() ?: error("Missing string argument: ${match.groupValues[1]}")
    }

    companion object {
        private val PLACEHOLDER = Regex("\\{([A-Za-z][A-Za-z0-9_]*)}")
    }
}
