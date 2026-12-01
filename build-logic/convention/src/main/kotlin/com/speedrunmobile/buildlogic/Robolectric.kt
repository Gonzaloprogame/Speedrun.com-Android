package com.speedrunmobile.buildlogic

import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.withType

/** Android runtime used by Robolectric tests annotated with @Config(sdk = [34]). */
const val ROBOLECTRIC_ANDROID_ALL = "org.robolectric:android-all-instrumented:14-robolectric-10818077-i7"

/**
 * Robolectric normally downloads its Android runtime at test time with its own HTTP client, which
 * ignores Gradle's repositories and proxy. We resolve the jar through Gradle instead (cached once
 * for all modules) and run Robolectric offline, pointing it at the Gradle cache directory.
 */
internal fun Project.configureRobolectricOffline() {
    val runtime = configurations.create("robolectricRuntime") { isTransitive = false }
    dependencies.add(runtime.name, ROBOLECTRIC_ANDROID_ALL)
    tasks.withType<Test>().configureEach {
        inputs.files(runtime).withPropertyName("robolectricRuntime").optional()
        systemProperty("robolectric.offline", "true")
        // Lets Compose captureToImage() use PixelCopy for screenshot tests in NATIVE graphics mode.
        systemProperty("robolectric.pixelCopyRenderMode", "hardware")
        maxHeapSize = "2g"
        doFirst {
            systemProperty("robolectric.dependency.dir", runtime.singleFile.parentFile.absolutePath)
        }
    }
}
