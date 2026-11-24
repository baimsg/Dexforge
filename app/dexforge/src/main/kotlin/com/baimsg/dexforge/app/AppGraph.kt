package com.baimsg.dexforge.app

import android.app.Application
import android.content.pm.ApplicationInfo
import coil3.ImageLoader
import com.baimsg.android.pm.getVersionCode
import com.baimsg.data.theme.ThemeDataSource
import com.baimsg.database.di.DatabaseBindings
import com.baimsg.datastore.di.DataStoreBindings
import com.baimsg.ui.imageloading.di.ImageLoadingBindings
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.ui.Ui
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import com.baimsg.common.app.ApplicationInfo as SelfApplicationInfo

/**
 * Create by Baimsg on 2026/7/28
 *
 */
@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        DataStoreBindings::class,
        DatabaseBindings::class,
        ImageLoadingBindings::class,
    ],
)
internal interface AppGraph {

    val circuit: Circuit
    val initialScreenResolver: InitialScreenResolver
    val imageLoader: ImageLoader

    val themeDataSource: ThemeDataSource
    val mcpServerController: com.baimsg.framework.mcp.server.McpServerController

    @Provides
    @SingleIn(AppScope::class)
    fun provideApplicationInfo(application: Application): SelfApplicationInfo {
        val packageInfo = runCatching {
            application.packageManager.getPackageInfo(application.packageName, 0)
        }.getOrNull()
        val isDebug = (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        return SelfApplicationInfo(
            packageName = application.packageName,
            debugBuild = isDebug,
            versionName = packageInfo?.versionName.orEmpty(),
            versionCode = packageInfo?.getVersionCode() ?: 0,
            cachePath = { application.cacheDir.canonicalPath },
            filePath = { application.filesDir.canonicalPath },
        )
    }

    @DependencyGraph.Factory
    fun interface Factory {
        fun crateAppGraph(
            @Provides context: Application,
        ): AppGraph
    }
}

@ContributesTo(AppScope::class)
internal interface CircuitProviders {
    @Multibinds
    fun presenterFactories(): Set<Presenter.Factory>

    @Multibinds
    fun uiFactories(): Set<Ui.Factory>

    @Provides
    @SingleIn(AppScope::class)
    fun provideCircuit(
        presenterFactories: Set<Presenter.Factory>,
        uiFactories: Set<Ui.Factory>,
    ): Circuit = Circuit.Builder()
        .addPresenterFactories(presenterFactories)
        .addUiFactories(uiFactories)
        .build()
}
