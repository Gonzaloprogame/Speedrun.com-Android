plugins {
    alias(libs.plugins.speedrun.android.library)
    alias(libs.plugins.speedrun.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.core.domain)
    implementation(projects.core.common)
    implementation(projects.core.network)
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(projects.core.testing)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.retrofit.kotlinx.serialization)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}


// Live API integration tests hit https://www.speedrun.com/api/v1 and are opt-in:
//   ./gradlew :core:data:testDebugUnitTest -PliveApi=true
tasks.withType<Test>().configureEach {
    systemProperty("liveApi", (project.findProperty("liveApi") ?: "false").toString())
}
