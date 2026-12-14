plugins {
    alias(libs.plugins.pelipack.android.compose)
    alias(libs.plugins.pelipack.hilt)
}

android {
    namespace = "com.revolutiontech.pelipack.core.ui"
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:designsystem"))
    implementation(libs.kotlinx.coroutines.core)

    testImplementation(libs.androidx.test.core)
}
