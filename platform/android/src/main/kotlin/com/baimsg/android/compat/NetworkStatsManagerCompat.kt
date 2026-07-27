package com.baimsg.android.compat

import android.Manifest
import android.content.Context
import android.net.INetworkStatsService
import android.net.NetworkCapabilities
import android.net.NetworkTemplate
import android.os.Build
import android.text.TextUtils
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.baimsg.android.ipc.ProxyBinder

/**
 * Create by Baimsg on 2024/12/23
 *
 */

public object NetworkStatsManagerCompat {

    /**
     * 查询摘要
     * @param networkType
     * @param subscriberId
     * @param startTime
     * @param endTime
     */
    @RequiresApi(Build.VERSION_CODES.M)
    @RequiresPermission(Manifest.permission.PACKAGE_USAGE_STATS)
    @JvmStatic
    public fun querySummary(networkType: Int, subscriberId: String?, startTime: Long, endTime: Long): NetworkStatsCompat {
        val statsService = INetworkStatsService.Stub.asInterface(ProxyBinder.getService(Context.NETWORK_STATS_SERVICE))
        val template = createTemplate(networkType, subscriberId)
        val networkStats = NetworkStatsCompat(template, 0, startTime, endTime, statsService)
        networkStats.startSummaryEnumeration()
        return networkStats
    }

    private fun createTemplate(networkType: Int, subscriberId: String?): NetworkTemplate {
        val template = when (networkType) {
            NetworkCapabilities.TRANSPORT_CELLULAR -> if (subscriberId == null)
                NetworkTemplate.buildTemplateMobileWildcard()
            else
                NetworkTemplate.buildTemplateMobileAll(subscriberId)

            NetworkCapabilities.TRANSPORT_WIFI -> if (TextUtils.isEmpty(subscriberId))
                NetworkTemplate.buildTemplateWifiWildcard()
            else
                NetworkTemplate(NetworkTemplate.MATCH_WIFI, subscriberId, null)

            else -> throw IllegalArgumentException("Cannot create template for network type $networkType'.")
        }
        return template
    }
}
