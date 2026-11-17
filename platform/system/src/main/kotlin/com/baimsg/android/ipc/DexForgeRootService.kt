package com.baimsg.android.ipc

import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.Parcel
import android.os.Process
import android.os.RemoteException
import android.os.ServiceManager
import com.topjohnwu.superuser.ipc.RootService
import com.topjohnwu.superuser.nio.FileSystemManager

/**
 * DexForge 特权后台守护服务（Root 进程常驻端）。
 *
 * ## 设计原理与核心职责
 * 本服务基于 `libsu` 机制运行在独立的特权进程中（UID = 0 / Root）：
 * 1. **系统 Binder 调用代理（Proxy Tunnel）**：
 *    接收由客户端 [ProxyBinder] 打包发送的系统 Binder 事务（代码为 [ProxyBinder.PROXY_BINDER_TRANSACT_CODE]），
 *    在特权进程内解包并直接调用真实的系统服务（如 `IActivityManager`、`IPackageManager`）。
 *    由于调用发生于 Root 进程中，Linux 内核 Binder 驱动记录的 `callingUid` 始终为 0，
 *    从而绕过 Android `system_server` 的沙箱权限校验，支持直接执行强杀进程、冷启动、修改组件状态等特权操作。
 * 2. **特权文件系统服务桥接**：
 *    将 `libsu-nio` 的 [FileSystemManager] 服务 IBinder 暴露给客户端进程，
 *    使上层可通过强类型的 NIO 通道直接跨沙箱读写 `/data/data/<pkg>/` 或 `/data/misc/`，摆脱 Shell 命令行解析开销。
 */
public class DexForgeRootService : RootService() {

    private val binder: IDexForgeService.Stub = object : IDexForgeService.Stub() {
        override fun getUid(): Int {
            return Process.myUid()
        }

        override fun getService(serviceName: String?): IBinder? {
            if (serviceName.isNullOrEmpty()) return null
            return ServiceManager.getService(serviceName)
        }

        override fun getFileSystemService(): IBinder {
            return FileSystemManager.getService()
        }

        override fun onTransact(code: Int, data: Parcel, reply: Parcel?, flags: Int): Boolean {
            if (code == ProxyBinder.PROXY_BINDER_TRANSACT_CODE) {
                data.enforceInterface(IRootServiceManager.DESCRIPTOR)
                transactRemote(data, reply)
                return true
            }
            return super.onTransact(code, data, reply, flags)
        }

        /**
         * 解包并在特权进程中转发执行底层 Binder 事务。
         *
         * @param data 客户端封包数据，包含目标 Binder 句柄、事务码、Flags 以及真实参数 Parcel
         * @param reply 服务端执行后写入的响应 Parcel
         */
        private fun transactRemote(data: Parcel, reply: Parcel?) {
            val targetBinder = data.readStrongBinder() ?: return
            val targetCode = data.readInt()
            val targetFlags = data.readInt()

            val newData = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Parcel.obtain(targetBinder)
            } else {
                Parcel.obtain()
            }

            try {
                newData.appendFrom(data, data.dataPosition(), data.dataAvail())
                val clearId = Binder.clearCallingIdentity()
                try {
                    targetBinder.transact(targetCode, newData, reply, targetFlags)
                } finally {
                    Binder.restoreCallingIdentity(clearId)
                }
            } catch (e: RemoteException) {
                throw e
            } catch (t: Throwable) {
                throw RemoteException(t.message).initCause(t) as RemoteException
            } finally {
                newData.recycle()
            }
        }
    }

    override fun onBind(intent: Intent): IBinder {
        return binder
    }
}
