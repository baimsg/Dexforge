plugins {
    alias(libs.plugins.dexforge.androidLibraryCompose)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(libs.apache.commonsCompress)
    implementation(libs.androidx.appCompat)

    api(libs.kotlinx.serializationJson)
}