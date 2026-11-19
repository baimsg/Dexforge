plugins {
    alias(libs.plugins.dexforge.androidFeature)
}

dependencies {
    implementation(projects.data.core)
    implementation(projects.framework.mcp)
    implementation(libs.androidx.composeMaterialIconsExtended)
}
