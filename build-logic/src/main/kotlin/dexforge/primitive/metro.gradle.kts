package dexforge.primitive

val kotlinPluginIds = listOf(
    "com.android.application",
    "com.android.library",
    "org.jetbrains.kotlin.jvm",
    "org.jetbrains.kotlin.android",
    "org.jetbrains.kotlin.multiplatform",
)

if (kotlinPluginIds.any(pluginManager::hasPlugin)) {

    plugins {
        dev.zacsweers.metro
    }

    configure<dev.zacsweers.metro.gradle.MetroPluginExtension> {
        @Suppress("OPT_IN_USAGE")
        generateContributionProviders = true
    }
}
