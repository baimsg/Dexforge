package com.baimsg.android.compat

import android.net.INetworkPolicyManager
import android.net.NetworkPolicyManager
import android.os.RemoteException
import android.os.UserHandleHidden
import androidx.annotation.IntDef
import androidx.annotation.RequiresPermission
import com.baimsg.common.ktx.log.logW
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.strings.AndroidStrings

/**
 * Create by Baimsg on 2024/12/23
 *
 */
public object NetworkPolicyManagerCompat {
    /*
    * 以下政策取自 LineageOS
    * Source: https://github.com/LineageOS/android_frameworks_base/blob/lineage-18.1/core/java/android/net/NetworkPolicyManager.java
    *
    * 拒绝在 Wi-Fi 网络上使用网络`POLICY_REJECT_ON_WLAN` 最高至 Lineage 17.1（Android 10）
    */
    public const val POLICY_LOS_REJECT_WIFI: Int = 1 shl 15

    /**
     * 拒绝在蜂窝网络上使用网络`POLICY_REJECT_ON_DATA` 最高至 Lineage 17.1（Android 10）
     */
    public const val POLICY_LOS_REJECT_CELLULAR: Int = 1 shl 16

    /**
     * 拒绝在虚拟专用网络上使用网络`POLICY_REJECT_ON_VPN` 最高可达 Lineage 17.1（Android 10）
     */
    public const val POLICY_LOS_REJECT_VPN: Int = 1 shl 17

    /**
     * 拒绝所有网络上的网络使用`POLICY_NETWORK_ISOLATED` 最高至 Lineage 17.1（Android 10）
     */
    public const val POLICY_LOS_REJECT_ALL: Int = 1 shl 18

    /**
     * 以下内容取自摩托罗拉设备（Android 12）
     */
    public const val POLICY_MOTO_REJECT_METERED: Int = 1 shl 1
    public const val POLICY_MOTO_REJECT_BACKGROUND: Int = 1 shl 5
    public const val POLICY_MOTO_REJECT_ALL: Int = 1 shl 6

    /**
     * 以下内容取自三星设备（Android 10）
     */
    public const val POLICY_ONE_UI_ALLOW_METERED_IN_ROAMING: Int = 1001
    public const val POLICY_ONE_UI_ALLOW_WHITELIST_IN_ROAMING: Int = 1002

    private val sNetworkPolicies: Map<Int, String> = buildMap {
        NetworkPolicyManager::class.java.getFields().forEach { field ->
            runCatching {
                put(field.getInt(null), field.name)
            }
        }
    }

    @NetPolicy
    @RequiresPermission(ManifestCompat.Permission.MANAGE_NETWORK_POLICY)
    public fun getUidPolicy(uid: Int): Int {
        return try {
            getNetPolicyManager().getUidPolicy(uid)
        } catch (e: RemoteException) {
            throw e
        }
    }

    @RequiresPermission(ManifestCompat.Permission.MANAGE_NETWORK_POLICY)
    public fun setUidPolicy(uid: Int, policies: Int) {
        if (UserHandleHidden.isApp(uid)) {
            try {
                getNetPolicyManager().setUidPolicy(uid, policies)
            } catch (e: RemoteException) {
                throw e
            }
        } else {
            logW("Cannot set policy $policies to uid $uid")
        }
    }

    public fun getReadablePolicies(policies: Int): Map<Int, String> = buildMap {
        if (policies == 0) {
            put(NetworkPolicyManager.POLICY_NONE, AndroidStrings.None.asString())
        } else {
            sNetworkPolicies.forEach { (policy, policyName) ->
                if (hasPolicy(policies, policy)) {
                    val readablePolicyName = getReadablePolicyName(policy, policyName)
                    put(policy, readablePolicyName)
                }
            }
        }
    }

    public fun getAllReadablePolicies(): Map<Int, String> = buildMap {
        sNetworkPolicies.forEach { (policy, policyName) ->
            val readablePolicyName = getReadablePolicyName(policy, policyName)
            put(policy, readablePolicyName)
        }
    }

    private fun hasPolicy(policies: Int, policy: Int): Boolean {
        return (policies and policy) != 0
    }

    private fun getReadablePolicyName(policy: Int, policyName: String): String =
        when {
            policy == NetworkPolicyManager.POLICY_NONE -> AndroidStrings.None.asString()
            policy == NetworkPolicyManager.POLICY_REJECT_METERED_BACKGROUND -> AndroidStrings.RejectMeteredBackgroundData.asString()
            policy == NetworkPolicyManager.POLICY_ALLOW_METERED_BACKGROUND -> AndroidStrings.AllowMeteredBackgroundData.asString()
            policy == POLICY_LOS_REJECT_WIFI && (policyName == "POLICY_REJECT_ON_WLAN" || policyName == "POLICY_REJECT_WIFI") -> AndroidStrings.RejectWifiData.asString()
            policy == POLICY_LOS_REJECT_CELLULAR && (policyName == "POLICY_REJECT_ON_DATA" || policyName == "POLICY_REJECT_CELLULAR") -> AndroidStrings.RejectCellularData.asString()
            policy == POLICY_LOS_REJECT_VPN && (policyName == "POLICY_REJECT_ON_VPN" || policyName == "POLICY_REJECT_VPN") -> AndroidStrings.RejectVpnData.asString()
            policy == POLICY_LOS_REJECT_ALL && (policyName == "POLICY_NETWORK_ISOLATED" || policyName == "POLICY_REJECT_ALL") -> AndroidStrings.DisableNetworkAccess.asString()
            policy == POLICY_MOTO_REJECT_METERED && (policyName == "POLICY_REJECT_METERED") -> AndroidStrings.RejectMeteredData.asString()
            policy == POLICY_MOTO_REJECT_BACKGROUND && (policyName == "POLICY_REJECT_BACKGROUND") -> AndroidStrings.RejectBackgroundData.asString()
            policy == POLICY_MOTO_REJECT_ALL && (policyName == "POLICY_REJECT_ALL") -> AndroidStrings.DisableNetworkAccess.asString()
            else -> AndroidStrings.UnknownNetPolicy.asString().format(policyName, policy)
        }


    private fun getNetPolicyManager(): INetworkPolicyManager {
        return INetworkPolicyManager.Stub.asInterface(ProxyBinder.getService("netpolicy"))
    }

    @IntDef(
        flag = true,
        value = [NetworkPolicyManager.POLICY_NONE, NetworkPolicyManager.POLICY_REJECT_METERED_BACKGROUND, NetworkPolicyManager.POLICY_ALLOW_METERED_BACKGROUND, // Lineage OS
            POLICY_LOS_REJECT_WIFI, POLICY_LOS_REJECT_CELLULAR, POLICY_LOS_REJECT_VPN, POLICY_LOS_REJECT_ALL, // Motorola
            POLICY_MOTO_REJECT_METERED, POLICY_MOTO_REJECT_BACKGROUND, POLICY_MOTO_REJECT_ALL, // Samsung
            POLICY_ONE_UI_ALLOW_METERED_IN_ROAMING, POLICY_ONE_UI_ALLOW_WHITELIST_IN_ROAMING]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class NetPolicy
}
