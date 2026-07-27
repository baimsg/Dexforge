package com.baimsg.android.compat

import android.Manifest
import android.annotation.UserIdInt
import android.app.ActivityManager
import android.app.ActivityManagerNative
import android.app.IActivityManager
import android.content.ComponentName
import android.content.Context
import android.content.IIntentReceiver
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.RemoteException
import android.os.UserHandleHidden
import android.text.TextUtils
import androidx.annotation.RequiresApi
import androidx.annotation.VisibleForTesting
import androidx.annotation.WorkerThread
import com.baimsg.common.ktx.log.logE
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * Create by Baimsg on 2024/4/22
 *
 **/
@Suppress("DEPRECATION")
public object ActivityManagerCompat {

    public interface ActivityLaunchUserInteractionRequiredCallback {
        @WorkerThread
        public fun onInteraction()
    }


    /**
     * 发送广播
     * @param intent 意图
     * @param userHandle 用户id
     */
    @Throws(RemoteException::class)
    @JvmStatic
    public fun sendBroadcast(intent: Intent?, @UserIdInt userHandle: Int): Int {
        val am: IActivityManager = getActivityManager()
        val res: Int
        val receiver: IIntentReceiver = IntentReceiver()
        res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            am.broadcastIntentWithFeature(
                null,
                null,
                intent,
                null,
                receiver,
                0,
                null,
                null,
                null,
                AppOpsManagerCompat.OP_NONE,
                null,
                true,
                false,
                userHandle
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            am.broadcastIntent(
                null,
                intent,
                null,
                null,
                0,
                null,
                null,
                null,
                AppOpsManagerCompat.OP_NONE,
                null,
                true,
                false,
                userHandle
            )
        } else {
            am.broadcastIntent(
                null,
                intent,
                null,
                null,
                0,
                null,
                null,
                null,
                AppOpsManagerCompat.OP_NONE,
                true,
                false,
                userHandle
            )
        }
        return res
    }

    private val SERVICE_RECORD_REGEX: Pattern = Pattern.compile("\\* ServiceRecord\\{[0-9a-f]+ u(\\d+) ([^}]+)\\}")
    private val PROCESS_RECORD_REGEX: Pattern = Pattern.compile("app=ProcessRecord\\{[0-9a-f]+ (\\d+):([^/]+)/([^}]+)\\}")


    @VisibleForTesting
    @JvmStatic
    public fun parseRunningServices(serviceDump: List<String>): List<ActivityManager.RunningServiceInfo> {
        val runningServices: MutableList<ActivityManager.RunningServiceInfo> = ArrayList()
        var srMatcher: Matcher
        var prMatcher: Matcher
        var service: ComponentName?
        var line: String
        val it = serviceDump.listIterator()
        if (!it.hasNext()) return runningServices
        srMatcher = SERVICE_RECORD_REGEX.matcher(it.next())
        while (it.hasNext()) { // hasNext check doesn't omit anything since we'd still have to check for ProcessRecord
            if (!srMatcher.find(0)) {
                // No matches found, check the next line
                srMatcher = SERVICE_RECORD_REGEX.matcher(it.next())
                continue
            }
            // Matches found
            val userId = srMatcher.group(1)
            val serviceName = srMatcher.group(2)
            if (userId == null || serviceName == null) {
                // Criteria didn't match
                srMatcher = SERVICE_RECORD_REGEX.matcher(it.next())
                continue
            }
            // This is actually the short process name, original service name is under intent (in the next line)
            val i = serviceName.indexOf(':')
            service = ComponentName.unflattenFromString(if (i == -1) serviceName else serviceName.substring(0, i))
            line = it.next()
            srMatcher = SERVICE_RECORD_REGEX.matcher(line)
            while (it.hasNext()) {
                if (srMatcher.find(0)) {
                    // found next ServiceRecord, no need to continue the search for ProcessRecord
                    break
                }
                prMatcher = PROCESS_RECORD_REGEX.matcher(line)
                if (!prMatcher.find(0)) {
                    // Process didn't match, find next line
                    line = it.next()
                    srMatcher = SERVICE_RECORD_REGEX.matcher(line)
                    continue
                }
                // Found a ProcessRecord
                val pid = prMatcher.group(1)
                val processName = prMatcher.group(2)
                var userInfo = prMatcher.group(3)
                if (pid != null && processName != null && userInfo != null) {
                    val info = ActivityManager.RunningServiceInfo()
                    info.pid = Integer.decode(pid)
                    info.process = processName
                    info.service = service
                    // UID
                    if (TextUtils.isDigitsOnly(userInfo)) {  // UID < 10000
                        info.uid = Integer.decode(userInfo)
                    } else if (userInfo.startsWith("u")) {  // u<USER_ID>(a|s)<APP_ID>[i<ISOLATION_ID>]
                        userInfo = userInfo.substring(("u$userId").length) // u<USER_ID> removed
                        val iIdx = userInfo.indexOf('i')
                        val iIndex = if (iIdx == -1) userInfo.length else iIdx
                        if (userInfo.startsWith("a")) {
                            // User app
                            info.uid =
                                UserHandleHidden.getUid(Integer.decode(userId), 10000 + Integer.decode(userInfo.substring(1, iIndex)))
                        } else if (userInfo.startsWith("s")) {
                            // System app
                            info.uid = UserHandleHidden.getUid(Integer.decode(userId), Integer.decode(userInfo.substring(1, iIndex)))
                        } else throw IllegalStateException("No valid UID info found in ProcessRecord")
                    } else throw IllegalStateException("Invalid user info section in ProcessRecord")
                    // TODO: 1/9/21 Parse others
                    runningServices.add(info)
                }
                line = it.next()
                srMatcher = SERVICE_RECORD_REGEX.matcher(line)
            }
        }
        return runningServices
    }

    @RequiresApi(Build.VERSION_CODES.M)
    private fun canDumpRunningServices(): Boolean {
        return SelfPermissions.checkSelfPermission(Manifest.permission.DUMP)
                && SelfPermissions.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS)
    }


    /**
     * 获取 ActivityManager
     */
    @JvmStatic
    public fun getActivityManager(): IActivityManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            IActivityManager.Stub.asInterface(ProxyBinder.getService(Context.ACTIVITY_SERVICE))
        } else {
            ActivityManagerNative.asInterface(ProxyBinder.getService(Context.ACTIVITY_SERVICE))
        }
    }

    internal class IntentReceiver : IIntentReceiver.Stub() {
        private var mFinished = false
        override fun performReceive(
            intent: Intent, resultCode: Int, data: String, extras: Bundle,
            ordered: Boolean, sticky: Boolean, sendingUser: Int,
        ) {
            logE("Broadcast completed: result=$resultCode, data=\"$data\", extras: $extras")
            synchronized(this) {
                mFinished = true
            }
        }
    }
}