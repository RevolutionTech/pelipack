plugins {
    alias(libs.plugins.packinglist.android.library)
}

android {
    namespace = "com.packinglist.core.testing"
}

dependencies {
    api(project(":core:data"))
    api(project(":core:model"))
    api(libs.junit4)
    api(libs.kotlinx.coroutines.test)
}
