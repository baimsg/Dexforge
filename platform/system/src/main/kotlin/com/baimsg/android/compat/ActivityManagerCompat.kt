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
 * Android 系统活动与进程管理器 [IActivityManager] 的跨版本兼容适配层。
 *
 * ## 职责与机制
 * 1. **特权广播分发**：封装 Android 各版本（从 5.0 至 15+）底层的 `broadcastIntent` 与 `broadcastIntentWithFeature`，
 *    支持指定目标用户句柄（多用户 / 工作资料 / 双开用户空间）进行系统级广播分发；
 * 2. **运行中服务解析**：提供基于 `dumpsys activity services` 原始文本流的高性能正则状态机解析器，
 *    在系统对普通应用屏蔽 `getRunningServices` API 的高版本 Android 环境下，提取真实运行的服务、进程名、PID 与 UID；
 * 3. **特权通信路由**：所有底层 [IActivityManager] 句柄均通过 [ProxyBinder] 代理获取，
 *    在连接 RootService 时自动切换至 UID 0 特权隧道执行。
 */
@Suppress("DEPRECATION")
public object ActivityManagerCompat {

    /**
     * 活动启动交互回调接口。
     *
     * 用于在某些 OEM 定制系统（如 MIUI/HyperOS 后台弹出界面拦截）启动 Activity 需要用户手动授权或交互时接收通知。
     */
    public interface ActivityLaunchUserInteractionRequiredCallback {
        /**
         * 当需要用户交互以允许启动活动时回调。
         */
        @WorkerThread
        public fun onInteraction()
    }


    /**
     * 向系统底层跨版本、跨用户发送特权广播。
     *
     * ## 版本差异与兼容策略
     * - **Android 11+ (API 30+)**：调用 [IActivityManager.broadcastIntentWithFeature]，传递 attributionTag（特性标签）；
     * - **Android 6.0 ~ 10 (API 23-29)**：调用带有 AppOps 权限检查码的 [IActivityManager.broadcastIntent]；
     * - **Android 5.x (API 21-22)**：调用早期签名（无 AppOps 过滤参数）的 [IActivityManager.broadcastIntent]。
     *
     * @param intent 待发送的广播意图 [Intent]
     * @param userHandle 目标用户的标识符（例如 0 为主用户，[UserHandleHidden.USER_ALL] 为所有用户）
     * @return 系统广播调度状态码（[ActivityManager.START_SUCCESS] 等）
     * @throws RemoteException 当与底层 ActivityManagerService 的 Binder 通信失败时抛出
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

    /** 匹配 dumpsys activity services 输出中 ServiceRecord 关键行的正则表达式 */
    private val SERVICE_RECORD_REGEX: Pattern = Pattern.compile("\\* ServiceRecord\\{[0-9a-f]+ u(\\d+) ([^}]+)\\}")

    /** 匹配 dumpsys activity services 输出中关联进程 ProcessRecord 关键行的正则表达式 */
    private val PROCESS_RECORD_REGEX: Pattern = Pattern.compile("app=ProcessRecord\\{[0-9a-f]+ (\\d+):([^/]+)/([^}]+)\\}")

    /**
     * 解析 `dumpsys activity services` 的纯文本转储输出，转换为结构化的 [ActivityManager.RunningServiceInfo] 列表。
     *
     * ## 解析流程与机制
     * 1. 使用双重循环状态机遍历服务转储行；
     * 2. 第一层定位 `* ServiceRecord{... u<USER_ID> <SERVICE_NAME>}`，提取目标用户与组件信息；
     * 3. 第二层向下扫描关联的 `app=ProcessRecord{... <PID>:<PROCESS_NAME>/<USER_INFO>}`；
     * 4. 精确反解复杂的 UID 规则：
     *    - 纯数字：系统服务 UID (< 10000)；
     *    - `u0a123`：多用户用户应用 UID（计算公式：`userId * 100000 + 10000 + appId`）；
     *    - `u0s123`：多用户系统应用 UID（计算公式：`userId * 100000 + appId`）。
     *
     * @param serviceDump dumpsys 命令输出的文本行列表
     * @return 解析完成的正在运行的服务信息列表
     */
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

    /**
     * 判断当前进程是否具备执行 dumpsys 服务转储所需的系统权限（[Manifest.permission.DUMP] 与 [Manifest.permission.PACKAGE_USAGE_STATS]）。
     */
    @RequiresApi(Build.VERSION_CODES.M)
    private fun canDumpRunningServices(): Boolean {
        return SelfPermissions.checkSelfPermission(Manifest.permission.DUMP)
                && SelfPermissions.checkSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS)
    }

    /**
     * 获取系统底层 [IActivityManager] 远程 Binder 代理接口。
     *
     * ## 跨版本反射与特权代理
     * - **Android 8.0+ (API 26+)**：底层使用 `IActivityManager.Stub.asInterface`；
     * - **Android 7.x 及以下**：底层使用 `ActivityManagerNative.asInterface`；
     * - 经由 [ProxyBinder] 包装，若已建立 Root 特权隧道，所有调用透明路由至 UID 0 守护进程执行。
     *
     * @return 系统活动管理器接口句柄
     */
    @JvmStatic
    public fun getActivityManager(): IActivityManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            IActivityManager.Stub.asInterface(ProxyBinder.getService(Context.ACTIVITY_SERVICE))
        } else {
            ActivityManagerNative.asInterface(ProxyBinder.getService(Context.ACTIVITY_SERVICE))
        }
    }

    /**
     * 内部广播异步接收器存根，用于监听系统底层广播的派发完成状态与结果码。
     */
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