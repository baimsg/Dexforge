package com.baimsg.android.compat

import android.annotation.SuppressLint
import android.os.Build
import android.os.IBinder
import android.os.IBinderHidden
import android.os.RemoteException
import android.os.ResultReceiver
import android.os.ShellCallback
import androidx.annotation.RequiresApi
import dev.rikka.tools.refine.Refine
import java.io.FileDescriptor

/**
 * Android 底层 [IBinder] 通信与服务交互的跨版本兼容适配层。
 *
 * 1:1 严格对标移植自 AppManager 的 [BinderCompat]。
 *
 * ## 职责与机制
 * 提供跨 Android 版本的 Binder 私有接口调用支持，尤其是系统服务底层的 `shellCommand` 协议执行：
 * - **Android 7.0 (Nougat, API 24)**：Google 引入原生 `shellCommand` 接口（5 参数签名），用于替代高开销的 `Runtime.getRuntime().exec("am/pm ...")`；
 * - **Android 8.0 (Oreo, API 26+)**：接口签名扩展增加了 [ShellCallback] 回调（6 参数签名），支持主叫端 Shell 环境与服务端交互；
 * - 借助 Hidden API Refine（[Refine.unsafeCast]），将公开的 [IBinder] 桥接转为隐藏的 [IBinderHidden] 实现透明跨版本派发。
 */
@SuppressLint("ObsoleteSdkInt")
@Suppress("DEPRECATION")
public object BinderCompat {

    /**
     * 在指定的系统服务 Binder 对象上直接执行 Shell 命令行指令。
     *
     * 该机制直接通过 Binder IPC 事务（`SHELL_COMMAND_TRANSACTION`）将命令发送到系统服务的 `onShellCommand` 处理器，
     * 执行过程可以是同步或异步；底层服务端命令执行完成后必须回调 [resultReceiver] 传递执行退出码（Result Code）。
     *
     * @param binder 承载 Shell 调用的目标系统服务 Binder 实例（例如 ActivityManager 或 PackageManager 的底层服务）
     * @param in 用于向 Shell 命令输送标准输入（stdin）的原始文件描述符 [FileDescriptor]
     * @param out 用于捕获 Shell 命令标准输出（stdout）的原始文件描述符 [FileDescriptor]
     * @param err 用于捕获 Shell 命令错误输出（stderr）的原始文件描述符 [FileDescriptor]
     * @param args 命令行参数数组（例如 `["dump", "package", "com.example"]`）
     * @param shellCallback 允许服务端向主叫 Shell 发送反向操作请求的可选回调 [ShellCallback]（Android 8.0+ 支持；低于 8.0 会自动忽略）
     * @param resultReceiver 命令执行完毕后的状态通知接收器 [ResultReceiver]，返回最终的进程退出码
     * @throws RemoteException 当 Binder IPC 传输过程中底层驱动通信失败或对端服务崩溃时抛出
     */

    @RequiresApi(Build.VERSION_CODES.N)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun shellCommand(
        binder: IBinder,
        `in`: FileDescriptor,
        out: FileDescriptor,
        err: FileDescriptor,
        args: Array<String>,
        shellCallback: ShellCallback?,
        resultReceiver: ResultReceiver
    ) {
        val binderHidden: IBinderHidden = Refine.unsafeCast(binder)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binderHidden.shellCommand(`in`, out, err, args, shellCallback, resultReceiver)
        } else {
            binderHidden.shellCommand(`in`, out, err, args, resultReceiver)
        }
    }
}
