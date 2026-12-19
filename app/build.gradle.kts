import java.util.Properties

plugins {
    alias(libs.plugins.pelipack.android.application)
    alias(libs.plugins.pelipack.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.revolutiontech.pelipack"

    defaultConfig {
        applicationId = "com.revolutiontech.pelipack"
        versionCode = 11
        versionName = "0.8.0"
        testInstrumentationRunner = "com.revolutiontech.pelipack.HiltTestRunner"
    }

    // The release config holds the upload key. Google Play re-signs the app with its own app signing key,
    // so this key only proves that an upload comes from us (ADR-0011). It comes from keystore.properties
    // (gitignored) or environment variables, never from committed files. Without a key, release stays unsigned.
    val keystoreProperties = Properties().apply {
        rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
    }
    fun signingValue(property: String, environmentVariable: String): String? =
        keystoreProperties.getProperty(property) ?: providers.environmentVariable(environmentVariable).orNull
    val releaseStoreFile = signingValue("storeFile", "PELIPACK_KEYSTORE")?.let { rootProject.file(it) }
    signingConfigs {
        if (releaseStoreFile != null) {
            create("release") {
                storeFile = releaseStoreFile
                storePassword = signingValue("storePassword", "PELIPACK_KEYSTORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "PELIPACK_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "PELIPACK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // BuildConfig.VERSION_NAME is shown in Settings (product spec S-1), through core:data's AppInfo.
    buildFeatures.buildConfig = true

    // End-to-end tests live in src/sharedTest: they run on the JVM with Robolectric (`test`)
    // and on a device or emulator (`connectedAndroidTest`), unchanged.
    // Real text measurement and layout in Robolectric (the legacy mode measures text as zero width).
    testOptions.unitTests.all { it.systemProperty("robolectric.graphicsMode", "NATIVE") }

    sourceSets {
        named("test") { kotlin.directories.add("src/sharedTest/kotlin") }
        named("androidTest") { kotlin.directories.add("src/sharedTest/kotlin") }
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    implementation(project(":feature:archive"))
    implementation(project(":feature:editor"))
    implementation(project(":feature:lists"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:templates"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.compose.material3.adaptive.navigationSuite)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(project(":core:testing"))
    testImplementation(project(":core:database"))
    testImplementation(libs.hilt.android.testing)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.androidx.test.espresso.intents)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    kspTest(libs.hilt.compiler)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(project(":core:database"))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.espresso.intents)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.truth)
    kspAndroidTest(libs.hilt.compiler)
}
