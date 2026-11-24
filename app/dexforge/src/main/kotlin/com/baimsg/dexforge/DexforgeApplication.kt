package com.baimsg.dexforge

import android.app.Application
import android.content.Context
import android.os.Build
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.baimsg.android.ipc.LocalServices
import com.baimsg.android.root.RootAccess
import com.baimsg.android.util.ContextUtils
import com.baimsg.dexforge.app.AppGraph
import dev.zacsweers.metro.createGraphFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.lsposed.hiddenapibypass.HiddenApiBypass

/**
 * Create by Baimsg on 2026/7/28
 *
 */
class DexforgeApplication : Application(), SingletonImageLoader.Factory {

    override fun newImageLoader(context: PlatformContext): ImageLoader = appGraph.imageLoader

    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            HiddenApiBypass.addHiddenApiExemptions("L")
        }
    }

    override fun onCreate() {
        super.onCreate()
        ContextUtils.setContext(this)

        // 统一初始化 Root 环境并配置 Global Mount Namespace
        RootAccess.init()

        com.baimsg.framework.mcp.service.McpForegroundService.serverController = appGraph.mcpServerController

        // 后台异步预热 RootService 特权连接
        CoroutineScope(Dispatchers.IO).launch {
            if (RootAccess.isGranted()) {
                LocalServices.bind(this@DexforgeApplication)
            }
        }
    }

    internal val appGraph: AppGraph by lazy {
        createGraphFactory<AppGraph.Factory>().crateAppGraph(
            this
        )
    }
}
