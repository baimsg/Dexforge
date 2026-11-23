package com.baimsg.dexforge.app

import android.app.Application
import com.baimsg.data.theme.ThemeDataSource
import com.baimsg.database.di.DatabaseBindings
import com.baimsg.datastore.di.DataStoreBindings
import com.slack.circuit.foundation.Circuit
import com.slack.circuit.runtime.presenter.Presenter
import com.slack.circuit.runtime.ui.Ui
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Multibinds
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * Create by Baimsg on 2026/7/28
 *
 */
@DependencyGraph(
    scope = AppScope::class,
    bindingContainers = [
        DataStoreBindings::class,
        DatabaseBindings::class,
    ],
)
internal interface AppGraph {

    val circuit: Circuit
    val initialScreenResolver: InitialScreenResolver

    val themeDataSource: ThemeDataSource
    val mcpServerController: com.baimsg.framework.mcp.server.McpServerController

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
