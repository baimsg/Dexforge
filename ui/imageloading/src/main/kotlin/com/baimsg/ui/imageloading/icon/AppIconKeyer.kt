package com.baimsg.ui.imageloading.icon

import android.content.pm.PackageInfo
import coil3.key.Keyer
import coil3.request.Options
import me.zhanghai.android.appiconloader.AppIconLoader

/**
 * Create by Baimsg on 2024/12/26
 *
 */
public class AppIconKeyer : Keyer<PackageInfo> {
    override fun key(data: PackageInfo, options: Options): String {
        return AppIconLoader.getIconKey(data, options.context)
    }
}