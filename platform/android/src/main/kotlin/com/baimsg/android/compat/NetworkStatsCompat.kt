package com.baimsg.android.compat

import android.net.INetworkStatsService
import android.net.INetworkStatsSession
import android.net.NetworkStats
import android.net.NetworkTemplate
import android.os.Build
import android.os.RemoteException
import com.baimsg.android.self.SelfPermissions
import com.baimsg.android.users.Users

/**
 * Create by Baimsg on 2024/12/23
 *
 */

public class NetworkStatsCompat internal constructor(
    template: NetworkTemplate,
    flags: Int,
    startTime: Long,
    endTime: Long,
    statsService: INetworkStatsService
) : AutoCloseable {
    private val mTemplate = template
    private val mStartTime = startTime
    private val mEndTime = endTime

    private var mSession: INetworkStatsSession? = null
    private var mIndex = 0
    private var mSummary: NetworkStats? = null
    private var mSummaryEntry: NetworkStats.Entry? = null

    init {
        val callingPackage: String = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
        mSession = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            statsService.openSessionForUsageStats(flags, callingPackage)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            statsService.openSessionForUsageStats(callingPackage)
        } else statsService.openSession()
    }

    public fun hasNextEntry(): Boolean {
        mSummary?.let { return mIndex < it.size() } ?: return false
    }

    public fun getNextEntry(recycle: Boolean): NetworkStats.Entry? {
        mSummary?.let {
            mSummaryEntry = it.getValues(mIndex, if (recycle) mSummaryEntry else null)
            ++mIndex
            return mSummaryEntry
        } ?: return null
    }

    public fun startSummaryEnumeration() {
        mSummary = mSession?.getSummaryForAllUid(mTemplate, mStartTime, mEndTime, false)
        mIndex = 0
    }

    override fun close() {
        try {
            mSession?.close()
        } catch (e: RemoteException) {
            e.printStackTrace()
        }
        mSession = null
    }
}
