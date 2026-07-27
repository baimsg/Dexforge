package com.baimsg.android.compat

import android.os.Build
import android.os.RemoteException
import android.telephony.SubscriptionInfo
import androidx.annotation.RequiresApi
import com.android.internal.telephony.IPhoneSubInfo
import com.android.internal.telephony.ISub
import com.baimsg.common.ktx.log.logI
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import com.baimsg.android.users.Users

/**
 * Create by Baimsg on 2024/12/24
 *
 */
@Suppress("DEPRECATION")
public object SubscriptionManagerCompat {

    @Suppress("deprecation")
    @RequiresApi(Build.VERSION_CODES.LOLLIPOP_MR1)
    public fun getActiveSubscriptionInfoList(): List<SubscriptionInfo>? {
        try {
            val sub: ISub = getSub() ?: return null
            val uid: Int = Users.getSelfOrRemoteUid()
            val callingPackage: String = SelfPermissions.getCallingPackage(uid)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                return try {
                    sub.getActiveSubscriptionInfoList(callingPackage, null)
                } catch (e: NoSuchMethodError) {
                    // Google Pixel
                    sub.getActiveSubscriptionInfoList(callingPackage, null, true)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return sub.getActiveSubscriptionInfoList(callingPackage, null)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                return sub.getActiveSubscriptionInfoList(callingPackage)
            }
            return sub.getActiveSubscriptionInfoList()
        } catch (e: RemoteException) {
            throw e
        }
    }

    public fun getSubscriberIdForSubscriber(subId: Long): String? {
        try {
            val sub: IPhoneSubInfo = getPhoneSubInfo() ?: return null
            val uid: Int = Users.getSelfOrRemoteUid()
            val callingPackage: String = SelfPermissions.getCallingPackage(uid)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                return sub.getSubscriberIdForSubscriber(subId.toInt(), callingPackage, null)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                return sub.getSubscriberIdForSubscriber(subId.toInt(), callingPackage)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.LOLLIPOP_MR1) {
                return sub.getSubscriberIdForSubscriber(subId.toInt())
            }
            return sub.getSubscriberIdForSubscriber(subId)
        } catch (e: RemoteException) {
            throw e
        } catch (ignore: NullPointerException) {
        }
        return null
    }

    private fun getSub(): ISub? {
        try {
            return ISub.Stub.asInterface(ProxyBinder.getService("isub"))
        } catch (e: NullPointerException) {
            logI("No isub, Huawei GSI?", e)
            return null
        }
    }

    private fun getPhoneSubInfo(): IPhoneSubInfo? {
        try {
            return IPhoneSubInfo.Stub.asInterface(ProxyBinder.getService("iphonesubinfo"))
        } catch (e: NullPointerException) {
            logI("No iphonesubinfo, Huawei GSI?", e)
            return null
        }
    }
}
