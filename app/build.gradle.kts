import godot.gradle.GodotLanguage

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.godot.jvm)
}

godot {
    isGodotCoroutinesEnabled.set(true)
    languages.set(setOf(GodotLanguage.KOTLIN))
}

dependencies {
    implementation(project(":library:domain"))
    implementation(project(":library:nav"))
    implementation(project(":library:localization"))
}

dependencies {
    implementation(project(":feature:example:logic"))
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.kotlinx.coroutines.test)
}
