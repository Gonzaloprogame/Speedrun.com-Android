plugins {
    alias(libs.plugins.speedrun.android.library.compose)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
}
