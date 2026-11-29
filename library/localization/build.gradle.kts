plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.localekt)
    `java-library`
}

kotlin { jvmToolchain(libs.versions.jdk.get().toInt()) }

dependencies {
    api(libs.localekt)
    testImplementation(kotlin("test-junit"))
}
