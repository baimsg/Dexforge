plugins {
    alias(libs.plugins.dexforge.androidApplication)
    alias(libs.plugins.dexforge.compose)
    alias(libs.plugins.metro)
}

android {
    namespace = "com.baimsg.dexforge"
}

dependencies {
    implementation(projects.data.domain)

    implementation(libs.androidx.activityCompose)
    implementation(libs.androidx.composeUi)
    implementation(libs.androidx.composeUiToolingPreview)

    implementation(libs.metro.viewmodelCompose)
}
