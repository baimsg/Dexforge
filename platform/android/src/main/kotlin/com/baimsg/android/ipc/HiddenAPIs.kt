package com.baimsg.android.ipc

import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.IBinder
import com.baimsg.common.ktx.log.logE
import java.lang.reflect.Method

/**
 * Create by Baimsg on 2024/12/23
 *
 */
@Suppress("SoonBlockedPrivateApi", "DiscouragedPrivateApi", "PrivateApi")
internal object HiddenAPIs {

    private var sAddService: Method? = null
    private var sAttachBaseContext: Method? = null
    private var sSetAppName: Method? = null

    // 设置此标志以消除 AMS 的投诉仅适用于 Android 8.0 以上版本
    val FLAG_RECEIVER_FROM_SHELL: Int = if (Build.VERSION.SDK_INT >= 26) 0x00400000 else 0

    init {
        runCatching {
            val sm = Class.forName("android.os.ServiceManager")
            runCatching {
                if (Build.VERSION.SDK_INT >= 28) {
                    runCatching {
                        sAddService = sm.getDeclaredMethod(
                            "addService",
                            String::class.java,
                            IBinder::class.java,
                            Boolean::class.javaPrimitiveType,
                            Int::class.javaPrimitiveType
                        )
                    }
                }

                if (sAddService == null) {
                    sAddService = sm.getDeclaredMethod("addService", String::class.java, IBinder::class.java).apply {
                        isAccessible = true
                    }
                }
                val ddm = Class.forName("android.ddm.DdmHandleAppName")
                sSetAppName = ddm.getDeclaredMethod("setAppName", String::class.java, Int::class.javaPrimitiveType)
            }
        }
            .onFailure {
                logE("HiddenAPIs init ${it.message}")
            }

    }

    @JvmStatic
    fun setAppName(name: String) {
        try {
            sSetAppName?.invoke(null, name, 0)
        } catch (e: ReflectiveOperationException) {
            throw RuntimeException(e)
        }
    }

    @JvmStatic
    fun addService(name: String, service: IBinder) {
        runCatching {
            sAddService?.let {
                if (it.parameterTypes.size == 4) {
                    // 将 dumpPriority 设置为 0，这样该服务就无法被列出
                    it.invoke(null, name, service, false, 0)
                } else {
                    it.invoke(null, name, service)
                }
            }
        }
    }

    @JvmStatic
    fun attachBaseContext(wrapper: Any, context: Context) {
        if (wrapper is ContextWrapper) {
            runCatching {
                sAttachBaseContext?.invoke(wrapper, context)
            }
        }
    }
}