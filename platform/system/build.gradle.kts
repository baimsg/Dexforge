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
        aidl = true
    }
}

android {
    namespace = "com.baimsg.platform.system"
}

dependencies {
    implementation(libs.kotlinx.serializationJson)
    implementation(projects.framework.apk)
    implementation(libs.androidx.appCompat)
    implementation(libs.libsu.core)
    implementation(libs.libsu.service)
    implementation(libs.libsu.nio)
    implementation(libs.okIo)

    testImplementation(libs.junit)
}