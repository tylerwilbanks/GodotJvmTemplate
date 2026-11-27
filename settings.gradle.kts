
plugins {
    // to automatically download the toolchain jdk if missing
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" // https://plugins.gradle.org/plugin/org.gradle.toolchains.foojay-resolver-convention
}

rootProject.name = "GodotJvmTemplate"

dependencyResolutionManagement {
    repositories {
        mavenLocal {
            content {
                includeModule("com.minutesock", "kotlin-nav")
                includeModule("com.minutesock", "kotlin-nav-jvm")
            }
        }
        mavenCentral()
    }
}

include(":app", ":library:domain", ":library:nav", ":library:localization")

include(":feature:example:logic")
