package com.baimsg.android.util

import android.annotation.SuppressLint
import android.miui.AppOpsUtils
import android.os.Build
import android.os.SystemProperties
import android.text.TextUtils
import com.baimsg.android.model.MiuiVersionInfo

/**
 * Create by Baimsg on 2023/12/9
 *
 **/
public object MiuiUtils {

    private var sMiuiVersionInfo: MiuiVersionInfo? = null

    @JvmStatic
    public   fun isMiui(): Boolean {
        return !TextUtils.isEmpty(SystemProperties.get("ro.miui.ccui.version.name", ""))
    }

    @JvmStatic
    public   fun getMiuiVersionInfo(): MiuiVersionInfo? {
        sMiuiVersionInfo?.let {
            return it
        }
        if (!isMiui()) {
            return null
        }
        var versionString = Build.VERSION.INCREMENTAL
        if (TextUtils.isDigitsOnly(versionString)) {
            return MiuiVersionInfo(versionString, null, true).also { sMiuiVersionInfo = it }
        }
        check(versionString.startsWith("V")) { "Stable version must begin with `V`" }
        versionString = versionString.substring(1)
        var firstNoDigitIndex = 0
        for (c in versionString) {
            if (c !in '0'..'9' && c != '.') {
                break
            }
            firstNoDigitIndex++
        }
        return MiuiVersionInfo(
            versionString.substring(0, firstNoDigitIndex - 1),
            versionString.substring(firstNoDigitIndex),
            false
        ).also {
            sMiuiVersionInfo = it
        }
    }

    private fun parseVersionIntoParts(version: String): IntArray {
        return runCatching {
            val versionParts = version.split(".").dropLastWhile { it.isEmpty() }
                .toTypedArray()
            val intVersionParts = IntArray(versionParts.size)
            for (i in versionParts.indices) {
                intVersionParts[i] = versionParts[i].toInt()
            }
            intVersionParts
        }.getOrDefault(intArrayOf(-1))
    }

    /**
     * @return 如果版本相等则为 0；如果 ver1 低于 ver2，则值小于 0；如果 ver1 高于 ver2，则值大于 0
     */
    private fun compareVersions(version1: String, version2: String): Int {
        if (version1 == version2) {
            return 0
        }
        val version1Parts = parseVersionIntoParts(version1)
        val version2Parts = parseVersionIntoParts(version2)
        for (i in version2Parts.indices) {
            if (i >= version1Parts.size) return -1
            if (version1Parts[i] < version2Parts[i]) return -1
            if (version1Parts[i] > version2Parts[i]) return 1
        }
        return 1
    }

    @JvmStatic
   public fun isActualMiuiVersionAtLeast(targetVersion: String, targetVersionBeta: String): Boolean {
        val actualVersionInfo = getMiuiVersionInfo()
            ?: // Not MIUI
            return false
        val sourceVersion = actualVersionInfo.getMiuiVersion()
            ?: // Beta versions do not have MIUI version string.
            // Compare beta versions
            return compareVersions(actualVersionInfo.version, targetVersionBeta) >= 0
        // This is a stable version
        return compareVersions(sourceVersion, targetVersion) >= 0
    }

    @SuppressLint("PrivateApi")
    @JvmStatic
  public  fun isMiuiOptimizationDisabled(): Boolean {
        // ApplicationPackageManager#isXOptMode()
        return if (!SystemProperties.getBoolean(
                "persist.sys.miui_optimization", "1" != SystemProperties.get("ro.miui.cts", "0")
            )
        ) {
            true
        } else runCatching {
            AppOpsUtils.isXOptMode()
        }.getOrDefault(false)
    }
}
