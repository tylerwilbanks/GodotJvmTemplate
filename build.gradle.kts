plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room) apply false
    alias(libs.plugins.godot.jvm) apply false
}

// Keep this check in CI as new modules are added.
tasks.register("verifyArchitecture") {
    group = "verification"
    doLast {
        subprojects.filter { it.buildFile.exists() }.forEach { module ->
            val isApp = module.path == ":app"
            module.configurations.forEach { configuration ->
                configuration.dependencies.withType<org.gradle.api.artifacts.ProjectDependency>().forEach { dependency ->
                    val target = dependency.path
                    if (module.path.startsWith(":library:")) {
                        check(target.startsWith(":library:")) { "${module.path} cannot depend on $target" }
                    }
                    if (module.path.startsWith(":feature:")) {
                        check(target.startsWith(":library:")) {
                            "${module.path} cannot depend on $target"
                        }
                    }
                }
            }
            if (module.path.startsWith(":feature:")) {
                module.configurations.findByName("runtimeClasspath")?.incoming?.resolutionResult?.allComponents?.forEach { component ->
                    val id = component.id
                    if (id is org.gradle.api.artifacts.component.ProjectComponentIdentifier) {
                        check(!id.projectPath.startsWith(":feature:") || id.projectPath == module.path) {
                            "${module.path} cannot transitively depend on ${id.projectPath}"
                        }
                    }
                }
            }
            if (!isApp) {
                val isRoomBridge = module.path == ":android:room-bridge"
                check(!module.plugins.hasPlugin("com.utopia-rise.godot-jvm")) { "Godot plugin in ${module.path}" }
                module.configurations.findByName("runtimeClasspath")?.resolvedConfiguration?.resolvedArtifacts?.forEach { artifact ->
                    val group = artifact.moduleVersion.id.group
                    val isGodot = group == "org.godotengine" || group.startsWith("com.utopia-rise")
                    check(!isGodot || (isRoomBridge && group == "org.godotengine")) {
                        "Godot dependency in ${module.path}: ${artifact.moduleVersion.id}"
                    }
                }
                module.fileTree("src") { include("**/*.kt") }.forEach { source ->
                    source.readLines().filter { it.trimStart().startsWith("import ") }.forEach { line ->
                        val imported = line.trim().removePrefix("import ")
                        check(!imported.startsWith("godot.") &&
                            (!imported.startsWith("org.godotengine.") || isRoomBridge)) {
                            "Godot import in $source"
                        }
                    }
                }
            }
        }
    }
}

val stageRoomBridge by tasks.registering(Copy::class) {
    group = "build"
    description = "Stage the Room SQLite Android bridge and its matching native dependency."
    val sqliteAndroid = libs.sqlite.bundled.android.get()
    val sqliteCoordinate = "${sqliteAndroid.group}:${sqliteAndroid.name}:${sqliteAndroid.versionConstraint.requiredVersion}"
    val dependencyFile = file("app/addons/room_sqlite/android_dependency.txt")
    dependsOn(":android:room-bridge:assembleDebug")
    from("android/room-bridge/build/outputs/aar/room-bridge-debug.aar")
    into("app/addons/room_sqlite")
    inputs.property("sqliteAndroidDependency", sqliteCoordinate)
    outputs.file(dependencyFile)
    doLast { dependencyFile.writeText("$sqliteCoordinate\n") }
}
