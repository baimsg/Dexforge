package com.baimsg.android.ipc

import android.os.Build
import android.os.IBinder
import android.os.IInterface
import android.os.Parcel
import android.os.RemoteException
import android.os.ServiceManager
import androidx.collection.ArrayMap
import java.io.FileDescriptor
import java.util.Collections

/**
 * 跨进程 Binder 代理与特权调用中间件（Proxy Binder）。
 *
 * ## 原理与路由机制
 * 1. 包装真实的系统服务 [IBinder]；
 * 2. 当 [LocalServices.isAlive] 为 true 时，将 [transact] 调用重新封包为 [PROXY_BINDER_TRANSACT_CODE]，
 *    中转交由运行在 Root (UID 0) 环境下的 [DexForgeRootService] 执行，实现真正的特权提升；
 * 3. 当特权服务未连接时，作为安全后备直接调用目标 Binder 的本地普通 transact。
 */
public class ProxyBinder(private val original: IBinder) : IBinder {

    public companion object {
        public const val PROXY_BINDER_TRANSACT_CODE: Int = 2

        private val sServiceCache: MutableMap<String, IBinder> = Collections.synchronizedMap(ArrayMap())

        private fun getServiceInternal(serviceName: String): IBinder {
            var binder: IBinder? = runCatching { ServiceManager.getService(serviceName) }.getOrNull()
            if (LocalServices.isAlive() && binder == null) {
                runCatching {
                    binder = LocalServices.getService()?.getService(serviceName)
                }
            }
            return checkNotNull(binder) { "Service couldn't be found: $serviceName" }
        }

        public fun getService(serviceName: String): IBinder {
            val binder = sServiceCache[serviceName] ?: getServiceInternal(serviceName).also {
                sServiceCache[serviceName] = it
            }
            return ProxyBinder(binder)
        }

        public fun getUnprivilegedService(serviceName: String): IBinder {
            val binder = sServiceCache[serviceName] ?: getServiceInternal(serviceName).also {
                sServiceCache[serviceName] = it
            }
            return binder
        }
    }

    override fun getInterfaceDescriptor(): String? {
        return try {
            original.interfaceDescriptor
        } catch (e: RemoteException) {
            throw IllegalStateException(e.javaClass.simpleName, e)
        }
    }

    override fun pingBinder(): Boolean = original.pingBinder()

    override fun isBinderAlive(): Boolean = original.isBinderAlive

    override fun queryLocalInterface(p0: String): IInterface? = null

    override fun dump(fd: FileDescriptor, args: Array<out String>?) {
        try {
            original.dump(fd, args)
        } catch (e: RemoteException) {
            throw IllegalStateException(e.javaClass.simpleName, e)
        }
    }

    override fun dumpAsync(fd: FileDescriptor, args: Array<out String>?) {
        try {
            original.dumpAsync(fd, args)
        } catch (e: RemoteException) {
            throw IllegalStateException(e.javaClass.simpleName, e)
        }
    }

    override fun transact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
        if (LocalServices.isAlive()) {
            val rootService = LocalServices.getService()
            if (rootService != null) {
                val targetBinder = rootService.asBinder()
                val newData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Parcel.obtain(targetBinder)
                } else {
                    Parcel.obtain()
                }

                try {
                    newData.writeInterfaceToken(IRootServiceManager.DESCRIPTOR)
                    newData.writeStrongBinder(original)
                    newData.writeInt(code)
                    newData.writeInt(flags)
                    newData.appendFrom(data, 0, data.dataSize())

                    targetBinder.transact(PROXY_BINDER_TRANSACT_CODE, newData, reply, 0)
                } finally {
                    newData.recycle()
                }
                return true
            }
        }
        // 运行非特权代码作为后备方法
        return original.transact(code, data, reply, flags)
    }

    override fun linkToDeath(recipient: IBinder.DeathRecipient, flags: Int) {
        try {
            original.linkToDeath(recipient, flags)
        } catch (e: RemoteException) {
            throw IllegalStateException(e.javaClass.simpleName, e)
        }
    }

    override fun unlinkToDeath(recipient: IBinder.DeathRecipient, flags: Int): Boolean =
        original.unlinkToDeath(recipient, flags)
}
