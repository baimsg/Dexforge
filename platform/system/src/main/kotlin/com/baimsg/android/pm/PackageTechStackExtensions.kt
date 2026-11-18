package com.baimsg.android.pm

import android.content.pm.PackageInfo
import android.content.pm.PackageInfoHidden
import com.baimsg.common.data.defaultJson
import com.baimsg.common.ktx.file.exists
import com.baimsg.common.zip.compat.ZipFileCompat
import com.baimsg.framework.apk.parser.ManifestParser
import com.baimsg.android.model.KotlinToolingMetadata
import dev.rikka.tools.refine.Refine
import okio.buffer
import okio.source
import java.io.File
import java.util.Properties

private const val AGP_KEYWORD = "androidGradlePluginVersion"
private const val AGP_KEYWORD2 = "Created-By: Android Gradle "

/**
 * 检查应用程序是否使用拆分 apk（Split APKs）。
 */
public fun PackageInfo.isSplitsApk(): Boolean {
    return !safeApplicationInfo.splitSourceDirs.isNullOrEmpty()
}

/**
 * 检查应用程序是否使用 Kotlin 语言。
 *
 * @param foundList 候选类或路径列表
 * @return 如果使用 Kotlin 语言则为 true
 */
public fun PackageInfo.isKotlinUsed(foundList: List<String>): Boolean {
    return runCatching {
        val file = File(safeApplicationInfo.sourceDir)
        val kotlin = ZipFileCompat(file).use { fileCompat ->
            fileCompat.getZipEntries().asSequence().any { entry ->
                val fileName = entry.name.substring(entry.name.lastIndexOf("/") + 1)
                fileName.startsWith("kotlin")
            }
        }
        if (kotlin) {
            true
        } else {
            foundList.any {
                it.startsWith("kotlin.") || it.startsWith("kotlinx.")
            }
        }
    }.getOrDefault(false)
}

/**
 * 获取应用程序的 Android Gradle 插件版本。
 *
 * @return Android Gradle 插件版本，如果未找到则为 null
 */
public fun PackageInfo.getAGPVersion(): String? {
    runCatching {
        ZipFileCompat(File(safeApplicationInfo.sourceDir)).use { zipFile ->
            zipFile.getEntry("META-INF/com/android/build/gradle/app-metadata.properties")?.let { entry ->
                Properties().apply {
                    load(zipFile.getInputStream(entry))
                    getProperty(AGP_KEYWORD)?.let {
                        return it
                    }
                }
            }
            zipFile.getEntry("META-INF/MANIFEST.MF")?.let { entry ->
                zipFile.getInputStream(entry).source().buffer().use { source ->
                    while (true) {
                        source.readUtf8Line()?.let { line ->
                            if (line.startsWith(AGP_KEYWORD2)) {
                                return line.removePrefix(AGP_KEYWORD2)
                            }
                        } ?: break
                    }
                }
            }
            arrayOf(
                "META-INF/androidx.databinding_baseAdapters.version",
                "META-INF/androidx.databinding_databindingKtx.version",
                "META-INF/androidx.databinding_library.version",
                "META-INF/androidx.databinding_viewbinding.version",
            ).forEach { entry ->
                zipFile.getEntry(entry)?.let { ze ->
                    zipFile.getInputStream(ze).source().buffer().use { bs ->
                        return bs.readUtf8Line().takeIf { it?.isNotBlank() == true }
                    }
                }
            }
        }
    }
    return null
}

/**
 * 检查应用程序是否是 Xposed 模块。
 *
 * @return 如果是 Xposed 模块则为 True
 */
public fun PackageInfo.isXposedModule(): Boolean {
    val metadata = safeApplicationInfo.metaData
    return metadata != null && (metadata.getBoolean("xposedmodule") || metadata.containsKey("xposedminversion"))
}

/**
 * 检查应用是否包含 Play 应用签名。
 *
 * @return 如果包含 Play 应用签名，则为 True
 */
public fun PackageInfo.isPlayAppSigning(): Boolean {
    val metadata = safeApplicationInfo.metaData
    return metadata != null && metadata.getString("com.android.stamp.type") == "STAMP_TYPE_DISTRIBUTION_APK"
            && metadata.getString("com.android.stamp.source") == "https://play.google.com/store"
}

/**
 * 检查应用是否是 PWA（Progressive Web App）。
 *
 * @return 如果是 PWA，则为 True
 */
public fun PackageInfo.isPWA(): Boolean {
    val metadata = safeApplicationInfo.metaData
    return metadata?.keySet()?.any { it.startsWith("org.chromium.webapk.shell_apk") } == true
}

/**
 * 检查应用程序是否是 RRO 覆盖层（Overlay）。
 *
 * @return 如果是 Overlay 则为 True
 */
public fun PackageInfo.isOverlay(): Boolean {
    return try {
        Refine.unsafeCast<PackageInfoHidden>(this).isOverlayPackage
    } catch (t: Throwable) {
        if (safeApplicationInfo.sourceDir.exists()) {
            return ManifestParser(safeApplicationInfo.sourceDir).parseOverlay().isNotEmpty()
        }
        return false
    }
}

/**
 * 获取应用程序的 Kotlin 插件版本。
 *
 * @return Kotlin 插件版本，如果未找到则为 null
 */
public fun PackageInfo.getKotlinPluginVersion(): String? {
    return runCatching {
        ZipFileCompat(safeApplicationInfo.sourceDir).use { zip ->
            val entry = zip.getEntry("kotlin-tooling-metadata.json") ?: return@runCatching null
            zip.getInputStream(entry).source().buffer().use {
                val json = defaultJson().decodeFromString<KotlinToolingMetadata>(it.readUtf8())
                return json.buildPluginVersion.takeIf { json.buildPlugin == "org.jetbrains.kotlin.gradle.plugin.KotlinAndroidPluginWrapper" }
            }
        }
    }.getOrNull()
}

/**
 * 检查应用程序是否正在使用 Jetpack Compose。
 *
 * @param foundList 候选类名列表
 * @return 如果使用 Jetpack Compose，则为 True
 */
public fun PackageInfo.isUseJetpackCompose(foundList: List<String>): Boolean {
    val usedInMetaInf = runCatching {
        val file = File(safeApplicationInfo.sourceDir)
        ZipFileCompat(file).use {
            it.getZipEntries().asSequence().any { entry ->
                val fileName = entry.name.substring(entry.name.lastIndexOf("/") + 1)
                entry.isDirectory.not() && fileName.startsWith("androidx.compose") && fileName.endsWith(".version")
            }
        }
    }.getOrDefault(false)
    if (usedInMetaInf) {
        return true
    }
    return foundList.any { it.startsWith("androidx.compose.") }
}
