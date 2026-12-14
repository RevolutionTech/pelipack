plugins {
    alias(libs.plugins.pelipack.android.library)
    alias(libs.plugins.pelipack.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.revolutiontech.pelipack.core.data"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:database"))
    implementation(libs.androidx.room.runtime)
    implementation(libs.kotlinx.coroutines.android)
    // The export file format (product spec §4.8); already used by type-safe navigation.
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
