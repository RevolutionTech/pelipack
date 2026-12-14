plugins {
    alias(libs.plugins.pelipack.android.library)
    alias(libs.plugins.pelipack.android.room)
    alias(libs.plugins.pelipack.hilt)
}

android {
    namespace = "com.revolutiontech.pelipack.core.database"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}

// The migration tests run under Robolectric and read the exported schemas as assets.
android.sourceSets.getByName("test").assets.srcDir("$projectDir/schemas")
