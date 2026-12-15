import godot.gradle.GodotLanguage
import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.godot.jvm)
}

godot {
    isGodotCoroutinesEnabled.set(true)
    languages.set(setOf(GodotLanguage.KOTLIN))

    val localProperties = Properties().apply {
        rootProject.file("local.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
    }
    val sdkDirectory = listOfNotNull(
        localProperties.getProperty("sdk.dir"),
        System.getenv("ANDROID_HOME"),
        System.getenv("ANDROID_SDK_ROOT"),
        "${System.getProperty("user.home")}/Android/Sdk",
    ).map(::File).firstOrNull { it.isDirectory }
    sdkDirectory?.let { sdk ->
        sdk.resolve("platforms").listFiles()
            ?.filter { it.resolve("android.jar").isFile }
            ?.maxByOrNull { it.name.removePrefix("android-").toIntOrNull() ?: -1 }
            ?.let { android.compileSdkDirectory.set(it.absolutePath) }
        sdk.resolve("build-tools").listFiles()
            ?.filter { it.resolve("d8").isFile }
            ?.maxByOrNull { it.name }
            ?.let { android.d8ToolPath.set(it.resolve("d8").absolutePath) }
    }
}

dependencies {
    implementation(project(":library:data:local"))
    implementation(project(":library:domain"))
    implementation(project(":library:nav"))
    implementation(project(":library:localization"))
}

dependencies {
    implementation(project(":feature:main-menu:logic"))
    implementation(project(":feature:settings:logic"))
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.matching { it.name == "buildAndroid" }.configureEach {
    dependsOn(rootProject.tasks.named("stageRoomBridge"))
}
tasks.matching { it.name == "registrarGenerationIndexExistingRegistrationFiles" }.configureEach {
    mustRunAfter(rootProject.tasks.named("stageRoomBridge"))
}
