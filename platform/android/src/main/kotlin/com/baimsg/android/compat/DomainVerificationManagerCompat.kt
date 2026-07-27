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
 * Create by Baimsg on 2024/12/23
 *
 */
@RequiresApi(Build.VERSION_CODES.S)
public object DomainVerificationManagerCompat {

    /**
     * 获取域验证用户状态
     * @param packageName 包名
     * @param userId 用户id
     */
    @JvmStatic
    public fun getDomainVerificationUserState(packageName: String, userId: Int): DomainVerificationUserState? {
        try {
            return getDomainVerificationManager().getDomainVerificationUserState(packageName, userId)
        } catch (ignore: Throwable) {
        }
        return null
    }

    /**
     * 设置域验证链接处理允许
     * @param packageName 包名
     * @param allowed 是否允许
     * @param userId 用户id
     */
    @RequiresPermission(ManifestCompat.Permission.UPDATE_DOMAIN_VERIFICATION_USER_SELECTION)
    @Throws(RemoteException::class, PackageManager.NameNotFoundException::class)
    @JvmStatic
    public fun setDomainVerificationLinkHandlingAllowed(packageName: String, allowed: Boolean, userId: Int) {
        try {
            getDomainVerificationManager().setDomainVerificationLinkHandlingAllowed(packageName, allowed, userId)
        } catch (e: ServiceSpecificException) {
            val serviceSpecificErrorCode: Int = e.errorCode
            if (serviceSpecificErrorCode == 1) {
                throw PackageManager.NameNotFoundException(packageName)
            }
            throw e
        }
    }

    @JvmStatic
    public fun getDomainVerificationManager(): IDomainVerificationManager {
        return IDomainVerificationManager.Stub.asInterface(ProxyBinder.getService(Context.DOMAIN_VERIFICATION_SERVICE))
    }
}