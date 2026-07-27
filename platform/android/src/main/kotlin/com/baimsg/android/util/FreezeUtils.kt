package com.baimsg.android.util

import android.content.pm.ApplicationInfo
import android.os.Build
import com.baimsg.android.compat.ApplicationInfoCompat

/**
 * Create by Baimsg on 2023/12/8
 *
 **/
public object FreezeUtils {

    public fun isFrozen(applicationInfo: ApplicationInfo?): Boolean {
        applicationInfo ?: return true
        // 如果以下操作之一返回 true，则应用程序将被冻结：暂停、禁用或隐藏
        if (!applicationInfo.enabled) {
            return true
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && applicationInfo.flags and ApplicationInfo.FLAG_SUSPENDED != 0) {
            true
        } else ApplicationInfoCompat.getPrivateFlags(applicationInfo) and ApplicationInfoCompat.PRIVATE_FLAG_HIDDEN != 0
    }
}