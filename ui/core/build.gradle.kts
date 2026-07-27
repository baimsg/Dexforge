plugins {
    alias(libs.plugins.dexforge.androidLibraryCompose)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.kotlinParcelize)
}

dependencies {
    implementation(libs.androidx.material3)
    implementation(projects.data.models)
    implementation(projects.ui.navigation)
    implementation(projects.ui.sharedElements)

    implementation(libs.androidx.paletteKtx)
    implementation(libs.androidx.composeUiTextGoogleFonts)
    implementation(libs.androidx.composeMaterial3Adaptive)
}
