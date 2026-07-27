plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.dexforge.room)
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(projects.data.models)
    implementation(projects.platform.android)
}
