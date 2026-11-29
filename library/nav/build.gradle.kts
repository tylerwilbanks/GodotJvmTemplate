plugins {
    alias(libs.plugins.kotlin.jvm)
    `java-library`
}
kotlin { jvmToolchain(libs.versions.jdk.get().toInt()) }
dependencies {
    api(libs.navkt)
    testImplementation(kotlin("test-junit"))
}
