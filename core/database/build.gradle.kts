plugins {
    alias(libs.plugins.packinglist.android.library)
    alias(libs.plugins.packinglist.android.room)
    alias(libs.plugins.packinglist.hilt)
}

android {
    namespace = "com.packinglist.core.database"
}

dependencies {
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}

// The migration tests run under Robolectric and read the exported schemas as assets.
android.sourceSets.getByName("test").assets.srcDir("$projectDir/schemas")
