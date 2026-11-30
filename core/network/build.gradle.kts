plugins {
    alias(libs.plugins.speedrun.android.library)
    alias(libs.plugins.speedrun.android.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    buildFeatures { buildConfig = true }
    defaultConfig {
        buildConfigField("String", "API_BASE_URL", "\"https://www.speedrun.com/api/v1/\"")
        buildConfigField("String", "USER_AGENT", "\"SpeedrunMobile/1.0 (Android)\"")
    }
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    api(libs.retrofit)
    api(libs.okhttp)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.okhttp.mockwebserver)
}
