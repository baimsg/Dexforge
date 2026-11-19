plugins {
    alias(libs.plugins.dexforge.androidFeature)
}

dependencies {
    implementation(projects.data.core)
    implementation(projects.feature.mcp)
    implementation(libs.androidx.composeMaterialIconsExtended)
}
