package com.baimsg.android.compat

import android.Manifest
import android.annotation.SuppressLint
import android.annotation.UserIdInt
import android.app.ActivityManager
import android.app.ActivityManagerNative
import android.app.IActivityManager
import android.app.SearchManager
import android.app.SearchManagerHidden
import android.content.ComponentName
import android.content.Context
import android.content.IContentProvider
import android.content.IIntentReceiver
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.RemoteException
import android.os.SystemClock
import android.os.UserHandleHidden
import android.provider.Settings
import androidx.annotation.MainThread
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.annotation.VisibleForTesting
import androidx.annotation.WorkerThread
import androidx.core.text.isDigitsOnly
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.self.SelfPermissions
import com.baimsg.android.users.Users
import com.baimsg.common.ktx.log.logE
import com.topjohnwu.superuser.Shell
import dev.rikka.tools.refine.Refine
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import java.util.concurrent.Executors
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * Android 系统活动与进程管理器 [IActivityManager] 的跨版本兼容适配层。
 *
 *
 * ## 核心职责与跨版本机制
 * 1. **后台弹出交互绕过（Assist 机制）**：提供 [startActivityViaAssist]，在 OEM 系统（如 MIUI/HyperOS、EMUI、ColorOS 等）
 *    对后台直接启动 Activity 进行严格弹窗限制的环境下，利用系统的语音助手（Assist）安全通道优雅静默拉起界面；
 * 2. **特权组件调度与启动**：封装 Android 各版本底层的 `startActivity` 与 `startService`，
 *    支持在特权隧道中指定调用者包名、特征 ID（FeatureId / AttributionTag）与多用户空间跨界启动；
 * 3. **特权广播分发**：封装 Android 各版本底层的 `broadcastIntent` 与 `broadcastIntentWithFeature`，
 *    支持指定目标用户句柄（多用户 / 工作资料 / 双开用户空间）进行系统级广播分发；
 * 4. **穿透沙箱直连 Provider**：通过 [getContentProviderExternal] 获取外部内容提供者底层代理；
 * 5. **运行中进程与服务解析**：提供基于 `dumpsys activity processes` 与 `dumpsys activity services` 文本转储
 *    的高性能正则状态机解析器，在系统对普通应用屏蔽相关 API 的高版本 Android 环境下，提取真实运行的进程、服务、PID 与 UID；
 * 6. **特权与非特权通信路由**：所有底层 [IActivityManager] 句柄均通过 [ProxyBinder] 代理获取，
 *    在连接 RootService 时自动切换至 UID 0 特权隧道执行；同时提供 [getActivityManagerUnprivileged] 供非特权场景直连当前进程沙箱的 AMS。
 */
@Suppress("DEPRECATION")
@SuppressLint("ObsoleteSdkInt")
public object ActivityManagerCompat {

    /** 匹配 dumpsys activity processes 输出中 ProcessRecord 关键行的正则表达式 */
    private val APP_PROCESS_REGEX: Pattern =
        Pattern.compile("\\*[A-Z]+\\* UID (\\d+) ProcessRecord\\{[0-9a-f]+ (\\d+):([^/]+)/[^}]+}")

    /** 匹配 dumpsys activity processes 输出中关联包列表 packageList 的正则表达式 */
    private val PKG_LIST_REGEX: Pattern = Pattern.compile("packageList=\\{([^/]+)}")

    /** 匹配 dumpsys activity services 输出中 ServiceRecord 关键行的正则表达式 */
    private val SERVICE_RECORD_REGEX: Pattern =
        Pattern.compile("\\* ServiceRecord\\{[0-9a-f]+ u(\\d+) ([^}]+)}")

    /** 匹配 dumpsys activity services 输出中关联进程 ProcessRecord 关键行的正则表达式 */
    private val PROCESS_RECORD_REGEX: Pattern =
        Pattern.compile("app=ProcessRecord\\{[0-9a-f]+ (\\d+):([^/]+)/([^}]+)}")

