plugins {
    alias(libs.plugins.dexforge.androidFeature)
}

dependencies {
    implementation(projects.data.core)
    implementation(projects.platform.system)
    implementation(libs.androidx.composeMaterialIconsExtended)
}
