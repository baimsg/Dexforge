package com.baimsg.android.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.ContextWrapper
import android.os.Build

/**
 * Create by Baimsg on 2023/12/10
 *
 **/
@SuppressLint("StaticFieldLeak")
public object ContextUtils {

    private var sContext: Context? = null

    /**
     * 手动显式注入全局 Context（如在 Application.onCreate 或测试用例中调用）。
     */
    public fun setContext(context: Context) {
        sContext = getContextImpl(context)
    }

    @SuppressLint("PrivateApi", "RestrictedApi")
    public fun getContext(): Context {
        if (sContext == null) {
            // API 18+ 不再需要在主线程上获取 ActivityThread
            // See: https://cs.android.com/android/platform/frameworks/base/+/66a017b63461a22842b3678c9520f803d5ddadfc
            try {
                val c = Class.forName("android.app.ActivityThread").getMethod("currentApplication")
                    .invoke(null) as? Context
                if (c != null) {
                    sContext = getContextImpl(c)
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
        return checkNotNull(sContext) { "ContextUtils context is not initialized!" }
    }

    public fun getDeContext(context: Context): Context {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) context.createDeviceProtectedStorageContext() else context
    }

    private fun getContextImpl(context: Context): Context {
        var mContext = context
        while (mContext is ContextWrapper) {
            mContext = mContext.baseContext
        }
        return mContext
    }

}
