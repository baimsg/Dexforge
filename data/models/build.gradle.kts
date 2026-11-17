plugins {
    alias(libs.plugins.dexforge.androidLibrary)
    alias(libs.plugins.dexforge.compose)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.kotlinParcelize)
}

dependencies {
    implementation(platform(libs.androidx.composeBom))

    implementation(libs.androidx.composeRuntime)
    implementation(libs.androidx.composeUiTextGoogleFonts)
    implementation(libs.kotlinx.serializationJson)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test)
}
