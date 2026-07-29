plugins {
    alias(libs.plugins.dexforge.androidLibraryCompose)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.kotlinParcelize)
}

dependencies {
    implementation(projects.data.models)
    implementation(projects.framework.navigation)
    implementation(projects.framework.sharedElements)

    implementation(libs.androidx.paletteKtx)
    implementation(libs.androidx.composeUiTextGoogleFonts)
    implementation(libs.androidx.composeMaterial3Adaptive)
}
