plugins {
    alias(libs.plugins.speedrun.android.library)
    alias(libs.plugins.speedrun.android.hilt)
}

dependencies {
    api(projects.core.model)
    implementation(projects.core.common)
    api(libs.androidx.datastore.preferences)
}
