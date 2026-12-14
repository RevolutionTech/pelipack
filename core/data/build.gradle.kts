plugins {
    alias(libs.plugins.packinglist.android.library)
    alias(libs.plugins.packinglist.hilt)
}

android {
    namespace = "com.packinglist.core.data"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:database"))
    implementation(libs.androidx.room.runtime)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(project(":core:testing"))
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
