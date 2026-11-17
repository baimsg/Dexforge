package com.baimsg.android.pm

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageInfoHidden
import android.content.pm.PackageManager
import android.content.pm.Signature
import android.content.res.Configuration
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.baimsg.framework.apk.parser.ManifestParser
import com.baimsg.android.model.KotlinToolingMetadata
import com.baimsg.android.strings.AndroidStrings
import com.baimsg.android.util.OidMap
import com.baimsg.common.data.defaultJson
import com.baimsg.common.ktx.any.toHexStringEfficient
import com.baimsg.common.ktx.file.exists
import com.baimsg.common.ktx.file.pathFileSize
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid12
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid9
import com.baimsg.common.zip.compat.ZipFileCompat
import dalvik.system.DexFile
import dev.rikka.tools.refine.Refine
import okio.buffer
import okio.source
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.security.cert.CertificateException
import java.security.cert.CertificateExpiredException
import java.security.cert.CertificateFactory
import java.security.cert.CertificateNotYetValidException
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey
import java.security.interfaces.RSAPublicKey
import java.text.DateFormat
import java.util.Locale
import java.util.Properties

/**
 * Create by Baimsg on 2025/2/26
 *
 */

public var PackageInfo.safeApplicationInfo: ApplicationInfo
    get() = this.applicationInfo ?: ApplicationInfo().apply {
        name = "Unknown"
        packageName = "unknown"
    }
    set(value) {
        this.applicationInfo = value
    }

/**
 * 获取应用版本号版本兼容的方法
 */
public fun PackageInfo.getVersionCode(): Long {
    return PackageInfoCompat.getLongVersionCode(this)
}

/**
 * 获取应用程序的版本字符串 ( 1.0.0(1) )
 * @return 版本代码作为字符串
 */
public fun PackageInfo.getVersionString(): String {
    return try {
        "${versionName ?: "<unknown>"} (${getVersionCode()})"
    } catch (e: PackageManager.NameNotFoundException) {
        "Unknown"
    }
}

/**
 * 获取应用程序的目标版本字符串 ( API 30 )
 * @return 版本代码作为字符串
 */
public fun PackageInfo.getTargetApiString(): String {
    return runCatching {
        safeApplicationInfo.targetSdkVersion.toString()
    }.getOrDefault("?")
}


/**
 * 获取应用程序的 compileSdkVersion
 * @return compileSdkVersion
 */
public fun PackageInfo.getCompileSdkVersion(): String {
    return runCatching {
        val version = if (isAtLeastAndroid12) {
            safeApplicationInfo.compileSdkVersion
        } else {
            ManifestParser(safeApplicationInfo.sourceDir).parseUsesSdk().getOrElse("compileSdkVersion") {
                "0"
            }.toString().toInt()
        }
        if (version == 0) {
            "?"
        } else {
            version.toString()
        }
    }.getOrDefault("?")
}


/**
 * 获取应用的权限列表
 */
public fun PackageInfo.getPermissionsList(): List<String> {
    return requestedPermissions?.toList() ?: emptyList()
}


/**
 * 检查应用程序是否使用拆分 apk
 */
public fun PackageInfo.isSplitsApk(): Boolean {
    return !safeApplicationInfo.splitSourceDirs.isNullOrEmpty()
}

/**
 * 检查应用程序是否使用 Kotlin 语言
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

private const val AGP_KEYWORD = "androidGradlePluginVersion"
private const val AGP_KEYWORD2 = "Created-By: Android Gradle "

/**
 * 获取应用程序的 Android Gradle 插件版本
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
                "META-INF/androidx.databinding_viewbinding.version"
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
 * 获取应用程序的包大小
 * @param includeSplits 是否包含拆分APK
 */
public fun PackageInfo.getPackageSize(includeSplits: Boolean): Long {
    var size: Long = safeApplicationInfo.sourceDir.pathFileSize()
    if (!includeSplits) {
        return size
    }
    safeApplicationInfo.splitSourceDirs?.forEach {
        runCatching {
            size += it.pathFileSize()
        }
    }
    return size
}

/**
 * 检查应用程序是否是 Xposed 模块
 * @return 如果是 Xposed 模块则为 True
 */
public fun PackageInfo.isXposedModule(): Boolean {
    val metadata = safeApplicationInfo.metaData
    return metadata != null && (metadata.getBoolean("xposedmodule") || metadata.containsKey("xposedminversion"))
}

/**
 * 检查应用是否包含 Play 应用签名
 * @return 如果包含 Play 应用签名，则为 True
 */
public fun PackageInfo.isPlayAppSigning(): Boolean {
    val metadata = safeApplicationInfo.metaData
    return metadata != null && metadata.getString("com.android.stamp.type") == "STAMP_TYPE_DISTRIBUTION_APK"
            && metadata.getString("com.android.stamp.source") == "https://play.google.com/store"
}

