plugins {
    alias(libs.plugins.dexforge.androidLibraryCompose)
}

dependencies {
    api(projects.framework.designsystem)
    api(projects.framework.navigation)
    api(projects.framework.sharedElements)

    implementation(libs.androidx.composeUi)
}
