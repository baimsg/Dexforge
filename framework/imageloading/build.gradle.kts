plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.di)
}

dependencies {
    compileOnly(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

    implementation(projects.data.core)
    implementation(projects.data.models)

    api(libs.coil3.core)
    api(libs.coil3.networkKtor3)
    api(libs.coil3.svg)
    api(libs.coil3.gif)
    api(libs.coil3.video)
}
