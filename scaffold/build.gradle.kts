plugins {
    alias(libs.plugins.dexforge.androidLibraryCompose)
}

dependencies {
    api(projects.ui.core)
    api(projects.ui.navigation)
    api(projects.ui.sharedElements)

    api(libs.haze)
    implementation(libs.androidx.composeUi)
}
