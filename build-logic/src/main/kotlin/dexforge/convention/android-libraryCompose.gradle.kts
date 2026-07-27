package dexforge.convention

import com.baimsg.dexforge.libs

plugins {
    id("dexforge.convention.android-library")
    id("dexforge.primitive.compose")
}

dependencies {
    implementation(platform(libs.androidx.composeBom))

    implementation(libs.androidx.composeUi)
    implementation(libs.androidx.composeUiToolingPreview)
    debugImplementation(libs.androidx.composeUiTooling)

    implementation(libs.androidx.composeMaterialIconsExtended)
    implementation(libs.androidx.composeMaterial3)
    implementation(libs.androidx.window)

    implementation(libs.androidx.navigation3Runtime)
    implementation(libs.androidx.navigation3Ui)
    implementation(libs.navigation3.resultstate)

    implementation(libs.androidx.lifecycleViewmodelCompose)
    implementation(libs.androidx.lifecycleViewmodelNavigation3)

    implementation(libs.haze)
    implementation(libs.haze.materials)
    implementation(libs.coil3.compose)
    implementation(libs.compose.shimmer)
    implementation(libs.androidx.pagingCompose)

}