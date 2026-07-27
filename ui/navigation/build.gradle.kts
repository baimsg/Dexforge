plugins {
    alias(libs.plugins.dexforge.androidLibraryCompose)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
//    implementation(projects.data.models)

    implementation(libs.navigation3.resultstate)
}
