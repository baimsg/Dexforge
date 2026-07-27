plugins {
    alias(libs.plugins.dexforge.androidApplication)
    alias(libs.plugins.dexforge.compose)
}

android {
    namespace = "com.baimsg.dexforge"
}

dependencies {
    implementation(projects.ui.core)
    implementation(libs.androidx.activityCompose)
    implementation(libs.androidx.composeUi)
    implementation(libs.androidx.composeUiToolingPreview)
    implementation(libs.androidx.material3)
    implementation(fileTree(mapOf(
        "dir" to rootProject.projectDir.resolve("ui/imageloading/libs"),
        "include" to listOf("*.jar", "*.aar"),
    )))
    debugImplementation(libs.androidx.composeUiTooling)
}
