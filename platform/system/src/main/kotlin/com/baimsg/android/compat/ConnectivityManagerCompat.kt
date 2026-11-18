package com.baimsg.android.compat

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManagerHidden
import android.net.IConnectivityManager
import android.os.Build
import android.os.RemoteException
import androidx.annotation.IntDef
import androidx.annotation.RequiresApi
import com.baimsg.android.ipc.ProxyBinder

/**
 * Android 13+ (API 33, Tiramisu) 网络连接服务防火墙链（Firewall Chain）核心兼容层。
 *
 * 1:1 对标 AppManager 的 [ConnectivityManagerCompat]。
 */
public object ConnectivityManagerCompat {

    @SuppressLint("UniqueConstants")
    @Retention(AnnotationRetention.SOURCE)
    @IntDef(
        value = [
            ConnectivityManagerHidden.FIREWALL_CHAIN_DOZABLE,
            ConnectivityManagerHidden.FIREWALL_CHAIN_STANDBY,
            ConnectivityManagerHidden.FIREWALL_CHAIN_POWERSAVE,
            ConnectivityManagerHidden.FIREWALL_CHAIN_RESTRICTED,
            ConnectivityManagerHidden.FIREWALL_CHAIN_LOW_POWER_STANDBY,
            ConnectivityManagerHidden.FIREWALL_CHAIN_LOCKDOWN_VPN,
            ConnectivityManagerHidden.FIREWALL_CHAIN_BACKGROUND,
            ConnectivityManagerHidden.FIREWALL_CHAIN_OEM_DENY_1,
            ConnectivityManagerHidden.FIREWALL_CHAIN_OEM_DENY_2,
            ConnectivityManagerHidden.FIREWALL_CHAIN_OEM_DENY_3,
        ]
    )
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public annotation class FirewallChain

    @Retention(AnnotationRetention.SOURCE)
    @IntDef(
        value = [
            ConnectivityManagerHidden.FIREWALL_RULE_DEFAULT,
            ConnectivityManagerHidden.FIREWALL_RULE_ALLOW,
            ConnectivityManagerHidden.FIREWALL_RULE_DENY,
        ]
    )
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    public annotation class FirewallRule

    /**
     * 为目标 UID 在指定的防火墙链中设置通行/拦截规则。
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun setUidFirewallRule(@FirewallChain chain: Int, uid: Int, @FirewallRule rule: Int) {
        getConnectivityManager().setUidFirewallRule(chain, uid, rule)
    }

    /**
     * 获取目标 UID 在指定防火墙链中的规则配置。
     */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    @FirewallRule
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getUidFirewallRule(@FirewallChain chain: Int, uid: Int): Int {
        return getConnectivityManager().getUidFirewallRule(chain, uid)
    }

    /**
     * 启用或停用指定的防火墙规则链。
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun setFirewallChainEnabled(@FirewallChain chain: Int, enable: Boolean) {
        getConnectivityManager().setFirewallChainEnabled(chain, enable)
    }

    /**
     * 查询指定的防火墙规则链当前是否处于启用生效状态。
     */
    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getFirewallChainEnabled(@FirewallChain chain: Int): Boolean {
        return getConnectivityManager().getFirewallChainEnabled(chain)
    }

    /**
     * 批量覆写替换特定防火墙链上的所有 UID 黑白名单配置。
     */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun replaceFirewallChain(@FirewallChain chain: Int, uids: IntArray) {
        getConnectivityManager().replaceFirewallChain(chain, uids)
    }

    /**
     * 获取系统网络连接管理器服务（`connectivity`）的 Binder 客户端代理。
     */
    @JvmStatic
    public fun getConnectivityManager(): IConnectivityManager {
        return IConnectivityManager.Stub.asInterface(ProxyBinder.getService(Context.CONNECTIVITY_SERVICE))
    }
}
