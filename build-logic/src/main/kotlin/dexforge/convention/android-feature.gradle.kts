package dexforge.convention

import com.baimsg.dexforge.libs

plugins {
    id("dexforge.convention.android-libraryCompose")
    id("dexforge.primitive.metro")
    `kotlinx-serialization`
}

kotlin {
    android {
        androidResources.enable = true
    }
}

dependencies {
    implementation(project(":framework:imageloading"))
    implementation(project(":framework:designsystem"))
    implementation(project(":data:models"))
    implementation(project(":data:domain"))
    implementation(project(":scaffold"))
    implementation(project(":thirdparty:mutator"))

    implementation(libs.metro.viewmodelCompose)
}
