package dexforge.convention

import GitTagValueSource
import GitVersionSource
import com.baimsg.dexforge.AssetCopyTask
import com.baimsg.dexforge.libs
import gradle.kotlin.dsl.accessors._4140430af1b229c486675614f7964d7b.android
import gradle.kotlin.dsl.accessors._4140430af1b229c486675614f7964d7b.kotlin
import gradle.kotlin.dsl.plugins._d9fad8de0937571ae807c62d5ee93a62.android
import gradle.kotlin.dsl.plugins._d9fad8de0937571ae807c62d5ee93a62.application
import java.util.Locale

plugins {
    com.android.application
    id("dexforge.primitive.lint")
    id("dexforge.primitive.licensee")
}

kotlin {
    jvmToolchain {
        vendor.set(JvmVendorSpec.ADOPTIUM)
        languageVersion.set(JavaLanguageVersion.of(libs.versions.java.get()))
    }
    compilerOptions {
        freeCompilerArgs.add("-Xcontext-parameters")
        freeCompilerArgs.add("-Xconsistent-data-class-copy-visibility")
        val warningsAsErrors: String? by project
        allWarningsAsErrors.set(warningsAsErrors.toBoolean())
    }
}

private val gitVersionProvider = providers.of(GitVersionSource::class.java) {}
private val gitTagProvider = providers.of(GitTagValueSource::class.java) {}

android {
    defaultConfig {
        versionCode = gitVersionProvider.orElse(1).get()
        versionName = gitTagProvider.orElse("1.0.0").get()

        proguardFiles(
            getDefaultProguardFile("proguard-android-optimize.txt"),
            "proguard-rules.pro",
        )
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }
}

androidComponents {
    onVariants { variant ->
        val capitalizedVariantName = variant.name.let<CharSequence, CharSequence> {
            if (it.isEmpty()) it else it[0].titlecase(Locale.getDefault()) + it.substring(1)
        }

        val copyArtifactsTask = tasks.register<AssetCopyTask>(
            "copy${capitalizedVariantName}LicenseeOutputToAndroidAssets",
        ) {
            inputFile.set(
                layout.buildDirectory
                    .file("reports/licensee/android$capitalizedVariantName/artifacts.json"),
            )
            outputFilename.set("artifacts.json")

            dependsOn("licenseeAndroid$capitalizedVariantName")
        }

        variant.sources.assets
            ?.addGeneratedSourceDirectory(copyArtifactsTask, AssetCopyTask::outputDirectory)


        val exportApkTask = tasks.register<Copy>("export${capitalizedVariantName}Apk") {
            val buildType = variant.buildType ?: "release"
            val vName = gitTagProvider.getOrElse("unknown")
            val vCode = gitVersionProvider.getOrElse(0)

            val flavorName = variant.flavorName ?: ""
            val apkDir = if (flavorName.isNotEmpty()) {
                layout.buildDirectory.dir("outputs/apk/$flavorName/$buildType")
            } else {
                layout.buildDirectory.dir("outputs/apk/$buildType")
            }

            // 源文件：从 APK 输出目录读取
            from(apkDir)

            into(layout.buildDirectory.dir("outputs/dist/apks"))

            // 包含所有 APK 并进行重命名，排除未签名和未对齐的 APK
            include("*.apk")
            exclude("*-unsigned.apk", "*-unaligned.apk")

            val pkgName = variant.applicationId.get()

            rename { "${pkgName}_$vName-$vCode-$buildType.apk" }

            doLast {
                println("🚀 APK 已成功导出至: ${destinationDir.absolutePath}")
            }
        }

        // 在 assemble 或 install 任务完成后自动执行导出
        tasks.matching { it.name == "assemble$capitalizedVariantName" }
            .configureEach {
                finalizedBy(exportApkTask)
            }
    }
}

dependencies {
    implementation(libs.koin.core)
    implementation(libs.koin.compose)
    implementation(libs.koin.annotations)
    coreLibraryDesugaring(libs.androidDesugarJdkLibs)
}
