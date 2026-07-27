package com.baimsg.android.util

import android.content.Context
import android.content.pm.PackageManager

/** 通用的 Android 设备能力判断。 */
public object Utils {
    public fun isTv(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
    }
}
