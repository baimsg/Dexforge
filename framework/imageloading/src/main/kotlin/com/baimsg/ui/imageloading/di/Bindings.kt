package com.baimsg.ui.imageloading.di

import android.app.Application
import coil3.ImageLoader
import com.baimsg.common.app.ApplicationInfo
import com.baimsg.ui.imageloading.newImageLoader
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

@BindingContainer
public object ImageLoadingBindings {

    @Provides
    @SingleIn(AppScope::class)
    internal fun provideImageLoader(
        application: Application,
        applicationInfo: ApplicationInfo,
    ): ImageLoader = newImageLoader(
        context = application,
        interceptors = emptyList(),
        applicationInfo = applicationInfo,
    )
}
