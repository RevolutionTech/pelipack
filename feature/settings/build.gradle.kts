plugins {
    alias(libs.plugins.pelipack.android.feature)
}

android {
    namespace = "com.revolutiontech.pelipack.feature.settings"
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
