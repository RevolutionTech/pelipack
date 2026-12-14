import com.android.build.api.dsl.ApplicationExtension
import com.packinglist.buildlogic.configureAndroidCommon
import com.packinglist.buildlogic.configureCompose
import com.packinglist.buildlogic.libs
import com.packinglist.buildlogic.version
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "com.android.application")
            extensions.configure<ApplicationExtension> {
                configureAndroidCommon(this)
                configureCompose(this)
                defaultConfig.targetSdk = libs.version("targetSdk").toInt()
                lint.checkDependencies = true
            }
        }
    }
}
