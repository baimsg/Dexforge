plugins {
    alias(libs.plugins.dexforge.androidLibrary)
}

kotlin {
    explicitApi = null
}

android {
    namespace = "com.tunjid.mutator"
}
