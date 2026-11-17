package com.baimsg.android.compat

import android.content.pm.IPackageDataObserver

/**
 * 用于接收应用数据与缓存清理结果的跨进程异步观察器。
 *
 * ## 职责与机制
 * 实现 Android 系统包管理私有 AIDL 接口 [IPackageDataObserver.Stub]。
 * 当调用 [PackageManagerCompat.clearApplicationUserData] 或 [PackageManagerCompat.deleteApplicationCacheFilesAsUser] 时，
 * 操作系统包管理器（`PackageManagerService`）会在后台工作线程中执行真实文件与数据库清理，
 * 操作完成后跨进程回调本观察者的 [onRemoveCompleted] 方法。
 *
 * 本类内部通过对象监视器锁（`synchronized`）提供线程安全的状态标记读取。
 */
public class ClearDataObserver : IPackageDataObserver.Stub() {
    private var mCompleted = false
    private var mSuccessful = false

    /**
     * 系统包管理器完成数据/缓存移除后的底层跨进程回调。
     *
     * @param packageName 目标清除数据的应用包名
     * @param succeeded 清除操作是否全部成功执行
     */
    override fun onRemoveCompleted(packageName: String, succeeded: Boolean) {
        synchronized(this) {
            mCompleted = true
            mSuccessful = succeeded
        }
    }

    /**
     * 查询清除操作是否已经完成响应。
     *
     * @return 如果系统已回调 [onRemoveCompleted] 则返回 true，仍处于处理中返回 false
     */
    public fun isCompleted(): Boolean {
        synchronized(this) {
            return mCompleted
        }
    }

    /**
     * 查询清除操作最终的执行结果是否成功。
     *
     * @return 清除完全成功返回 true；执行失败或尚未完成返回 false
     */
    public fun isSuccessful(): Boolean {
        synchronized(this) {
            return mSuccessful
        }
    }
}
