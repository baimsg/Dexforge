package dexforge.primitive

import com.baimsg.dexforge.libs

plugins {
    com.android.library
    dev.rikka.tools.refine
}

dependencies {
    compileOnly(project(":platform:hidden-api"))
    testImplementation(project(":platform:hidden-api"))
    implementation(libs.rikka.refineRuntime)
}