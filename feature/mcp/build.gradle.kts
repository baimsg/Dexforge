plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.metro)
    alias(libs.plugins.kotlinSerialization)
}

dependencies {
    implementation(projects.data.models)
    implementation(projects.data.domain)
    implementation(projects.data.core)
    implementation(projects.platform.system)
    implementation(projects.framework.apk)
    implementation(libs.androidx.coreKtx)

    implementation(libs.ktor.serverCore)
    implementation(libs.ktor.serverCio)
    implementation(libs.ktor.serverSse)
    implementation(libs.ktor.serverCors)
    implementation(libs.ktor.serverContentNegotiation)
    implementation(libs.ktor.kotlinxSerializationJson)
    implementation(libs.kotlinx.serializationJson)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
