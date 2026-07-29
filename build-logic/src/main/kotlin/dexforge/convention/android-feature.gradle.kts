package dexforge.convention

import com.baimsg.dexforge.libs

plugins {
    id("dexforge.convention.android-libraryCompose")
    id("dexforge.primitive.metro")
    `kotlinx-serialization`
    `kotlin-parcelize`
    com.google.devtools.ksp
}

kotlin {
    android {
        androidResources.enable = true
    }
}

ksp {
    arg("circuit.codegen.mode", "metro")
}

dependencies {
    implementation(project(":framework:imageloading"))
    implementation(project(":framework:designsystem"))
    implementation(project(":framework:routing"))
    implementation(project(":data:models"))
    implementation(project(":data:domain"))

    api(libs.circuit.codegen.annotation)
    ksp(libs.circuit.codegen.ksp)
}
