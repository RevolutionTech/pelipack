import com.android.build.api.dsl.ApplicationExtension
import com.revolutiontech.pelipack.buildlogic.configureAndroidCommon
import com.revolutiontech.pelipack.buildlogic.configureCompose
import com.revolutiontech.pelipack.buildlogic.libs
import com.revolutiontech.pelipack.buildlogic.version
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
