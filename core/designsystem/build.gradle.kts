plugins {
    alias(libs.plugins.pelipack.android.compose)
}

android {
    namespace = "com.revolutiontech.pelipack.core.designsystem"
}

dependencies {
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.material.icons.extended)
    api(libs.androidx.compose.ui)
    implementation(libs.reorderable)
}
