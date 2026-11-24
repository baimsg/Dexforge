plugins {
    alias(libs.plugins.dexforge.androidApplication)
    alias(libs.plugins.dexforge.compose)
    alias(libs.plugins.metro)
}

android {
    namespace = "com.baimsg.dexforge"
}

dependencies {
    implementation(fileTree(mapOf("dir" to "../../framework/imageloading/libs", "include" to listOf("*.jar", "*.aar"))))
    implementation(projects.framework.common)
    implementation(projects.framework.designsystem)
    implementation(projects.framework.imageloading)
    implementation(projects.platform.system)
    implementation(projects.data.models)
    implementation(projects.data.datastore)
    implementation(projects.data.domain)

    implementation(projects.framework.routing)
    implementation(projects.framework.mcp)
    implementation(projects.feature.home)
    implementation(projects.feature.dashboard)
    implementation(projects.feature.apps)
    implementation(projects.feature.tasks)
    implementation(projects.feature.settings)
    implementation(projects.feature.tutorial)

    implementation(platform(libs.androidx.composeBom))
    implementation(libs.androidx.activityCompose)
    implementation(libs.androidx.lifecycleRuntimeKtx)
    implementation(libs.androidx.composeUi)
    implementation(libs.androidx.composeUiToolingPreview)
    implementation(libs.androidx.splashScreen)

    implementation(libs.coil3.compose)

    implementation(libs.circuit.foundation)

    implementation(libs.hiddenApiBypass)
}
