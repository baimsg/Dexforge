package com.baimsg.dexforge.app

import android.app.Application
import androidx.lifecycle.ViewModel
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.android.MetroAppComponentProviders
import dev.zacsweers.metrox.viewmodel.ManualViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelAssistedFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import kotlin.reflect.KClass

/**
 * Create by Baimsg on 2026/7/28
 *
 */
@DependencyGraph(AppScope::class)
internal interface AppGraph :
    ViewModelGraph,
    MetroAppComponentProviders {

    val metroVmf: MetroViewModelFactory

    @DependencyGraph.Factory
    fun interface Factory {

        fun crateAppGraph(
            @Provides context: Application
        ): AppGraph
    }
}

@ContributesTo(AppScope::class)
@SingleIn(AppScope::class)
@Inject
internal class MyViewModelFactory(
    override val assistedFactoryProviders: Map<KClass<out ViewModel>, () -> ViewModelAssistedFactory>,
    override val manualAssistedFactoryProviders: Map<KClass<out ManualViewModelAssistedFactory>, () -> ManualViewModelAssistedFactory>,
    override val viewModelProviders: Map<KClass<out ViewModel>, () -> ViewModel>
) : MetroViewModelFactory()