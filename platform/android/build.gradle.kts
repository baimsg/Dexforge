plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.dexforge.rikkaRefin)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.kotlinParcelize)
}
android {
    buildFeatures {
        buildConfig = true
    }
}

android {
    namespace = "com.baimsg.platform.android.core"
}

dependencies {
    /**
     * 导入这个会将 android SDK 编译进去混淆导致 compose 异常
     * implementation(fileTree("dir" to "libs", "include" to listOf("*.jar")))
     *
     */
    implementation(projects.thirdparty.arscLib)

    implementation(libs.androidx.appCompat)
    implementation(libs.libsu.core)
    implementation(libs.okIo)
}