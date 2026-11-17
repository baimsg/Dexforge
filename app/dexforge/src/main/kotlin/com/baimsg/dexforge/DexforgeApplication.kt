package com.baimsg.dexforge

import android.app.Application
import android.os.Build
import com.baimsg.dexforge.app.AppGraph
import dev.zacsweers.metro.createGraphFactory
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * Create by Baimsg on 2026/7/28
 *
 */
class DexforgeApplication : Application() {

    override fun onCreate() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.addHiddenApiExemptions("")
        }
        super.onCreate()
        com.baimsg.feature.mcp.service.McpForegroundService.serverController = appGraph.mcpServerController
    }

    internal val appGraph: AppGraph by lazy {
        createGraphFactory<AppGraph.Factory>().crateAppGraph(
            this
        )
    }


}
