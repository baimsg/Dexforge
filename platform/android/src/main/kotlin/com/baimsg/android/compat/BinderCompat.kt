package com.baimsg.android.compat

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
 * Create by Baimsg on 2024/12/23
 *
 */
public object BinderCompat {
    /**
     * 在此对象上执行 shell 命令.
     * 这可以从调用者异步执行；实现必须在完成后始终调用 resultReceiver.
     *
     * @param `in`             可以从中读取输入数据流的原始文件描述符.
     * @param out            正常命令消息应写入的原始文件描述符.
     * @param err            The raw file descriptor that command error messages should be written to.
     * @param args           Command-line arguments.
     * @param shellCallback  Optional callback to the caller's shell to perform operations in it.
     * @param resultReceiver Called when the command has finished executing, with the result code.
     */
    @Suppress("deprecation")
    @RequiresApi(Build.VERSION_CODES.N)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun shellCommand(
        binder: IBinder,
        `in`: FileDescriptor,
        out: FileDescriptor,
        err: FileDescriptor,
        args: Array<String?>,
        shellCallback: ShellCallback?,
        resultReceiver: ResultReceiver
    ) {
        val binderHidden: IBinderHidden = Refine.unsafeCast(binder)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            binderHidden.shellCommand(`in`, out, err, args, shellCallback, resultReceiver)
        } else binderHidden.shellCommand(`in`, out, err, args, resultReceiver)
    }
}
