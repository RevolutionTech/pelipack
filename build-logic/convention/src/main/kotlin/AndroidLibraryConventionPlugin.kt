import com.android.build.api.dsl.LibraryExtension
import com.packinglist.buildlogic.configureAndroidCommon
import com.packinglist.buildlogic.libs
import com.packinglist.buildlogic.version
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "com.android.library")
            extensions.configure<LibraryExtension> {
                configureAndroidCommon(this)
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                lint.targetSdk = libs.version("targetSdk").toInt()
                testOptions.targetSdk = libs.version("targetSdk").toInt()
            }
        }
    }
}