/**
 * 检查应用是否是 PWA
 * @return 如果是 PWA，则为 True
 */
public fun PackageInfo.isPWA(): Boolean {
    val metadata = safeApplicationInfo.metaData
    return metadata?.keySet()?.any { it.startsWith("org.chromium.webapk.shell_apk") } == true
}

/**
 * 检查应用程序是否 Overlay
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
 * 获取应用程序的 Kotlin 插件版本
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
 * 检查应用程序是否正在使用 Jetpack Compose
 * @return 如果使用 Jetpack Compose，则为 True
 */
public fun PackageInfo.isUseJetpackCompose(foundList: List<String>): Boolean {
    val usedInMetaInf = runCatching {
        val file = File(safeApplicationInfo.sourceDir)
        ZipFileCompat(file).use {
            it.getZipEntries().asSequence().any { entry ->
                val fileName = entry.name.substring(entry.name.lastIndexOf("/") + 1)
                entry.isDirectory.not() && fileName.startsWith("androidx.compose") && fileName.endsWith(
                    ".version"
                )
            }
        }
    }.getOrDefault(false)
    if (usedInMetaInf) {
        return true
    }
    return foundList.any { it.startsWith("androidx.compose.") }
}



public fun PackageInfo.getAppName(pm: PackageManager): String? = applicationInfo?.loadLabel(pm)?.toString()

public const val PREINSTALLED_TIMESTAMP: Long = 1230768000000 // 2009-01-01 08:00:00 GMT+8

/**
 * 是系统内置APP
 */
public fun PackageInfo.isPreinstalled(): Boolean {
    return lastUpdateTime <= PREINSTALLED_TIMESTAMP
}

@Suppress("DEPRECATION")
public fun PackageInfo.getSignatures(): Array<Signature> {
    return if (isAtLeastAndroid9) {
        signingInfo?.let {
            if (it.hasMultipleSigners()) {
                it.apkContentsSigners
            } else {
                it.signingCertificateHistory
            }
        } ?: signatures ?: arrayOf()
    } else {
        signatures ?: arrayOf()
    }
}

/**
 * Get signatures of an app
 * @param context Context
 * @return List of LibStringItem
 */
public fun PackageInfo.getSignature(context: Context): Sequence<Map<String, String>> {
    val localedContext = context.createConfigurationContext(Configuration(context.resources.configuration).apply {
        setLocale(Locale.getDefault())
    })
    val dateFormat = DateFormat.getDateTimeInstance(
        DateFormat.LONG, DateFormat.LONG, Locale.getDefault()
    )
    return getSignatures().asSequence().map {
        describeSignature(dateFormat, it)
    }
}

public fun PackageInfo.getIssuerAndAlg(): Pair<String, String> {
    val signatures: Array<Signature> = getSignatures()
    var name = ""
    var algoName = ""
    for (sg in signatures) {
        try {
            ByteArrayInputStream(sg.toByteArray()).use { stream ->
                val certificate = CertificateFactory.getInstance("X.509").generateCertificate(stream) as X509Certificate
                name = certificate.issuerX500Principal.name
                algoName = certificate.sigAlgName
            }
            break
        } catch (ignore: IOException) {
        } catch (ignore: CertificateException) {
        }
    }
    return Pair(name, algoName)
}

