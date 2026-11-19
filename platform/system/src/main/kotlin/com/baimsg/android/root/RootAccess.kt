package com.baimsg.android.root

import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logI
import com.baimsg.common.ktx.log.logW
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 通过设备上已有的 su 管理器请求 Root 权限。
 *
 * 这里不包含漏洞提权逻辑；是否授权由设备上的 Root 管理器决定。
 */
public object RootAccess {

    init {
        Shell.setDefaultBuilder(
            Shell.Builder.create()
                .setFlags(Shell.FLAG_MOUNT_MASTER)
                .setTimeout(15),
        )
    }

    /**
     * 显式初始化 RootAccess 环境，确保全局 Mount Namespace 标志生效。
     */
    public fun init() {
        logD("RootAccess initialized with FLAG_MOUNT_MASTER")
    }

    /**
     * 检查当前进程是否已经拥有 Root shell。
     */
    public fun isGranted(): Boolean = runCatching {
        val granted = Shell.getCachedShell()?.isRoot == true || Shell.isAppGrantedRoot() == true
        logD("Checking RootAccess.isGranted: $granted")
        granted
    }.getOrDefault(false)

    /**
     * 请求 Root 权限。libsu 会交给设备上的 su 管理器处理授权。
     */
    public suspend fun request(): Boolean = withContext(Dispatchers.IO) {
        logI("Requesting RootAccess via libsu...")
        val shell = runCatching { Shell.getShell() }.getOrNull()
        if (shell?.isRoot == true) {
            logI("RootAccess granted successfully")
            true
        } else {
            logW("RootAccess denied or shell is not root (isRoot=${shell?.isRoot})")
            // 关闭失败后缓存的非 Root shell，让用户点击重试时可以再次触发 su 授权。
            runCatching { shell?.close() }
            false
        }
    }
}
