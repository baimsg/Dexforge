package com.baimsg.android.root

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 通过设备上已有的 su 管理器请求 Root 权限。
 *
 * 这里不包含漏洞提权逻辑；是否授权由设备上的 Root 管理器决定。
 */
public object RootAccess {

    /**
     * 检查当前进程是否已经拥有 Root shell。
     */
    public fun isGranted(): Boolean = runCatching {
        Shell.getCachedShell()?.isRoot == true || Shell.isAppGrantedRoot() == true
    }.getOrDefault(false)

    /**
     * 请求 Root 权限。libsu 会交给设备上的 su 管理器处理授权。
     */
    public suspend fun request(): Boolean = withContext(Dispatchers.IO) {
        val shell = runCatching { Shell.getShell() }.getOrNull()
        if (shell?.isRoot == true) {
            true
        } else {
            // 关闭失败后缓存的非 Root shell，让用户点击重试时可以再次触发 su 授权。
            runCatching { shell?.close() }
            false
        }
    }
}
