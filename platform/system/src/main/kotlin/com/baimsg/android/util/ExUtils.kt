package com.baimsg.android.util

import android.annotation.SuppressLint
import android.os.Build
import android.os.DeadObjectException
import android.os.DeadSystemException
import android.os.RemoteException

@SuppressLint("ObsoleteSdkInt")
public object ExUtils {
    /**
     * 当系统服务调用发生 [RemoteException] 时的标准抛出处理，对齐系统框架行为。
     */
    @JvmStatic
    public fun rethrowFromSystemServer(e: RemoteException): Nothing {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            throw e.rethrowFromSystemServer()
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && e is DeadObjectException) {
            throw RuntimeException(DeadSystemException())
        } else {
            throw RuntimeException(e)
        }
    }
}
