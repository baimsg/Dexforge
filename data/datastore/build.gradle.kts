plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.compose)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(projects.data.models)

    implementation(platform(libs.androidx.composeBom))

    implementation(libs.androidx.composeRuntime)

    api(libs.androidx.datastore)
    api(libs.androidx.datastorePreferences)
    implementation(libs.kotlinx.serializationProtobuf)
}
