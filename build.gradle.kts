plugins {
    alias(libs.plugins.kotlin.jvm) apply false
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
                check(!module.plugins.hasPlugin("com.utopia-rise.godot-jvm")) { "Godot plugin in ${module.path}" }
                module.configurations.findByName("runtimeClasspath")?.resolvedConfiguration?.resolvedArtifacts?.forEach { artifact ->
                    check(!(artifact.moduleVersion.id.group == "org.godotengine" || artifact.moduleVersion.id.group.startsWith("com.utopia-rise"))) {
                        "Godot dependency in ${module.path}: ${artifact.moduleVersion.id}"
                    }
                }
                module.fileTree("src") { include("**/*.kt") }.forEach { source ->
                    check(!Regex("""(?m)^\s*import\s+godot[.]""").containsMatchIn(source.readText())) {
                        "Godot import in $source"
                    }
                }
            }
        }
    }
}
