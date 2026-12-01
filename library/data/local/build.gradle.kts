plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}
kotlin { jvmToolchain(libs.versions.jdk.get().toInt()) }
dependencies {
    api(libs.room.runtime)
    implementation(libs.sqlite.bundled)
    implementation(libs.kotlinx.coroutines.core)
    ksp(libs.room.compiler)
}
room { schemaDirectory("$projectDir/schemas") }
