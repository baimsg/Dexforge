plugins {
    alias(libs.plugins.dexforge.androidLibraryCompose)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(libs.apache.commonsCompress)

    api(libs.kotlinx.serializationJson)
}