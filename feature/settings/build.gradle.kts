plugins {
    alias(libs.plugins.dexforge.androidFeature)
}

dependencies {
    implementation(projects.platform.system)
    implementation(projects.feature.mcp)
}
