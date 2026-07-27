plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.di)
}

dependencies {
    // AGP 不允许把本地 AAR 打进另一个 AAR；由最终 APK 模块负责打包它们。
    compileOnly(fileTree(mapOf("dir" to "libs", "include" to listOf("*.jar", "*.aar"))))

    api(libs.coil3.core)
    api(libs.coil3.networkKtor3)
    api(libs.coil3.svg)
    api(libs.coil3.gif)
    api(libs.coil3.video)
}
