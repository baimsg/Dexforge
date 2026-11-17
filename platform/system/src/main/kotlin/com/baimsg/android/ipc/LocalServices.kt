package com.baimsg.android.ipc

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.RemoteException
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logW
import com.topjohnwu.superuser.ipc.RootService
import com.topjohnwu.superuser.nio.FileSystemManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.time.Duration.Companion.milliseconds

/**
 * 客户端特权服务连接与生命周期协调器（Local Services Coordinator）。
 *
 * ## 职责与机制
 * 1. 管理 Dexforge 主应用进程与后台独立 Root 守护进程 [DexForgeRootService] 的绑定与解绑；
 * 2. 对外暴露响应式状态流 [state] 与同步查询接口 [isAlive]；
 * 3. 缓存并提供 [IDexForgeService] 与特权 NIO [FileSystemManager] 单例；
 * 4. 监听 Binder 死亡事件（[IBinder.DeathRecipient]），在特权进程异常终止时自动清理状态并通知上层重连。
 */
public object LocalServices {

    private val lock = Any()
    private val _state = MutableStateFlow(false)

    /** 特权服务当前连接状态的响应式数据流 */
    public val state: StateFlow<Boolean> = _state.asStateFlow()

    private var activeBinder: IBinder? = null
    private var rootService: IDexForgeService? = null
    private var fileSystemManager: FileSystemManager? = null
    private val isBinding = AtomicBoolean(false)

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            logD("DexForgeRootService onServiceConnected: $name")
            if (service == null) {
                onServiceLost()
                return
            }

            synchronized(lock) {
                activeBinder = service
                rootService = IDexForgeService.Stub.asInterface(service)
                runCatching {
                    val fsBinder = rootService?.fileSystemService
                    if (fsBinder != null) {
                        fileSystemManager = FileSystemManager.getRemote(fsBinder)
                    }
                }.onFailure {
                    logW("Failed to initialize remote FileSystemManager: ${it.message}")
                }
            }

            try {
                service.linkToDeath({
                    logW("DexForgeRootService died unexpectedly!")
                    onServiceLost()
                }, 0)
            } catch (e: RemoteException) {
                logE("Failed to linkToDeath on root service binder: ${e.message}")
                onServiceLost()
                return
            }

            _state.value = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            logD("DexForgeRootService onServiceDisconnected: $name")
            onServiceLost()
        }

        override fun onBindingDied(name: ComponentName?) {
            logW("DexForgeRootService onBindingDied: $name")
            onServiceLost()
        }

        override fun onNullBinding(name: ComponentName?) {
            logE("DexForgeRootService onNullBinding: $name")
            onServiceLost()
        }
    }

    private fun onServiceLost() {
        synchronized(lock) {
            activeBinder = null
            rootService = null
            fileSystemManager = null
        }
        _state.value = false
        isBinding.set(false)
    }

    /**
     * 判断当前特权服务是否处于活跃可用状态。
     */
    public fun isAlive(): Boolean {
        val binder = synchronized(lock) { activeBinder }
        return binder != null && binder.isBinderAlive && binder.pingBinder()
    }

    /**
     * 获取当前连接的特权服务接口句柄。
     *
     * @return 若已连接返回 [IDexForgeService]，否则返回 `null`
     */
    public fun getService(): IDexForgeService? {
        return synchronized(lock) {
            if (isAlive()) rootService else null
        }
    }

    /**
     * 获取当前连接的特权文件系统管理器。
     *
     * @return 若已连接且文件系统就绪返回 [FileSystemManager]，否则返回 `null`
     */
    public fun getFileSystemManager(): FileSystemManager? {
        return synchronized(lock) {
            if (isAlive()) fileSystemManager else null
        }
    }

    /**
     * 异步发起对 [DexForgeRootService] 的绑定。
     *
     * @param context 应用程序上下文
     * @param timeoutMs 绑定最长等待超时时间（默认 5000 毫秒）
     * @return 是否成功建立连接并获取特权 Binder
     */
    public suspend fun bind(context: Context, timeoutMs: Long = 5000L): Boolean {
        if (isAlive()) return true
        if (!isBinding.compareAndSet(false, true)) {
            // 正在绑定中，等待状态变更
            return withTimeoutOrNull(timeoutMs.milliseconds) {
                state.collect { if (it) return@collect }
                true
            } ?: isAlive()
        }

        val intent = Intent(context, DexForgeRootService::class.java)

        return try {
            withTimeoutOrNull(timeoutMs.milliseconds) {
                suspendCancellableCoroutine { continuation ->
                    val listener: (Boolean) -> Unit = { connected ->
                        if (connected && continuation.isActive) {
                            continuation.resume(true)
                        }
                    }

                    // 启动异步绑定
                    RootService.bind(intent, connection)

                    // 快速轮询检查一次当前状态
                    if (isAlive()) {
                        if (continuation.isActive) continuation.resume(true)
                    } else {
                        // 挂起等待连接成功
                        continuation.invokeOnCancellation {
                            // 取消处理
                        }
                    }
                }
            } ?: isAlive()
        } finally {
            isBinding.set(false)
        }
    }

    /**
     * 主动断开与特权守护进程的连接并回收资源。
     *
     * @param context 应用程序上下文
     */
    public fun unbind(context: Context) {
        synchronized(lock) {
            runCatching {
                RootService.unbind(connection)
            }
            onServiceLost()
        }
    }
}
