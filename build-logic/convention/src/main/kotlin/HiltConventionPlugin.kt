import com.revolutiontech.pelipack.buildlogic.library
import com.revolutiontech.pelipack.buildlogic.libs
import com.revolutiontech.pelipack.buildlogic.pluginId
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.dependencies

class HiltConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = libs.pluginId("ksp"))
            dependencies {
                add("ksp", libs.library("hilt-compiler"))
            }
            // Android modules get the Hilt Gradle plugin; plain JVM modules only need hilt-core.
            pluginManager.withPlugin("com.android.base") {
                apply(plugin = libs.pluginId("hilt"))
                dependencies { add("implementation", libs.library("hilt-android")) }
            }
            pluginManager.withPlugin("org.jetbrains.kotlin.jvm") {
                dependencies { add("implementation", libs.library("hilt-core")) }
            }
        }
    }
}
