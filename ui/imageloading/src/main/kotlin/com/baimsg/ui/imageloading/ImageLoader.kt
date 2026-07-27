package com.baimsg.ui.imageloading

import android.content.res.Resources
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.intercept.Interceptor
import coil3.memory.MemoryCache
import coil3.util.DebugLogger
import com.baimsg.common.app.ApplicationInfo
import com.baimsg.ui.imageloading.icon.AppIconFetcher
import com.baimsg.ui.imageloading.icon.AppIconKeyer
import okio.Path.Companion.toPath

internal fun newImageLoader(
    context: PlatformContext,
    interceptors: List<Interceptor>,
    applicationInfo: ApplicationInfo,
): ImageLoader {
    return ImageLoader.Builder(context)
        .components {
            add(AppIconKeyer())
            add(AppIconFetcher.Factory(128.dp, false, context))
            interceptors.forEach(::add)
        }
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, percent = 0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(applicationInfo.cachePath().toPath().resolve("images"))
                .build()
        }
        .apply {
            if (applicationInfo.debugBuild) {
                logger(DebugLogger())
            }
        }
        .build()
}

private val Number.dp: Int get() = (toInt() * Resources.getSystem().displayMetrics.density).toInt()


