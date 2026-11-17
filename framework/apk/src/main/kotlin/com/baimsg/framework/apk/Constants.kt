package com.baimsg.framework.apk

import android.content.res.Resources
import android.util.DisplayMetrics

/**
 * Create by Baimsg on 2024/12/19
 *
 */
public object Constants {
    public const val ARMEABI_V7A: String = "armeabi_v7a"
    public const val ARM64_V8A: String = "arm64_v8a"
    public const val X86: String = "x86"
    public const val X86_64: String = "x86_64"

    public const val LDPI: String = "ldpi"
    public const val MDPI: String = "mdpi"
    public const val TVDPI: String = "tvdpi"
    public const val HDPI: String = "hdpi"
    public const val XHDPI: String = "xhdpi"
    public const val XXHDPI: String = "xxhdpi"
    public const val XXXHDPI: String = "xxxhdpi"

    public var ALL_ABIS: Map<String, String> = mapOf(
        ARMEABI_V7A to VMRuntime.ABI_ARMEABI_V7A,
        ARM64_V8A to VMRuntime.ABI_ARM64_V8A,
        X86 to VMRuntime.ABI_X86,
        X86_64 to VMRuntime.ABI_X86_64,
    )

    public val DENSITY_NAME_TO_DENSITY: Map<String, Int> = mapOf(
        LDPI to DisplayMetrics.DENSITY_LOW,
        MDPI to DisplayMetrics.DENSITY_MEDIUM,
        TVDPI to DisplayMetrics.DENSITY_TV,
        HDPI to DisplayMetrics.DENSITY_HIGH,
        XHDPI to DisplayMetrics.DENSITY_XHIGH,
        XXHDPI to DisplayMetrics.DENSITY_XXHIGH,
        XXXHDPI to DisplayMetrics.DENSITY_XXXHIGH,

        )

    public var DEVICE_DENSITY: Int = Resources.getSystem().displayMetrics.densityDpi


}