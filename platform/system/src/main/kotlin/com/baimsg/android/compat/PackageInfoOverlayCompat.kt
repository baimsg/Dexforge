package com.baimsg.android.compat

import android.content.pm.PackageInfo
import android.content.pm.PackageInfoHidden
import android.os.Build
import dev.rikka.tools.refine.Refine

/**
 * 针对 [PackageInfo] 隐藏字段与 RRO 覆盖层（Overlay）特性的兼容提取层。
 */
@Suppress("DEPRECATION")
public object PackageInfoOverlayCompat {

    /**
     * 获取目标覆盖层应用所挂载的目标宿主应用包名。
     */
    @JvmStatic
    public fun getOverlayTarget(packageInfo: PackageInfo): String? {
        return Refine.unsafeCast<PackageInfoHidden>(packageInfo).overlayTarget
    }

    /**
     * 获取覆盖层中声明的目标可覆盖集合名称（Android 10+, API 29）。
     */
    @JvmStatic
    public fun getTargetOverlayableName(packageInfo: PackageInfo): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return Refine.unsafeCast<PackageInfoHidden>(packageInfo).targetOverlayableName
        }
        return null
    }

    /**
     * 获取覆盖层所属的类别标签（Android 9.0+, API 28）。
     */
    @JvmStatic
    public fun getOverlayCategory(packageInfo: PackageInfo): String? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return Refine.unsafeCast<PackageInfoHidden>(packageInfo).overlayCategory
        }
        return null
    }

    /**
     * 获取覆盖层在相同目标应用下的加载优先级序号（数值越大优先级越高）。
     */
    @JvmStatic
    public fun getOverlayPriority(packageInfo: PackageInfo): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return Refine.unsafeCast<PackageInfoHidden>(packageInfo).overlayPriority
        }
        return 0
    }

    /**
     * 判断当前覆盖层包是否为静态覆盖层（静态覆盖层不可在运行时动态启用或停用）。
     */
    @JvmStatic
    public fun isStaticOverlayPackage(packageInfo: PackageInfo): Boolean {
        val info: PackageInfoHidden = Refine.unsafeCast(packageInfo)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            return try {
                info.isStaticOverlayPackage()
            } catch (t: Throwable) {
                true
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val staticFlag = try {
                info.isStaticOverlay
            } catch (t: Throwable) {
                null
            }
            return staticFlag ?: ((info.overlayFlags and PackageInfoHidden.FLAG_OVERLAY_STATIC) != 0)
        }
        return true
    }
}

/**
 * 兼容 AppManager 历史命名 [PackageInfoCompat2]。
 */
@Deprecated(
    message = "请使用更具语义的 PackageInfoOverlayCompat",
    replaceWith = ReplaceWith("PackageInfoOverlayCompat"),
)
public typealias PackageInfoCompat2 = PackageInfoOverlayCompat
