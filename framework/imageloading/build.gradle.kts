plugins {
    alias(libs.plugins.dexforge.androidLibrary)
}

dependencies {
    compileOnly(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

    api(libs.coil3.core)
    api(libs.coil3.networkKtor3)
    api(libs.coil3.svg)
    api(libs.coil3.gif)
    api(libs.coil3.video)
}
