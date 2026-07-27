package dexforge.primitive

import com.baimsg.dexforge.libs

plugins {
    androidx.room
    com.google.devtools.ksp
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    "implementation"(libs.androidx.roomRuntime)
    "implementation"(libs.androidx.roomPaging)

    ksp(libs.androidx.roomCompiler)
}