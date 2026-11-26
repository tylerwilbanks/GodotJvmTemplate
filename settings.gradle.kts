
plugins {
    // to automatically download the toolchain jdk if missing
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" // https://plugins.gradle.org/plugin/org.gradle.toolchains.foojay-resolver-convention
}

rootProject.name = "godot-jvm-template"

dependencyResolutionManagement {
    repositories { mavenCentral() }
}

include(":app", ":library:domain", ":library:nav", ":library:localization")

include(":feature:example:logic")
