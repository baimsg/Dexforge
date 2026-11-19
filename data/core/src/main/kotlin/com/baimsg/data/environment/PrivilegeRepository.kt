package com.baimsg.data.environment

import android.app.Application
import com.baimsg.android.ipc.LocalServices
import com.baimsg.android.root.RootAccess
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.StateFlow

/**
 * Root 授权与特权 Binder 隧道（RootService）的统一入口。
 *
 * 表现层只通过本仓储感知与申请特权能力，不直接接触 libsu 与 [LocalServices]。
 */
@Inject
@SingleIn(AppScope::class)
public class PrivilegeRepository(
    private val application: Application,
) {

    /**
     * 特权 Binder 隧道是否已连接
     */
    public val rootServiceConnected: StateFlow<Boolean> = LocalServices.state

    /**
     * 当前进程是否已持有 Root 授权
     */
    public fun isRootGranted(): Boolean = RootAccess.isGranted()

    /**
     * 请求 Root 授权，授权成功后自动连接特权 Binder 隧道。
     *
     * @return 是否获得 Root 授权
     */
    public suspend fun requestRoot(): Boolean {
        val granted = RootAccess.request()
        if (granted) {
            LocalServices.bind(application)
        }
        return granted
    }

    /**
     * 已授权但隧道未连接时建立连接；未授权时不做任何事。
     */
    public suspend fun ensureRootServiceConnected() {
        if (RootAccess.isGranted() && !LocalServices.isAlive()) {
            LocalServices.bind(application)
        }
    }
}