public fun describeSignature(
    dateFormat: DateFormat,
    signature: Signature,
): Map<String, String> {
    val bytes = signature.toByteArray()
    ByteArrayInputStream(bytes).use { stream ->
        val certificate = CertificateFactory.getInstance("X.509").generateCertificate(stream) as X509Certificate
        val serialNumber = "0x${certificate.serialNumber.toString(16)}"
        val certBytes = certificate.encoded

        val source = buildString {
            appendLine("Signer Certificate")
            append(AndroidStrings.SignatureSubject.asString())
            append(":")
            appendLine(certificate.subjectX500Principal.name)

            append(AndroidStrings.SignatureIssuer.asString())
            append(":")
            appendLine(certificate.issuerX500Principal.name)

            append(AndroidStrings.SignatureIssuedDate.asString())
            append(":")
            appendLine(dateFormat.format(certificate.notBefore))

            append(AndroidStrings.SignatureExpiryDate.asString())
            append(":")
            appendLine(dateFormat.format(certificate.notAfter))

            append(AndroidStrings.SignatureType.asString())
            append(": ")
            append(certificate.type)
            append(", ")
            append(AndroidStrings.SignatureVersion.asString())
            append(": ")
            append(certificate.version)
            append(", ")
            val validity = try {
                certificate.checkValidity()
                AndroidStrings.SignatureValid.asString()
            } catch (e: CertificateExpiredException) {
                AndroidStrings.SignatureExpired.asString()
            } catch (e: CertificateNotYetValidException) {
                AndroidStrings.SignatureNotYetValid
            }
            append(AndroidStrings.SignatureValidity.asString())
            append(": ")
            appendLine(validity)

            append(AndroidStrings.SignatureSerialNumber.asString())
            append(":")
            appendLine(serialNumber)

            // Checksums
            appendLine()
            appendLine(AndroidStrings.SignatureChecksums.asString())
//            DigestUtils.getDigests(certBytes).forEach { pair ->
//                append(pair.first)
//                append(":")
//                appendLine(pair.second)
//            }

            // Signature
            appendLine()
            appendLine(AndroidStrings.SignatureSigning.asString())
            append(AndroidStrings.SignatureAlgorithm.asString())
            append(":")
            appendLine(certificate.sigAlgName)
            appendLine("OID:" + certificate.sigAlgOID)
            append(AndroidStrings.SignatureSigning.asString())
            append(":")
            appendLine(certificate.signature.toHexStringEfficient(false))
            // Public key used by Google: https://github.com/google/conscrypt
            // 1. X509PublicKey (PublicKey)
            // 2. OpenSSLRSAPublicKey (RSAPublicKey)
            // 3. OpenSSLECPublicKey (ECPublicKey)
            // Public key used by Google: https://github.com/google/conscrypt
            // 1. X509PublicKey (PublicKey)
            // 2. OpenSSLRSAPublicKey (RSAPublicKey)
            // 3. OpenSSLECPublicKey (ECPublicKey)
            val publicKey = certificate.publicKey
            appendLine()
            appendLine(AndroidStrings.SignaturePublicKey.asString())
            append(AndroidStrings.SignatureAlgorithm.asString())
            append(":")
            appendLine(publicKey.algorithm)
            append(AndroidStrings.SignatureFormat.asString())
            append(":")
            appendLine(publicKey.format)
            when (publicKey) {
                is RSAPublicKey -> {
                    append(AndroidStrings.SignatureRsaExponent.asString())
                    append(":")
                    append(publicKey.publicExponent)
                    appendLine("(0x" + publicKey.publicExponent.toString(16) + ")")
                    append(AndroidStrings.SignatureRsaModulus.asString())
                    append(":")
                    appendLine(
                        publicKey.modulus.toByteArray().toHexStringEfficient(false)
                    )
                }

                is ECPublicKey -> {
                    append(AndroidStrings.SignatureDsaAffineX.asString())
                    append(":")
                    appendLine(publicKey.w.affineX)
                    append(AndroidStrings.SignatureDsaAffineY.asString())
                    append(":")
                    appendLine(publicKey.w.affineY)
                }
            }
            // 为每个扩展添加描述
            val critSet = certificate.criticalExtensionOIDs
            if (!critSet.isNullOrEmpty()) {
                appendLine()
                appendLine(AndroidStrings.SignatureCriticalExt.asString())
                critSet.forEach { oid ->
                    val oidName = OidMap.getName(oid)
                    append("- ")
                    appendLine(oidName ?: oid)
                    append(":")
                    appendLine(
                        certificate.getExtensionValue(oid).toHexStringEfficient(false)
                    )
                }
            }

            val nonCritSet = certificate.nonCriticalExtensionOIDs
            if (!nonCritSet.isNullOrEmpty()) {
                appendLine()
                append(AndroidStrings.SignatureNoCriticalExt.asString())
                nonCritSet.forEach { oid ->
                    val oidName = OidMap.getName(oid)
                    append("- ")
                    appendLine(oidName ?: oid)
                    append(":")
                    appendLine(
                        certificate.getExtensionValue(oid).toHexStringEfficient(false)
                    )
                }
            }
        }

        return mapOf(serialNumber to source)

    }
}


// Keep in sync with `ABI_TO_INSTRUCTION_SET_MAP` in
// libcore/libart/src/main/java/dalvik/system/VMRuntime.java.
private val ABI_TO_INSTRUCTION_SET_MAP = mapOf(
    "armeabi" to "arm",
    "armeabi-v7a" to "arm",
    "x86" to "x86",
    "x86_64" to "x86_64",
    "arm64-v8a" to "arm64",
    "arm64-v8a-hwasan" to "arm64",
    "riscv64" to "riscv64"
)

@Suppress("UNCHECKED_CAST")
@SuppressLint("SoonBlockedPrivateApi")
public fun PackageInfo.getDexoptInfo(): Pair<String, String>? {
    val ret: Array<String>? = runCatching {
        val method = DexFile::class.java.getDeclaredMethod(
            "getDexFileOptimizationStatus", String::class.java, String::class.java
        )
        method.isAccessible = true
        method.invoke(
            null, applicationInfo?.sourceDir, ABI_TO_INSTRUCTION_SET_MAP[Build.SUPPORTED_ABIS[0]]
        ) as Array<String>
    }.getOrNull()

    return ret?.takeIf { it.size == 2 }?.let { it[0] to it[1] }
}