    /** 专用守护后台执行线程池，对应 AppManager 的 ThreadUtils.postOnBackgroundThread */
    private val backgroundExecutor = Executors.newCachedThreadPool { r ->
        Thread(r, "ActivityManagerCompat-BG").apply { isDaemon = true }
    }

    /**
     * 活动启动交互回调接口。
     *
     * 用于在某些 OEM 定制系统启动 Activity 需要用户手动授权或在低版本无法直接通过 Assist API 唤起时接收通知。
     */
    public interface ActivityLaunchUserInteractionRequiredCallback {
        /**
         * 当需要用户交互以允许启动活动时回调。
         */
        @WorkerThread
        public fun onInteraction()
    }

    /**
     * 利用系统助手（Assist）通道启动目标 Activity。
     *
     * ## 机制与原理
     * 针对部分 OEM 系统（例如小米 MIUI / 澎湃 HyperOS 等）默认禁止或限制应用在后台启动界面（弹出 Activity）的问题：
     * 1. 临时将系统安全设置 [Settings.Secure.assistant] 修改为目标 Activity 的组件扁平串（flattenToShortString）；
     * 2. 通过系统隐藏 API [SearchManagerHidden.launchAssist] 触发系统助手唤起逻辑，绕过常规后台弹出限制；
     * 3. 延迟 500ms 等待系统助手启动完成后，恢复原本备份的助手组件设置。
     *
     * @param context 上下文对象
     * @param intent 待启动的目标意图（必须包含显式组件名 [Intent.getComponent]）
     * @param callback 针对 Android 5.x 无法直接触发 Assist 时向用户提示交互的回调
     * @return 成功触发 Assist 启动返回 true，低版本触发用户交互回调或失败返回 false
     * @throws SecurityException 当调用者不持有 [Manifest.permission.WRITE_SECURE_SETTINGS] 权限时抛出
     * @throws IllegalArgumentException 当传入的 [intent] 未设置显式目标组件时抛出
     */
    @RequiresPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
    @MainThread
    @Throws(SecurityException::class)
    @JvmStatic
    public fun startActivityViaAssist(
        context: Context,
        intent: Intent,
        callback: ActivityLaunchUserInteractionRequiredCallback? = null
    ): Boolean {
        SelfPermissions.requireSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS)
        val activity = intent.component
            ?: throw IllegalArgumentException("Intent must have an explicit component")

