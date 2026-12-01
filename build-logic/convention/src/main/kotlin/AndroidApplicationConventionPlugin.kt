import com.android.build.api.dsl.ApplicationExtension
import com.speedrunmobile.buildlogic.AppConfig
import com.speedrunmobile.buildlogic.configureCompose
import com.speedrunmobile.buildlogic.configureKotlinAndroid
import com.speedrunmobile.buildlogic.configureRobolectricOffline
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.application")
        pluginManager.apply("org.jetbrains.kotlin.android")
        pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        extensions.configure<ApplicationExtension> {
            configureKotlinAndroid(this)
            configureCompose(this)
            defaultConfig.targetSdk = AppConfig.TARGET_SDK
        }
        configureRobolectricOffline()
        extensions.configure<com.android.build.api.variant.ApplicationAndroidComponentsExtension> {
            beforeVariants(selector().withBuildType("release")) { it.enableUnitTest = false }
        }
    }
}
