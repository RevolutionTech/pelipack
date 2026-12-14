plugins {
    alias(libs.plugins.packinglist.android.compose)
    alias(libs.plugins.packinglist.hilt)
}

android {
    namespace = "com.packinglist.core.ui"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.androidx.test.core)
}
