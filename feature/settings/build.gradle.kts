plugins {
    alias(libs.plugins.packinglist.android.feature)
}

android {
    namespace = "com.packinglist.feature.settings"
}

dependencies {
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
