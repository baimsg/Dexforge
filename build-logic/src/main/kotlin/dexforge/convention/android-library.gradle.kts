package dexforge.convention

import com.baimsg.dexforge.getDefaultPackageName
import com.baimsg.dexforge.libs

plugins {
    com.android.library
    id("dexforge.primitive.lint")
    id("dexforge.primitive.licensee")
}

kotlin {
    jvmToolchain {
        vendor.set(JvmVendorSpec.ADOPTIUM)
        languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get()))
    }

    explicitApi()

    compilerOptions {
        freeCompilerArgs.add("-Xcontext-parameters")
        freeCompilerArgs.add("-Xconsistent-data-class-copy-visibility")
        freeCompilerArgs.add("-Xexpect-actual-classes")

        val warningsAsErrors: String? by project
        allWarningsAsErrors.set(warningsAsErrors.toBoolean())

        freeCompilerArgs.addAll(
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3Api",
            "-opt-in=androidx.compose.material3.ExperimentalMaterial3ExpressiveApi",
            "-opt-in=kotlinx.serialization.ExperimentalSerializationApi",
            "-opt-in=kotlinx.coroutines.ExperimentalCoroutinesApi",
        )
    }
}

android {
    namespace = getDefaultPackageName(project.path)

    defaultConfig {
        consumerProguardFiles("consumer-rules.pro")
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }

}

dependencies {

    if (project.name != "common" || project.path != ":core:common") {
        implementation(project(":core:common"))
    }

    implementation(libs.koin.core)
    implementation(libs.koin.compose)
    implementation(libs.koin.annotations)

    implementation(libs.kotlinx.atomicfu)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.coroutinesCore)

    coreLibraryDesugaring(libs.androidDesugarJdkLibs)
}
