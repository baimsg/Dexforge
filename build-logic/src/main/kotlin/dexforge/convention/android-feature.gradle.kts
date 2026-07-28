package dexforge.convention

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
    implementation(project(":ui:imageloading"))
    implementation(project(":ui:core"))
    implementation(project(":data:models"))
    implementation(project(":data:domain"))
    implementation(project(":scaffold"))
    implementation(project(":thirdparty:mutator"))
}
