package com.baimsg.android.pm

import android.annotation.SuppressLint
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import com.baimsg.common.ktx.file.pathFileSize
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid12
import com.baimsg.framework.apk.parser.ManifestParser
import dalvik.system.DexFile

/**
 * 确保获取到非空的 [ApplicationInfo] 兜底实例。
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
 * 获取应用版本号版本兼容的方法。
 */
public fun PackageInfo.getVersionCode(): Long {
    return PackageInfoCompat.getLongVersionCode(this)
}

/**
 * 获取应用程序的版本字符串 (例如 `1.0.0(1)`)。
 *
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
 * 获取应用程序的目标版本字符串 (例如 `API 30`)。
 *
 * @return 目标 SDK 版本字符串
 */
public fun PackageInfo.getTargetApiString(): String {
    return runCatching {
        safeApplicationInfo.targetSdkVersion.toString()
    }.getOrDefault("?")
}

/**
 * 获取应用程序的 compileSdkVersion。
 *
 * @return compileSdkVersion 字符串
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
 * 获取应用的声明权限列表。
 */
public fun PackageInfo.getPermissionsList(): List<String> {
    return requestedPermissions?.toList() ?: emptyList()
}

/**
 * 获取应用程序的包大小（包含 base 与 split APK）。
 *
 * @param includeSplits 是否包含拆分 APK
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
 * 获取应用的可视化标签名称。
 */
public fun PackageInfo.getAppName(pm: PackageManager): String? = applicationInfo?.loadLabel(pm)?.toString()

public const val PREINSTALLED_TIMESTAMP: Long = 1230768000000 // 2009-01-01 08:00:00 GMT+8

/**
 * 是否是系统预装应用。
 */
public fun PackageInfo.isPreinstalled(): Boolean {
    return lastUpdateTime <= PREINSTALLED_TIMESTAMP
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
    "riscv64" to "riscv64",
)

/**
 * 获取底层 ART 对该应用的 dexopt 编译优化状态（如 `[verify, quicken]`）。
 */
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
