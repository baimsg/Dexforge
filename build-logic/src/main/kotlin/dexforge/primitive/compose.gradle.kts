package dexforge.primitive

plugins {
    org.jetbrains.kotlin.plugin.compose
}

composeCompiler {
    val composeCompilerReports: String? by project
    if (composeCompilerReports.toBoolean()) {
        reportsDestination.set(layout.buildDirectory.dir("compose_compiler"))
        metricsDestination.set(layout.buildDirectory.dir("compose_compiler"))
    }

    stabilityConfigurationFiles.set(
        listOf(rootProject.layout.projectDirectory.file("compose-stability.conf"))
    )
}
