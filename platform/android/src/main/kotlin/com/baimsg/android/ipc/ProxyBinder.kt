package com.baimsg.android.ipc

import android.os.IBinder
import android.os.IInterface
import android.os.Parcel
import android.os.RemoteException
import android.os.ServiceManager
import androidx.collection.ArrayMap
import java.io.FileDescriptor
import java.util.Collections

/**
 * Create by Baimsg on 2024/4/22
 *
 **/
internal class ProxyBinder(private val original: IBinder) : IBinder {

    companion object {
        const val PROXY_BINDER_TRANSACT_CODE = 2

        private val sServiceCache: MutableMap<String, IBinder> = Collections.synchronizedMap(ArrayMap())

        fun getService(serviceName: String): IBinder {
            return sServiceCache[serviceName]?.let {
                ProxyBinder(it)
            } ?: ServiceManager.getService(serviceName).let {
                sServiceCache[serviceName] = it
                ProxyBinder(it)
            }
        }

        fun getUnprivilegedService(serviceName: String): IBinder {
            return sServiceCache[serviceName]?.let {
                ProxyBinder(it)
            } ?: ServiceManager.getService(serviceName).let {
                sServiceCache[serviceName] = it
                it
            }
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
//        if (Ops.isPrivileged()) {
//            if (!Ops.isReallyPrivileged()) {
//                throw RemoteException("Root/ADB enabled but privileged service isn't alive.")
//            }
//            val newData = Parcel.obtain()
//            try {
//                newData.writeInterfaceToken(IRootServiceManager::class.java.getName())
//                newData.writeStrongBinder(original)
//                newData.writeInt(code)
//                newData.appendFrom(data, 0, data.dataSize())
//                // Transact via AMService
//                LocalServices.getAmService().asBinder()
//                    .transact(PROXY_BINDER_TRANSACT_CODE, newData, reply, flags)
//            } finally {
//                newData.recycle()
//            }
//            return true
//        }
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