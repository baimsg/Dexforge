package com.baimsg.android.compat

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.verify.domain.DomainVerificationUserState
import android.content.pm.verify.domain.IDomainVerificationManager
import android.os.Build
import android.os.RemoteException
import android.os.ServiceSpecificException
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.baimsg.android.ipc.ProxyBinder

/**
 * Android 12+ (API 31, S) 域名校验（Domain Verification / App Links）核心兼容层。
 *
 * 1:1 对标 AppManager 的 [DomainVerificationManagerCompat]。
 */
@RequiresApi(Build.VERSION_CODES.S)
public object DomainVerificationManagerCompat {

    /**
     * 查询指定应用在特定用户空间下的域名验证与链接打开状态。
     *
     * @param packageName 目标应用包名
     * @param userId 目标用户标识符
     * @return 包含支持的域名列表与用户授权状态的 [DomainVerificationUserState]，若未声明任何 HTTP/HTTPS 域名或发生异常返回 null
     */
    @JvmStatic
    public fun getDomainVerificationUserState(packageName: String, userId: Int): DomainVerificationUserState? {
        return try {
            getDomainVerificationManager().getDomainVerificationUserState(packageName, userId)
        } catch (ignored: Throwable) {
            null
        }
    }

    /**
     * 变更目标应用是否允许作为默认链接处理程序打开声明的 Web 链接。
     *
     * @param packageName 目标应用包名
     * @param allowed 是否允许打开关联网页链接
     * @param userId 目标用户标识符
     * @throws RemoteException 底层 IPC 通信异常
     * @throws PackageManager.NameNotFoundException 当应用在当前用户空间未安装时抛出
     */
    @RequiresPermission(ManifestCompat.permission.UPDATE_DOMAIN_VERIFICATION_USER_SELECTION)
    @Throws(RemoteException::class, PackageManager.NameNotFoundException::class)
    @JvmStatic
    public fun setDomainVerificationLinkHandlingAllowed(packageName: String, allowed: Boolean, userId: Int) {
        try {
            getDomainVerificationManager().setDomainVerificationLinkHandlingAllowed(packageName, allowed, userId)
        } catch (e: ServiceSpecificException) {
            val serviceSpecificErrorCode = e.errorCode
            val targetPackageName = packageName.ifEmpty { e.message.orEmpty() }
            if (serviceSpecificErrorCode == 1) {
                throw PackageManager.NameNotFoundException(targetPackageName)
            }
            throw e
        }
    }

    /**
     * 获取 Android 12+ 域名校验服务（[Context.DOMAIN_VERIFICATION_SERVICE]）的 Binder 客户端代理。
     */
    @JvmStatic
    public fun getDomainVerificationManager(): IDomainVerificationManager {
        return IDomainVerificationManager.Stub.asInterface(ProxyBinder.getService(Context.DOMAIN_VERIFICATION_SERVICE))
    }
}
