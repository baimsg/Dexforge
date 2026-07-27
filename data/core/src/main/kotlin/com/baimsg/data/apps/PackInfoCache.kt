package com.baimsg.data.apps

import android.content.pm.PackageInfo
import com.baimsg.android.compat.PackageManagerCompat

/**
 * Create by Baimsg on 2025/2/26
 *
 */
public object PackInfoCache {

    private val packageInfoMap by lazy {
        mutableMapOf<String, PackageInfo>()
    }

    public operator fun get(packageName: String): PackageInfo? = packageInfoMap.getOrElse(packageName) {
        runCatching {
            PackageManagerCompat.getPackageInfo(
                packageName = packageName, flags = PackageManagerCompat.ICON_FLAG, userId = 0
            ).also {
                packageInfoMap[packageName] = it
            }
        }.getOrNull()
    }

    public operator fun set(packageName: String, packageInfo: PackageInfo) {
        packageInfoMap[packageName] = packageInfo
    }
}