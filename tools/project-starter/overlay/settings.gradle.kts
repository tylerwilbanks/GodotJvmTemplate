pluginManagement {
    repositories {
        mavenLocal {
            content {
                includeModule("com.minutesock", "localekt-gradle-plugin")
                includeModule("com.minutesock.localekt", "com.minutesock.localekt.gradle.plugin")
            }
        }
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

plugins {
    // to automatically download the toolchain jdk if missing
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" // https://plugins.gradle.org/plugin/org.gradle.toolchains.foojay-resolver-convention
}

rootProject.name = "GodotJvmTemplate"

dependencyResolutionManagement {
    repositories {
        mavenLocal {
            content {
                includeModule("com.minutesock", "navkt")
                includeModule("com.minutesock", "navkt-jvm")
                includeModule("com.minutesock", "localekt")
                includeModule("com.minutesock", "localekt-jvm")
            }
        }
        google()
        mavenCentral()
    }
}

include(":app", ":library:domain", ":library:nav", ":library:localization")

include(":feature:main-menu:logic", ":feature:settings:logic")

include(":library:data:local", ":android:room-bridge")
