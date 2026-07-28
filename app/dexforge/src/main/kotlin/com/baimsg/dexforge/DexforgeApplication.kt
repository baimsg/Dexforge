package com.baimsg.dexforge

import android.app.Application
import com.baimsg.dexforge.app.AppGraph
import dev.zacsweers.metro.createGraphFactory

/**
 * Create by Baimsg on 2026/7/28
 *
 */
class DexforgeApplication : Application() {

    internal val appGraph: AppGraph by lazy {
        createGraphFactory<AppGraph.Factory>().crateAppGraph(
            this
        )
    }


}