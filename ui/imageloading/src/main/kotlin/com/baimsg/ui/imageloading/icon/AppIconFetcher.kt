package com.baimsg.ui.imageloading.icon

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import androidx.annotation.Px
import coil3.ImageLoader
import coil3.asImage
import coil3.decode.DataSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.ImageFetchResult
import coil3.request.Options
import me.zhanghai.android.appiconloader.AppIconLoader

/**
 * Create by Baimsg on 2024/12/26
 *
 */
public class AppIconFetcher(
    private val options: Options,
    private val loader: AppIconLoader,
    private val applicationInfo: ApplicationInfo
) : Fetcher {

    override suspend fun fetch(): FetchResult {
        return ImageFetchResult(
            image = loader.loadIcon(applicationInfo).asImage(),
            isSampled = true,
            dataSource = DataSource.DISK
        )
    }

    public class Factory(@Px iconSize: Int, shrinkNonAdaptiveIcons: Boolean, context: Context) :
        Fetcher.Factory<PackageInfo> {
        private val appIconLoader: AppIconLoader = AppIconLoader(iconSize, shrinkNonAdaptiveIcons, context.applicationContext)

        override fun create(data: PackageInfo, options: Options, imageLoader: ImageLoader): Fetcher? {
            return data.applicationInfo?.let {
                AppIconFetcher(options, appIconLoader, it)
            }
        }
    }
}
