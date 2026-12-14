import com.revolutiontech.pelipack.buildlogic.library
import com.revolutiontech.pelipack.buildlogic.libs
import com.revolutiontech.pelipack.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies

/**
 * A feature module: a Compose UI library with Hilt, type-safe navigation and the shared
 * core UI modules. Feature modules must never depend on each other or on core:database.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "pelipack.android.library.compose")
            apply(plugin = "pelipack.hilt")
            apply(plugin = libs.pluginId("kotlin-serialization"))
            apply(plugin = libs.pluginId("roborazzi"))

            dependencies {
                add("implementation", project(":core:data"))
                add("implementation", project(":core:designsystem"))
                add("implementation", project(":core:model"))
                add("implementation", project(":core:ui"))

                add("implementation", libs.library("androidx-hilt-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-lifecycle-runtime-compose"))
                add("implementation", libs.library("androidx-lifecycle-viewmodel-compose"))
                add("implementation", libs.library("androidx-navigation-compose"))
                add("implementation", libs.library("kotlinx-serialization-json"))

                add("testImplementation", project(":core:testing"))
                add("testImplementation", libs.library("roborazzi"))
                add("testImplementation", libs.library("roborazzi-compose"))
            }
        }
    }
}
