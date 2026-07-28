package com.baimsg.dexforge

import org.gradle.api.Project
import org.gradle.jvm.toolchain.JavaLanguageVersion
import org.gradle.jvm.toolchain.JvmVendorSpec
import org.gradle.kotlin.dsl.configure
import org.jetbrains.kotlin.gradle.dsl.KotlinAndroidProjectExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinBaseExtension
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

/** Configure base Kotlin options */
inline fun <reified T : KotlinBaseExtension> Project.configureKotlin() = configure<T> {
    jvmToolchain {
        vendor.set(JvmVendorSpec.ADOPTIUM)
        languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get()))
    }
    require(this is KotlinAndroidProjectExtension || this is KotlinMultiplatformExtension) {
        "Unsupported project extension $this ${T::class}"
    }
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
        freeCompilerArgs.add("-Xcontext-parameters")
        freeCompilerArgs.add("-Xconsistent-data-class-copy-visibility")

        val warningsAsErrors: String? = project.findProperty("warningsAsErrors") as? String
        allWarningsAsErrors.set(warningsAsErrors.toBoolean())
    }
}
