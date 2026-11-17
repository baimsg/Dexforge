plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.di)
}

android {
    namespace = "com.baimsg.framework.apk"
}

dependencies {
    implementation(projects.thirdparty.arscLib)
    implementation(libs.androidx.appCompat)
    implementation(libs.okIo)
}
