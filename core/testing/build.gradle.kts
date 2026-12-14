plugins {
    alias(libs.plugins.pelipack.android.library)
}

android {
    namespace = "com.revolutiontech.pelipack.core.testing"
}

dependencies {
    api(project(":core:data"))
    api(project(":core:model"))
    api(libs.junit4)
    api(libs.kotlinx.coroutines.test)
}
