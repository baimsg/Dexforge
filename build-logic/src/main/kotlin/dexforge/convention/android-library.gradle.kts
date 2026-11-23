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

        val warningsAsErrors: String? = project.findProperty("warningsAsErrors") as? String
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
        val rules = file("consumer-rules.pro")
        if (rules.exists()) {
            consumerProguardFiles(rules)
        }
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }

}

dependencies {

    if (project.name != "common" || project.path != ":framework:common") {
        implementation(project(":framework:common"))
    }

    implementation(libs.kotlinx.atomicfu)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.coroutinesCore)

    coreLibraryDesugaring(libs.androidDesugarJdkLibs)
}
