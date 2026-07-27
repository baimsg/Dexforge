plugins {
    alias(libs.plugins.dexforge.androidLibrary)
}


android {
    namespace = "com.baimsg.platform.hidden.api"
}

dependencies {
    compileOnly(libs.rikka.refineAnnotation)
    annotationProcessor(libs.rikka.refineAnnotationProcessor)

    compileOnly(libs.androidx.appCompat)
}