package com.baimsg.android.compat

import android.annotation.SuppressLint
import android.annotation.UserIdInt
import android.app.usage.IUsageStatsManager
import android.app.usage.UsageEvents
import android.content.Context
import android.os.Build
import android.os.RemoteException
import android.os.UserHandleHidden
import androidx.annotation.RequiresPermission
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import com.baimsg.android.users.Users
import com.baimsg.android.util.BroadcastUtils
import com.baimsg.android.util.ContextUtils
import com.baimsg.android.util.ExUtils
import java.util.Collections

/**
 * Android 应用使用情况与待机休眠服务（[IUsageStatsManager]）核心兼容层。
 *
 * 1:1 对标 AppManager 的 [UsageStatsManagerCompat]。
 */
public object UsageStatsManagerCompat {
    private const val SYS_USAGE_STATS_SERVICE = "usagestats"

    @JvmField
    public val USAGE_STATS_SERVICE_NAME: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
        Context.USAGE_STATS_SERVICE
    } else {
        SYS_USAGE_STATS_SERVICE
    }

    /**
     * 跨版本、跨用户查询指定时间范围内的应用程序使用事件流（前台激活、退出、系统休眠等）。
     */
    @RequiresPermission("android.permission.PACKAGE_USAGE_STATS")
    @JvmStatic
    public fun queryEvents(beginTime: Long, endTime: Long, userId: Int): UsageEvents? {
        try {
            val usm = getUsageStatsManager()
            val callingPackage = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return usm.queryEventsForUser(beginTime, endTime, userId, callingPackage)
            }
            return usm.queryEvents(beginTime, endTime, callingPackage)
        } catch (e: RemoteException) {
            ExUtils.rethrowFromSystemServer(e)
        }
    }

    /**
     * 检索指定时间段内符合事件类型过滤条件的事件列表，并按时间戳降序排布。
     */
    @RequiresPermission("android.permission.PACKAGE_USAGE_STATS")
    @JvmStatic
    public fun queryEventsSorted(
        beginTime: Long,
        endTime: Long,
        userId: Int,
        filterEvents: IntArray
    ): List<UsageEvents.Event> {
        val filteredEvents = ArrayList<UsageEvents.Event>()
        val events = queryEvents(beginTime, endTime, userId)
        if (events != null) {
            while (events.hasNextEvent()) {
                val event = UsageEvents.Event()
                events.getNextEvent(event)
                if (filterEvents.contains(event.eventType)) {
                    filteredEvents.add(event)
                }
            }
            Collections.sort(filteredEvents) { o1, o2 -> -o1.timeStamp.compareTo(o2.timeStamp) }
        }
        return filteredEvents
    }

    /**
     * 设置指定用户空间下的目标应用程序是否处于待机休眠状态（App Standby / Inactive）。
     */
    @JvmStatic
    public fun setAppInactive(packageName: String, @UserIdInt userId: Int, inactive: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                getUsageStatsManager().setAppInactive(packageName, inactive, userId)
                if (userId != UserHandleHidden.myUserId()) {
                    BroadcastUtils.sendPackageAltered(ContextUtils.getContext(), arrayOf(packageName))
                }
            } catch (e: RemoteException) {
                ExUtils.rethrowFromSystemServer(e)
            }
        }
    }

    /**
     * 查询指定用户空间下的目标应用程序是否正处于待机休眠状态。
     */
    @SuppressLint("NewApi")
    @Suppress("DEPRECATION")
    @JvmStatic
    public fun isAppInactive(packageName: String, @UserIdInt userId: Int): Boolean {
        val usm = getUsageStatsManager()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val callingPackage = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
                return usm.isAppInactive(packageName, userId, callingPackage)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                return usm.isAppInactive(packageName, userId)
            }
        } catch (e: RemoteException) {
            ExUtils.rethrowFromSystemServer(e)
        }
        return false
    }

    /**
     * 获取系统底层应用使用统计服务（`usagestats`）的 Binder 客户端代理。
     */
    @JvmStatic
    public fun getUsageStatsManager(): IUsageStatsManager {
        return IUsageStatsManager.Stub.asInterface(ProxyBinder.getService(USAGE_STATS_SERVICE_NAME))
    }
}
