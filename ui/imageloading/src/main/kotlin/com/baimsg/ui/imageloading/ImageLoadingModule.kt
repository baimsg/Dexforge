@file:Suppress("unused")

package com.baimsg.ui.imageloading

import android.app.Application
import coil3.ImageLoader
import com.baimsg.common.app.ApplicationInfo
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2026/3/17
 *
 */
@Module
@Configuration("ui")
public object ImageLoadingModule {

    @Singleton
    internal fun provideImageLoader(
        application: Application,
        @Provided applicationInfo: ApplicationInfo
    ): ImageLoader = newImageLoader(
        context = application,
        interceptors = emptyList(),
        applicationInfo = applicationInfo
    )
}
