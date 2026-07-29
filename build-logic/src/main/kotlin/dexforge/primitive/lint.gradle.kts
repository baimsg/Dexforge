package dexforge.primitive

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint
import com.baimsg.dexforge.libs

when {
    pluginManager.hasPlugin(libs.plugins.androidApplication) -> {
        configure<ApplicationExtension> {
            lint {
                configure()
            }
        }
    }

    pluginManager.hasPlugin(libs.plugins.androidLibrary) -> {
        configure<LibraryExtension> {
            lint {
                configure()
            }
        }
    }
}

private fun Lint.configure() {
    checkAllWarnings = true
    checkDependencies = true
    disable += listOf(
        "InvalidPackage",
        "NewerVersionAvailable",
        "GradleDependency",
        "AppLinksAutoVerify",
    )
    baseline = rootProject.file("config/lint-baseline.xml")
}

private fun PluginManager.hasPlugin(provider: Provider<PluginDependency>): Boolean =
    hasPlugin(provider.get().pluginId)
