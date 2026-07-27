plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.dexforge.rikkaRefin)
    alias(libs.plugins.kotlinSerialization)
}

android {
    namespace = "com.baimsg.data.core"
}

dependencies {
    implementation(projects.data.models)
    api(projects.data.database)
    api(projects.data.datastore)

    implementation(projects.platform.android)
    implementation(libs.ktor.clientCore)
    implementation(libs.androidx.roomPaging)
}
