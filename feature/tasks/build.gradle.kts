plugins {
    alias(libs.plugins.dexforge.androidFeature)
}

dependencies {
    implementation(projects.data.core)
    implementation(libs.androidx.composeMaterialIconsExtended)
}
