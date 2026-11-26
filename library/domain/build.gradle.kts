plugins { alias(libs.plugins.kotlin.jvm) }

kotlin { jvmToolchain(libs.versions.jdk.get().toInt()) }

dependencies {
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(kotlin("test-junit"))
}
