package com.baimsg.android.compat

import android.content.pm.IPackageDataObserver
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking

/**
 * 用于接收应用数据与缓存清理结果的跨进程异步观察器。
 *
 * 1:1 对标 AppManager 的 [ClearDataObserver]，继承系统隐藏 AIDL 接口 [IPackageDataObserver.Stub]。
 * 内部结合底层监视器锁与 Kotlin 协程模型 [CompletableDeferred]，既完全兼容 Java 传统的
 * `wait()` / `notifyAll()` 阻塞契约与状态轮询，也原生支持协程非阻塞挂起等待。
 */
@Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
public class ClearDataObserver : IPackageDataObserver.Stub() {
    private val deferred = CompletableDeferred<Boolean>()

    private var mCompleted = false
    private var mSuccessful = false

    /**
     * 系统包管理器完成数据/缓存移除后的底层跨进程回调。
     *
     * @param packageName 目标清除数据的应用包名
     * @param succeeded 清除操作是否全部成功执行
     */
    override fun onRemoveCompleted(packageName: String?, succeeded: Boolean) {
        synchronized(this) {
            mCompleted = true
            mSuccessful = succeeded
            (this as java.lang.Object).notifyAll()
        }
        deferred.complete(succeeded)
    }

    /**
     * 查询清除操作是否已经完成响应。
     */
    public fun isCompleted(): Boolean {
        synchronized(this) {
            return mCompleted
        }
    }

    /**
     * 查询清除操作最终的执行结果是否成功。
     */
    public fun isSuccessful(): Boolean {
        synchronized(this) {
            return mSuccessful
        }
    }

    /**
     * 协程挂起等待系统回调完成，并返回清除是否成功。
     */
    public suspend fun await(): Boolean {
        return deferred.await()
    }

    /**
     * 同步阻塞当前线程直到系统回调完成，并返回清除是否成功。
     */
    public fun waitForFinish(): Boolean {
        return runBlocking { deferred.await() }
    }
}
