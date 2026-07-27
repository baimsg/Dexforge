plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.di)
    alias(libs.plugins.dexforge.rikkaRefin)
}

android {
    namespace = "com.baimsg.data.domain"
}

dependencies {
    implementation(projects.data.models)
    api(projects.data.core)

    implementation(projects.platform.android)
    implementation(libs.ktor.clientCore)
    implementation(libs.ktor.contentNegotiation)
    implementation(libs.ktor.kotlinxSerializationJson)
    implementation(libs.androidx.roomPaging)
    implementation(libs.kotlinx.serializationJson)
    implementation(libs.kotlinx.datetime)
}
