plugins { alias(libs.plugins.kotlin.jvm) }
kotlin { jvmToolchain(libs.versions.jdk.get().toInt()) }
dependencies {
    implementation(project(":library:data:local"))
    implementation(project(":library:nav"))
    implementation(project(":library:domain"))
    implementation(project(":library:localization"))
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(kotlin("test-junit"))
    testImplementation(libs.kotlinx.coroutines.test)
}
