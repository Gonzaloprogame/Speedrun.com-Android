plugins {
    alias(libs.plugins.speedrun.android.library)
    alias(libs.plugins.speedrun.android.hilt)
    alias(libs.plugins.speedrun.android.room)
}

dependencies {
    implementation(projects.core.common)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
}

dependencies {
    // Repositories use withTransaction and the RoomDatabase supertype.
    api(libs.androidx.room.runtime)
    api(libs.androidx.room.ktx)
}
