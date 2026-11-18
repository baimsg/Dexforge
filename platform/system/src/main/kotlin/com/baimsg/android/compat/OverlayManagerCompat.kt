package com.baimsg.android.compat

import android.content.om.IOverlayManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.baimsg.android.ipc.ProxyBinder

/**
 * Android 8.0+ (API 26, O) 资源覆盖层管理服务（`overlay`）核心兼容层。
 */
@RequiresApi(Build.VERSION_CODES.O)
public object OverlayManagerCompat {

    /**
     * 获取 Android 8.0+ RRO 覆盖层服务（`overlay`）客户端代理。
     */
    @RequiresPermission(ManifestCompat.permission.CHANGE_OVERLAY_PACKAGES)
    @JvmStatic
    public fun getOverlayManager(): IOverlayManager {
        return IOverlayManager.Stub.asInterface(ProxyBinder.getService("overlay"))
    }
}

/**
 * 拼写兼容别名，保留对 AppManager 笔误命名的向后兼容。
 */
@Deprecated(
    message = "AppManager 原版命名笔误，请统一使用 OverlayManagerCompat",
    replaceWith = ReplaceWith("OverlayManagerCompat"),
)
public typealias OverlayManagerCompact = OverlayManagerCompat