        val searchManager = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            context.getSystemService(Context.SEARCH_SERVICE) as? SearchManager
        } else null

        val resolver = context.contentResolver
        // Backup assistant value
        val assistantComponent = Settings.Secure.getString(resolver, "assistant")

        if (searchManager != null) {
            backgroundExecutor.execute {
                try {
                    // Set assistant value to the target activity component
                    Settings.Secure.putString(resolver, "assistant", activity.flattenToShortString())
                    // The arguments are delivered as extras of the ACTION_ASSIST intent for legacy assistants.
                    val searchManagerHidden: SearchManagerHidden = Refine.unsafeCast(searchManager)
                    searchManagerHidden.launchAssist(intent.extras)
                    // Wait until system opens the new assistant (i.e., activity), this is an empirical value
                    SystemClock.sleep(500)
                } finally {
                    // Restore assistant value
                    Settings.Secure.putString(resolver, "assistant", assistantComponent)
                }
            }
            return true
        }

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M && callback != null) {
            // Android 5.x has no API to trigger Assist, so request user interaction.
            backgroundExecutor.execute {
                try {
                    Settings.Secure.putString(resolver, "assistant", activity.flattenToShortString())
                    callback.onInteraction()
                } finally {
                    Settings.Secure.putString(resolver, "assistant", assistantComponent)
                }
            }
        }
        return false
    }

    /**
     * 向系统底层活动管理器跨版本、跨用户启动指定的 Activity。
     *
     * ## 版本差异与兼容策略
     * - **Android 11+ (API 30+)**：调用 [IActivityManager.startActivityAsUserWithFeature]，传递调用者包名；
     * - **Android 5.0 ~ 10 (API 21-29)**：调用 [IActivityManager.startActivityAsUser]。
     *
     * @param intent 待启动的目标意图 [Intent]
     * @param userHandle 目标用户的标识符（例如 0 为主用户）
     * @return 启动结果状态码（[ActivityManager.START_SUCCESS] 等）
     * @throws SecurityException 当调用者权限不足时抛出
     */
    @Throws(SecurityException::class)
    @JvmStatic
    public fun startActivity(intent: Intent, @UserIdInt userHandle: Int): Int {
        val am: IActivityManager = getActivityManager()
        val callingPackage: String = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                am.startActivityAsUserWithFeature(
                    null,
                    callingPackage,
                    null,
                    intent,
                    intent.type,
                    null,
                    null,
                    0,
                    0,
                    null,
                    null,
                    userHandle
                )
            } else {
                am.startActivityAsUser(
                    null,
                    callingPackage,
                    intent,
                    intent.type,
                    null,
                    null,
                    0,
                    0,
                    null,
                    null,
                    userHandle
                )
            }
        } catch (e: RemoteException) {
            rethrowFromSystemServer(e)
        }
    }

    /**
     * 向系统底层跨版本、跨用户启动目标 Service。
     *
     * ## 版本差异与兼容策略
     * - **Android 11+ (API 30+)**：支持 `callingFeatureId` 特征标签；
     * - **Android 8.0 ~ 10 (API 26-29)**：支持 `requireForeground`（前台服务标志）；
     * - **Android 6.0 ~ 7.x (API 23-25)**：支持传递 `callingPackage`；
     * - **Android 5.x (API 21-22)**：基础签名调用。
     *
     * @param intent 目标服务的意图 [Intent]
     * @param userHandle 目标用户标识符
     * @param asForeground 是否以前台服务形式启动（Android 8.0+ 生效）
     * @return 启动成功的服务组件信息 [ComponentName]，启动失败或未找到则返回 null
     * @throws RemoteException 当底层 IPC 通信失败时抛出
     */
    @Throws(RemoteException::class)
    @JvmStatic
    public fun startService(
        intent: Intent,
        @UserIdInt userHandle: Int,
        asForeground: Boolean = false
    ): ComponentName? {
        val am: IActivityManager = getActivityManager()
        val callingPackage: String = SelfPermissions.getCallingPackage(Users.getSelfOrRemoteUid())
        val cn: ComponentName?
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            cn = am.startService(null, intent, intent.type, asForeground, callingPackage, null, userHandle)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            cn = am.startService(null, intent, intent.type, asForeground, callingPackage, userHandle)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            cn = am.startService(null, intent, intent.type, callingPackage, userHandle)
        } else {
            cn = am.startService(null, intent, intent.type, userHandle)
        }
        return cn
    }

    /**
     * 向系统底层跨版本、跨用户发送特权广播。
     *
     * ## 版本差异与兼容策略
     * - **Android 6.0+ (API 23+)**：调用带有 AppOps 权限检查码的 [IActivityManager.broadcastIntent]；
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
        res = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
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

    /**
     * 通过底层活动管理器跨版本获取外部内容提供者（External ContentProvider）代理句柄。
     *
     * 该机制允许特权进程绕过标准 ContentResolver 的应用间隔离，直接向系统请求绑定指定 Authority 的底层 Binder 通道。
     *
     * @param name 内容提供者的授权名（Authority）
     * @param userId 目标所属用户标识符
     * @param token 调用者持有的 Binder Token
     * @param tag 可选的特性/来源标签（Android 10+ 支持）
     * @return 成功解析并获取的 [IContentProvider] 接口句柄；不存在或失败时返回 null
     * @throws RemoteException 当底层 IPC 通信失败时抛出
     */
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getContentProviderExternal(
        name: String,
        userId: Int,
        token: IBinder,
        tag: String? = null
    ): IContentProvider? {
        val am: IActivityManager = getActivityManager()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                am.getContentProviderExternal(name, userId, token, tag)?.provider
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                (am.getContentProviderExternal(name, userId, token) as? android.app.ContentProviderHolder)?.provider
            } else {
                (am.getContentProviderExternal(name, userId, token) as? IActivityManager.ContentProviderHolder)?.provider
            }
        } catch (e: NullPointerException) {
            null
        }
    }

    /**
     * 获取指定包名在目标用户空间下正在运行的后台服务列表。
     *
     * ## 降级与跨版本策略
     * 1. 自 Android 7.1.1 (N_MR1) 起，系统限制了普通应用通过 [ActivityManager.getRunningServices] 读取其他应用的服务；
     * 2. 若当前未持有 [ManifestCompat.permission.REAL_GET_TASKS] 权限且具备 dumpsys 执行条件，
     *    优先执行 `dumpsys activity services -p <packageName>` 并通过正则解析获取真实的运行态服务；
     * 3. 否则回退至调用系统底层的 [IActivityManager.getServices]。
     *
     * @param packageName 目标应用程序包名
     * @param userId 目标用户空间标识符（如 0）
     * @return 属于该应用且运行在指定用户空间下的服务信息列表
     */
    @JvmStatic
    public fun getRunningServices(
        packageName: String,
        @UserIdInt userId: Int
    ): List<ActivityManager.RunningServiceInfo> {
        val runningServices: List<ActivityManager.RunningServiceInfo> = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1
            && !SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.REAL_GET_TASKS)
            && canDumpRunningServices()
        ) {
            // Fetch running services by parsing dumpsys output
            getRunningServicesUsingDumpSys(packageName)
        } else {
            // For no-root, this returns services running in the current UID since Android Oreo
            try {
                getActivityManager().getServices(100, 0) ?: emptyList()
            } catch (e: RemoteException) {
                emptyList()
            }
        }

        val res = ArrayList<ActivityManager.RunningServiceInfo>()
        for (info in runningServices) {
            if (info.service?.packageName == packageName && userId == UserHandleHidden.getUserId(info.uid)) {
                res.add(info)
            }
        }
        return res
    }

    /**
     * 获取系统当前正在运行的应用程序进程列表。
     *
     * ## 降级与跨版本策略
     * 1. 自 Android 6.0 (Marshmallow) 起，[ActivityManager.getRunningAppProcesses] 在无特殊特权时仅能返回当前应用自身的进程；
     * 2. 若未持有 [ManifestCompat.permission.REAL_GET_TASKS] 但具备 dumpsys 权限，
     *    执行 `dumpsys activity processes` 并通过正则状态机提取真实的全局进程信息；
     * 3. 否则通过底层活动管理器直接获取。
     *
     * @return 全局正在运行的进程信息列表
     */
    @JvmStatic
    public fun getRunningAppProcesses(): List<ActivityManager.RunningAppProcessInfo> {
        return if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
            && !SelfPermissions.checkSelfOrRemotePermission(ManifestCompat.permission.REAL_GET_TASKS)
            && canDumpRunningServices()
        ) {
            // Fetch running app processes by parsing dumpsys output if root/ADB is disabled
            // and android.permission.DUMP is granted
            getRunningAppProcessesUsingDumpSys()
        } else {
            // For no-root, this returns app processes running in the current UID since Android M
            try {
                getActivityManager().runningAppProcesses ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    /**
     * 依据 UID 强制终止对应应用的所有进程与运行状态。
     *
     * 底层调用系统 [IActivityManager.killUid]，需持有 `android.permission.KILL_UID` 系统级特权。
     *
     * @param uid 目标进程所属的完整 UID
     * @param reason 终止原因描述字符串，可为空
     * @throws RemoteException 当底层 IPC 通信失败时抛出
     */
    @RequiresPermission("android.permission.KILL_UID")
    @Throws(RemoteException::class)
    @JvmStatic
    public fun killUid(uid: Int, reason: String? = null) {
        getActivityManager().killUid(UserHandleHidden.getAppId(uid), UserHandleHidden.getUserId(uid), reason)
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
     * 获取系统非特权（Unprivileged）环境下的原始 [IActivityManager] 远程 Binder 代理接口。
     *
     * 无论当前是否已注入 Root 提权隧道，本接口始终直连当前进程沙箱所属的原始 ActivityManagerService。
     *
     * @return 非特权活动管理器接口句柄
     */
    @JvmStatic
    public fun getActivityManagerUnprivileged(): IActivityManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            IActivityManager.Stub.asInterface(ProxyBinder.getUnprivilegedService(Context.ACTIVITY_SERVICE))
        } else {
            ActivityManagerNative.asInterface(ProxyBinder.getUnprivilegedService(Context.ACTIVITY_SERVICE))
        }
    }

    /**
     * 通过执行 `dumpsys activity processes` 命令获取并解析正在运行的应用进程。
     */
    private fun getRunningAppProcessesUsingDumpSys(): List<ActivityManager.RunningAppProcessInfo> {
        val result = Shell.cmd("dumpsys activity processes").exec()
        if (!result.isSuccess) return emptyList()
        val appProcessDump = result.out
        return parseRunningAppProcesses(appProcessDump)
    }

    /**
     * 解析 `dumpsys activity processes` 的纯文本转储输出，转换为结构化的 [ActivityManager.RunningAppProcessInfo] 列表。
     *
     * ## 解析流程与状态机
     * 1. 扫描匹配 `*...* UID <UID> ProcessRecord{... <PID>:<PROCESS_NAME>/...}` 关键行；
     * 2. 在找到的 ProcessRecord 下方逐行扫描匹配其关联的包列表 `packageList={pkg1, pkg2}`；
     * 3. 构造并回填 [ActivityManager.RunningAppProcessInfo.uid]、[ActivityManager.RunningAppProcessInfo.pid]、
     *    [ActivityManager.RunningAppProcessInfo.processName] 及 [ActivityManager.RunningAppProcessInfo.pkgList]。
     *
     * @param appProcessesDump dumpsys 命令输出的文本行列表
     * @return 解析完成的正在运行的应用进程信息列表
     */
    @VisibleForTesting
    @JvmStatic
    public fun parseRunningAppProcesses(appProcessesDump: List<String>): List<ActivityManager.RunningAppProcessInfo> {
        val runningAppProcessInfos = ArrayList<ActivityManager.RunningAppProcessInfo>()
        var aprMatcher: Matcher
        var pkgrMatcher: Matcher
        var line: String
        val it = appProcessesDump.listIterator()
        if (!it.hasNext()) return runningAppProcessInfos
        aprMatcher = APP_PROCESS_REGEX.matcher(it.next())
        while (it.hasNext()) {
            if (!aprMatcher.find(0)) {
                // No matches found, check the next line
                aprMatcher = APP_PROCESS_REGEX.matcher(it.next())
                continue
            }
            // Matches found
            val uid = aprMatcher.group(1)
            val pid = aprMatcher.group(2)
            val processName = aprMatcher.group(3)
            if (uid == null || pid == null || processName == null) {
                // Criteria didn't match
                aprMatcher = APP_PROCESS_REGEX.matcher(it.next())
                continue
            }
            line = it.next()
            aprMatcher = APP_PROCESS_REGEX.matcher(line)
            while (it.hasNext()) {
                if (aprMatcher.find(0)) {
                    // found next ProcessRecord, no need to continue the search for pkgList
                    break
                }
                pkgrMatcher = PKG_LIST_REGEX.matcher(line)
                if (!pkgrMatcher.find(0)) {
                    // Process didn't match, find next line
                    line = it.next()
                    aprMatcher = APP_PROCESS_REGEX.matcher(line)
                    continue
                }
                // Found a pkgList
                val pkgList = pkgrMatcher.group(1)
                if (pkgList != null) {
                    val info = ActivityManager.RunningAppProcessInfo()
                    info.uid = Integer.decode(uid)
                    info.pid = Integer.decode(pid)
                    info.processName = processName
                    val split = pkgList.split(", ")
                    info.pkgList = split.toTypedArray()
                    runningAppProcessInfos.add(info)
                }
                line = it.next()
                aprMatcher = APP_PROCESS_REGEX.matcher(line)
            }
        }
        return runningAppProcessInfos
    }

    /**
     * 通过执行 `dumpsys activity services -p <packageName>` 获取并解析指定应用的运行态服务。
     */
    private fun getRunningServicesUsingDumpSys(packageName: String): List<ActivityManager.RunningServiceInfo> {
        val result = Shell.cmd("dumpsys activity services -p '$packageName'").exec()
        if (!result.isSuccess) return emptyList()
        val serviceDump = result.out
        return parseRunningServices(serviceDump)
    }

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
                    if (userInfo.isDigitsOnly()) { // UID < 10000
                        info.uid = Integer.decode(userInfo)
                    } else if (userInfo.startsWith("u")) { // u<USER_ID>(a|s)<APP_ID>[i<ISOLATION_ID>]
                        userInfo = userInfo.substring(("u$userId").length) // u<USER_ID> removed
                        val iIdx = userInfo.indexOf('i')
                        val iIndex = if (iIdx == -1) userInfo.length else iIdx
                        if (userInfo.startsWith("a")) {
                            // User app
                            info.uid = UserHandleHidden.getUid(
                                Integer.decode(userId),
                                10000 + Integer.decode(userInfo.substring(1, iIndex))
                            )
                        } else if (userInfo.startsWith("s")) {
                            // System app
                            info.uid = UserHandleHidden.getUid(
                                Integer.decode(userId),
                                Integer.decode(userInfo.substring(1, iIndex))
                            )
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
     * 针对系统服务抛出的 [RemoteException] 进行标准化重抛。
     */
    private fun rethrowFromSystemServer(e: RemoteException): Nothing {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            throw e.rethrowFromSystemServer()
        }
        throw RuntimeException(e)
    }

    /**
     * 内部广播异步接收器存根，基于 Kotlin 协程 [CompletableDeferred] 实现异步向同步/挂起的无缝桥接。
     *
     * 彻底消除传统 Java 锁（`wait`/`notifyAll`）与平台类型强转开销，提供非阻塞挂起 [await] 与同步阻塞 [waitForFinish] 双重能力。
     */
    public class IntentReceiver : IIntentReceiver.Stub() {
        private val deferred = CompletableDeferred<Int>()

        override fun performReceive(
            intent: Intent?,
            resultCode: Int,
            data: String?,
            extras: Bundle?,
            ordered: Boolean,
            sticky: Boolean,
            sendingUser: Int
        ) {
            val line = buildString {
                append("Broadcast completed: result=").append(resultCode)
                if (data != null) append(", data=\"").append(data).append('"')
                if (extras != null) append(", extras: ").append(extras)
            }
            logE(line)
            deferred.complete(resultCode)
        }

        /**
         * 协程非阻塞挂起等待系统广播派发完成，返回最终广播结果码 [resultCode]。
         */
        public suspend fun await(): Int = deferred.await()

        /**
         * 阻塞当前调用线程，等待系统广播派发完成（供非协程调用链使用）。
         */
        public fun waitForFinish(): Int = runBlocking {
            deferred.await()
        }
    }
}
