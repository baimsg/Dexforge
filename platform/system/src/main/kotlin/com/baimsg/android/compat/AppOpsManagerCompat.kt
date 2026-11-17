@file:Suppress("unused")

package com.baimsg.android.compat

import android.annotation.UserIdInt
import android.app.AppOpsManager
import android.app.AppOpsManagerHidden
import android.content.Context
import android.os.Build
import android.os.Parcel
import android.os.Parcelable
import android.os.RemoteException
import androidx.annotation.IntRange
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.collection.SparseArrayCompat
import com.android.internal.app.IAppOpsService
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid10
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid5_1
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid6
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid7
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid9
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.util.MiuiUtils
import dev.rikka.tools.refine.Refine

/**
 * Android 应用程序操作权限框架（`AppOps` / `IAppOpsService`）的跨版本特权兼容适配层。
 *
 * ## 职责与架构原理
 * 1. **底层 AIDL 通信**：
 *    - 绕过上层权限限制，直接通过 [ProxyBinder] 获取系统底层操作服务 `appops`（`IAppOpsService`）的 Binder 客户端代理；
 * 2. **小米澎湃 OS (HyperOS) / MIUI 自定义 Ops 深度兼容**：
 *    - 小米系统在标准 Android 操作码之外扩展了数十项专有权限控制（`MIUI_OP_START` 到 `MIUI_OP_END`，例如空白通行证、防剪贴板读取、获取应用列表、后台自启等）；
 *    - [isMiuiOp] 自动识别小米专有操作码；在调用 [setMode] 时，MIUI 专有操作必须使用包模式（`setMode`），而 AOSP 标准操作在 Android 6.0+ 上默认走 UID 模式（`setUidMode`）；
 * 3. **全版本统计数据降级适配（Android 5.1 - 14+）**：
 *    - 封装 [PackageOps] 与 [OpEntry]，透明抹平从早期单一时间戳（`time`、`rejectTime`）到 Android 9/10+ 引入的前后台分离统计（Foreground vs Background）、UID 状态分级（Top、Persistent、Foreground Service、Cached 等）及代理调用信息（Proxy UID / Package）；
 * 4. **双向权限映射体系**：
 *    - 维护 [opToPermission] 与 [permissionToOpCode] 的双向转换，并能独立检索无权限绑定的系统隐式操作（[getOpsWithoutPermissions]，例如后台作业运行等）。
 */
public object AppOpsManagerCompat {

    private val mAppOpsService: IAppOpsService by lazy {
        IAppOpsService.Stub.asInterface(ProxyBinder.getService(Context.APP_OPS_SERVICE))
    }

    /**
     * AppOps 模式注解。
     *
     * 常见值：[AppOpsManager.MODE_ALLOWED] (允许)、[AppOpsManager.MODE_IGNORED] (静默忽略)、
     * [AppOpsManager.MODE_ERRORED] (抛出安全异常)、[AppOpsManager.MODE_DEFAULT] (默认策略)、
     * [AppOpsManager.MODE_FOREGROUND] (仅前台运行允许)。
     */
    @IntRange(from = -1, to = 5)
    @Retention(AnnotationRetention.SOURCE)
    public annotation class Mode

    /**
     * AppOp 查询标志：仅统计由调用者自身直接发起的访问记录（Android 10+, API 29）。
     */
    public val OP_FLAG_SELF: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_SELF else 0
    }

    /**
     * AppOp 查询标志：统计由受信任代理发起的访问记录（Android 10+, API 29）。
     */
    public val OP_FLAG_TRUSTED_PROXY: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_TRUSTED_PROXY else 0
    }

    /**
     * AppOp 查询标志：统计由非受信任代理发起的访问记录（Android 10+, API 29）。
     */
    public val OP_FLAG_UNTRUSTED_PROXY: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_UNTRUSTED_PROXY else 0
    }

    /**
     * AppOp 查询标志：统计代表调用者通过受信任代理进行的访问记录（Android 10+, API 29）。
     */
    public val OP_FLAG_TRUSTED_PROXIED: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_TRUSTED_PROXIED else 0
    }

    /**
     * AppOp 查询标志：统计代表调用者通过非受信任代理进行的访问记录（Android 10+, API 29）。
     */
    public val OP_FLAG_UNTRUSTED_PROXIED: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_UNTRUSTED_PROXIED else 0
    }

    /**
     * AppOp 查询标志集合：涵盖所有来源的统计标志集合。
     */
    public val OP_FLAGS_ALL: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAGS_ALL else 0
    }

    /**
     * AppOp 查询标志集合：仅涵盖受信任来源的统计标志集合。
     */
    public val OP_FLAGS_ALL_TRUSTED: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAGS_ALL_TRUSTED else 0
    }

    /**
     * AppOp 来源标志位注解。
     */
    @Retention(AnnotationRetention.SOURCE)
    public annotation class OpFlags

    /**
     * UID 状态：系统常驻核心服务进程状态（Android 9.0+, API 28）。
     */
    public val UID_STATE_PERSISTENT: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_PERSISTENT else 0
    }

    /**
     * UID 状态：当前前台顶层活动进程状态（Android 9.0+, API 28）。
     */
    public val UID_STATE_TOP: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_TOP else 0
    }

    /**
     * UID 状态：持有前台位置服务的进程状态（Android 10+, API 29）。
     */
    public val UID_STATE_FOREGROUND_SERVICE_LOCATION: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.UID_STATE_FOREGROUND_SERVICE_LOCATION else 0
    }

    /**
     * UID 状态：持有普通前台服务的进程状态（Android 9.0+, API 28）。
     */
    public val UID_STATE_FOREGROUND_SERVICE: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_FOREGROUND_SERVICE else 0
    }

    /**
     * UID 状态：处于前台重要感知状态的进程（Android 9.0+, API 28）。
     */
    public val UID_STATE_FOREGROUND: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_FOREGROUND else 0
    }

    /**
     * UID 状态：处于后台运行状态的进程（Android 9.0+, API 28）。
     */
    public val UID_STATE_BACKGROUND: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_BACKGROUND else 0
    }

    /**
     * UID 状态：处于空闲缓存状态的进程（Android 9.0+, API 28）。
     */
    public val UID_STATE_CACHED: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_CACHED else 0
    }

    /**
     * UID 状态的最高优先级阈值。
     */
    public val MAX_PRIORITY_UID_STATE: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.MAX_PRIORITY_UID_STATE else if (isAtLeastAndroid9) UID_STATE_PERSISTENT else 0
    }

    /**
     * UID 状态的最低优先级阈值。
     */
    public val MIN_PRIORITY_UID_STATE: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.MIN_PRIORITY_UID_STATE else if (isAtLeastAndroid9) UID_STATE_CACHED else 0
    }

    /**
     * UID 运行优先级状态注解。
     */
    @Retention(AnnotationRetention.SOURCE)
    public annotation class UidState

    private val sModes = SparseArrayCompat<String>()
    private var sOpToString: Array<String> = emptyArray()

    /**
     * 无效或空操作码。
     */
    public const val OP_NONE: Int = AppOpsManagerHidden.OP_NONE

    /**
     * AppOp 操作码：控制是否允许应用程序在后台常驻运行（Android 7.0+, API 24）。
     */
    @get:RequiresApi(Build.VERSION_CODES.N)
    public val OP_RUN_IN_BACKGROUND: Int by lazy {
        if (isAtLeastAndroid7) AppOpsManagerHidden.OP_RUN_IN_BACKGROUND else 0
    }

    /**
     * AppOp 操作码：控制是否允许应用程序在后台调度任意后台任务与作业（Android 9.0+, API 28）。
     */
    @get:RequiresApi(Build.VERSION_CODES.P)
    public val OP_RUN_ANY_IN_BACKGROUND: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.OP_RUN_ANY_IN_BACKGROUND else 0
    }

    /**
     * Android 平台原生定义的 AppOps 操作码总量。
     */
    public val _NUM_OP: Int = AppOpsManagerHidden._NUM_OP

    /**
     * 权限名称到对应 AppOp 操作码的映射字典。
     */
    private val sPermToOp = HashMap<String, Int>()

    /**
     * 无关联权限但独立由 AppOps 控制的操作码集合（例如后台自启等）。
     */
    private var sOpWithoutPerms: List<Int>

    init {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            // 仅 API 22 及更早版本需要
            runCatching {
                val sOpToStringField = AppOpsManagerHidden::class.java.getDeclaredField("sOpToString")
                sOpToStringField.isAccessible = true
                sOpToString = (sOpToStringField[null] as Array<*>).map { "$it" }.toTypedArray()
            }
        }

        for (field in AppOpsManager::class.java.declaredFields) {
            field.isAccessible = true
            if (field.type == Int::class.javaPrimitiveType && field.name.startsWith("MODE_")) {
                runCatching {
                    sModes.put(
                        field.getInt(
                            null
                        ), field.name
                    )
                }
            }
        }

        val opWithoutPerms = HashSet<Int>()
        for (i in 0 until _NUM_OP) {
            val permission = AppOpsManagerHidden.opToPermission(i)
            if (permission != null) {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                    // 仅 API 22 及更早版本需要
                    sPermToOp[permission] = i
                }
            } else {
                // No permission
                opWithoutPerms.add(AppOpsManagerHidden.opToSwitch(i))
            }
        }
        sOpWithoutPerms = ArrayList<Int>(opWithoutPerms)
    }

    /**
     * 判断指定操作码是否属于小米 MIUI / 澎湃 OS (HyperOS) 专有的扩展 AppOp。
     *
     * @param op 待判断的操作码
     * @return 运行在小米系统且操作码处于 MIUI 专有区间时返回 true
     */
    @JvmStatic
    public fun isMiuiOp(op: Int): Boolean {
        return runCatching {
            MiuiUtils.isMiui() && op > AppOpsManagerHidden.MIUI_OP_START
        }.getOrDefault(false)
    }

    /**
     * 获取当前运行设备支持的全部 AppOps 操作码列表。
     *
     * 包含原生 0 到 `_NUM_OP` 范围；若检测为 MIUI / HyperOS，则自动包含其专有的扩展操作码列表。
     *
     * @return 完整操作码列表
     */
    @JvmStatic
    public fun getAllOps(): List<Int> {
        val appOps: MutableList<Int> = mutableListOf()
        for (i in 0 until _NUM_OP) {
            appOps.add(i)
        }
        if (MiuiUtils.isMiui()) {
            runCatching {
                for (op in AppOpsManagerHidden.MIUI_OP_START + 1 until AppOpsManagerHidden.MIUI_OP_END) {
                    appOps.add(op)
                }
            }
        }
        return appOps
    }

    /**
     * 获取所有没有关联 Android 运行时权限的独立 AppOps 操作码列表。
     *
     * 例如控制后台自启、常驻广播、剪贴板监控等专有行为开关。
     *
     * @return 无权限绑定的操作码列表
     */
    @JvmStatic
    public fun getOpsWithoutPermissions(): List<Int> {
        return sOpWithoutPerms
    }

    /**
     * 获取当前平台支持的所有 AppOps 模式（Mode）常量整数列表。
     *
     * @return 模式常量列表
     */
    @JvmStatic
    public fun getModeConstants(): List<Int> {
        return buildList {
            for (i in 0 until sModes.size()) {
                add(sModes.keyAt(i))
            }
        }
    }

    /**
     * 将操作模式整数（[Mode]）转换为可读的字符串名称。
     *
     * @param mode 模式整数值（如 [AppOpsManager.MODE_ALLOWED]）
     * @return 可读名称字符串（如 `"allow"`, `"ignore"`, `"deny"`, `"foreground"` 等）
     */
    @JvmStatic
    public fun modeToName(@IntRange(from = -1) mode: Int): String {
        if (isAtLeastAndroid9) {
            return AppOpsManagerHidden.modeToName(mode)
        }
        // Fallback for pre28
        val fieldName: String = sModes[mode] ?: return "mode=$mode"
        when (mode) {
            AppOpsManager.MODE_ALLOWED -> return "allow"
            AppOpsManager.MODE_IGNORED -> return "ignore"
            AppOpsManager.MODE_ERRORED -> return "deny"
        }
        return fieldName.substring(5).lowercase()
    }

    /**
     * 检索控制给定操作的主控开关操作码（Switch Op）。
     *
     * 系统常将多个细分操作汇聚到一个主控操作上联动判断。
     *
     * @param op 目标操作码
     * @return 对应的主控开关操作码
     */
    @JvmStatic
    public fun opToSwitch(op: Int): Int {
        return AppOpsManagerHidden.opToSwitch(op)
    }

    /**
     * 获取操作码对应的公开常量字符串名称。
     *
     * @param op 操作码整数
     * @return 操作名称（如 `"COARSE_LOCATION"`, `"READ_CONTACTS"` 等）
     */
    @JvmStatic
    public fun opToName(op: Int): String {
        return AppOpsManagerHidden.opToName(op)
    }

    /**
     * 检索与指定操作码关联的 Android 运行时权限全限定名称。
     *
     * @param op 操作码整数
     * @return 对应的权限字符串（例如 `"android.permission.ACCESS_COARSE_LOCATION"`），若无关联权限则返回 null
     */
    @JvmStatic
    public fun opToPermission(op: Int): String? {
        return AppOpsManagerHidden.opToPermission(op)
    }

    /**
     * 获取指定操作码在系统中的默认初始模式（Default Mode）。
     *
     * @param op 操作码整数
     * @return 默认模式值（如 [AppOpsManager.MODE_ALLOWED] 等）
     */
    @JvmStatic
    public fun opToDefaultMode(op: Int): Int {
        return try {
            AppOpsManagerHidden.opToDefaultMode(op)
        } catch (e: NoSuchMethodError) {
            AppOpsManagerHidden.opToDefaultMode(op, false)
        }
    }

    /**
     * 根据权限名称反查其对应的系统 AppOp 操作码整数。
     *
     * @param permission 权限全限定名称
     * @return 对应的操作码整数；若无对应操作则返回 [OP_NONE]
     */
    @JvmStatic
    public fun permissionToOpCode(permission: String?): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            return AppOpsManagerHidden.permissionToOpCode(permission)
        }
        // Fallback for Lollipop
        val boxedOpCode = sPermToOp[permission]
        return if (boxedOpCode == null || boxedOpCode >= _NUM_OP) {
            OP_NONE
        } else boxedOpCode
    }

    /**
     * 根据权限名称获取其对应的公共 AppOp 字符串名称。
     *
     * @param permission 权限全限定名称
     * @return 对应的公共 AppOp 字符串（如 [AppOpsManager.OPSTR_COARSE_LOCATION]），无对应项时返回 null
     */
    @JvmStatic
    public fun permissionToOp(permission: String?): String? {
        if (isAtLeastAndroid6) {
            return AppOpsManagerHidden.permissionToOp(permission)
        }
        // Fallback for Lollipop
        val opCode: Int = permissionToOpCode(permission)
        return if (opCode == OP_NONE) {
            null
        } else sOpToString[opCode]
    }

    /**
     * 从目标包已配置的操作记录列表（[opEntries]）中查找特定操作的模式，若未显式配置则返回默认模式。
     *
     * @param op 目标操作码
     * @param opEntries 已配置的操作记录列表，可为 null
     * @return 该操作当前的有效模式值
     */
    @JvmStatic
    public fun getModeFromOpEntriesOrDefault(op: Int, opEntries: List<OpEntry>?): Int {
        if (op <= OP_NONE || op >= _NUM_OP || opEntries == null) {
            return AppOpsManager.MODE_IGNORED
        }
        for (opEntry in opEntries) {
            if (opEntry.op == op) {
                return opEntry.mode
            }
        }
        return opToDefaultMode(op)
    }

    /**
     * 获取指定包名与 UID 已显式配置的全部操作记录列表。
     *
     * @param appOpsManager 兼容管理器实例
     * @param packageName 目标包名
     * @param uid 目标 UID
     * @return 已配置的 [OpEntry] 列表
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getConfiguredOpsForPackage(
        appOpsManager: AppOpsManagerCompat,
        packageName: String, uid: Int,
    ): List<OpEntry> {
        val packageOpsList: List<PackageOps> = getOpsForPackage(uid, packageName, null)
        return packageOpsList.firstOrNull()?.ops ?: emptyList()
    }

    /**
     * 查询指定包名与 UID 在特定操作上的实际生效模式（[Mode]）。
     *
     * 此状态代表系统运行时的真实裁决结果，并不一定严格等同于通过 [setMode] 显式赋予的值（可能受到系统默认策略或上层角色覆写）。
     *
     * @param op 目标操作码（OP_*）
     * @param uid 目标用户/应用标识符
     * @param packageName 目标应用程序包名
     * @return 实际生效的操作模式（MODE_*，如 [AppOpsManager.MODE_ALLOWED]）
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Mode
    @Throws(RemoteException::class)
    @JvmStatic
    public fun checkOperation(op: Int, uid: Int, packageName: String?): Int {
        return mAppOpsService.checkOperation(op, uid, packageName)
    }

    /**
     * 安全检查指定操作码的生效模式，与 [AppOpsManager.checkOpNoThrow] 行为一致。
     *
     * 若当前模式为前台允许（[AppOpsManager.MODE_FOREGROUND]），则安全归一化为全量允许 [AppOpsManager.MODE_ALLOWED]。
     *
     * @param op 目标操作码
     * @param uid 目标应用 UID
     * @param packageName 目标应用包名
     * @return 归一化后的操作模式
     */
    @Mode
    @JvmStatic
    public fun checkOpNoThrow(op: Int, uid: Int, packageName: String?): Int {
        return try {
            val mode = mAppOpsService.checkOperation(op, uid, packageName)
            if (mode == AppOpsManager.MODE_FOREGROUND) AppOpsManager.MODE_ALLOWED else mode
        } catch (e: RemoteException) {
            throw e
        }
    }

    /**
     * 查询指定应用程序的全部已配置操作记录与历史统计（[PackageOps]）。
     *
     * 内部聚合了 UID 模式（`getUidOps`，Android 8.0+）与 Package 模式（`getOpsForPackage`）的复合记录，并防止重复。
     *
     * @param uid 目标应用 UID
     * @param packageName 目标应用包名
     * @param ops 准备过滤的操作码数组，传 null 表示全量获取
     * @return 包含对应 [OpEntry] 列表的 [PackageOps] 容器
     * @throws RemoteException 底层 IPC 通信异常
     */
    @RequiresPermission(ManifestCompat.Permission.GET_APP_OPS_STATS)
    @Throws(
        RemoteException::class
    )
    @JvmStatic
    public fun getOpsForPackage(
        uid: Int,
        packageName: String?,
        ops: IntArray?,
    ): List<PackageOps> {
        // Check using uid mode and package mode, override ops in package mode from uid mode
        val opEntries = mutableListOf<OpEntry>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                addAllRelevantOpEntriesWithNoOverride(
                    opEntries, mAppOpsService.getUidOps(uid, ops)
                )
            } catch (e: NullPointerException) {
                logE("AppOpsManagerCompat", "Could not get app ops for UID %d", e, uid)
            }
        }
        addAllRelevantOpEntriesWithNoOverride(
            opEntries, mAppOpsService.getOpsForPackage(uid, packageName, ops)
        )
        return listOf(
            PackageOps(packageName, uid, opEntries)
        )
    }

    /**
     * 批量查询系统中配置了指定操作码的所有应用程序包列表。
     *
     * @param ops 待检索的操作码数组
     * @return 包含已配置信息的 [PackageOps] 列表
     * @throws RemoteException 底层 IPC 通信异常
     */
    @RequiresPermission(ManifestCompat.Permission.GET_APP_OPS_STATS)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getPackagesForOps(ops: IntArray?): List<PackageOps> = buildList {
        val opsForPackage = mAppOpsService.getPackagesForOps(ops)
        opsForPackage?.forEach {
            add(opsConvert(Refine.unsafeCast(it)))
        }
    }

    /**
     * 跨版本设置特定操作码的操作模式（[Mode]）。
     *
     * 模式派发逻辑：
     * - **小米 MIUI / HyperOS 扩展操作码** 或 **Android 6.0 之前**：调用基于包名的 `mAppOpsService.setMode(op, uid, packageName, mode)`；
     * - **AOSP 标准操作码 (Android 6.0+)**：调用全局 UID 模式 `mAppOpsService.setUidMode(op, uid, mode)`。
     *
     * @param op 准备修改的操作码
     * @param uid 目标应用 UID
     * @param packageName 目标应用程序包名
     * @param mode 准备生效的目标模式码 [Mode]（例如允许、静默忽略、前台等）
     * @throws RemoteException 底层 IPC 通信异常
     */
    @RequiresPermission("android.permission.MANAGE_APP_OPS_MODES")
    @Throws(RemoteException::class)
    @JvmStatic
    public fun setMode(
        op: Int,
        uid: Int,
        packageName: String,
        @Mode mode: Int,
    ) {
        if (isMiuiOp(op) || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            // Only package mode works in MIUI-only app ops and before Android M
            mAppOpsService.setMode(op, uid, packageName, mode)
        } else {
            // Set UID mode
            mAppOpsService.setUidMode(op, uid, mode)
        }
    }

    /**
     * 重置指定用户空间下目标应用程序的所有 AppOps 状态为系统默认值。
     *
     * 自 Android 5.1 (Lollipop MR1, API 22) 起支持。
     *
     * @param reqUserId 目标用户标识符
     * @param reqPackageName 目标应用程序包名
     * @throws RemoteException 底层 IPC 通信异常
     */
    @RequiresPermission("android.permission.MANAGE_APP_OPS_MODES")
    @Throws(RemoteException::class)
    @JvmStatic
    public fun resetAllModes(@UserIdInt reqUserId: Int, reqPackageName: String) {
        if (isAtLeastAndroid5_1) {
            mAppOpsService.resetAllModes(reqUserId, reqPackageName)
        }
    }

    private fun addAllRelevantOpEntriesWithNoOverride(
        opEntries: MutableList<OpEntry>,
        opsForPackage: List<Parcelable>?,
    ) {
        if (opsForPackage != null) {
            for (o in opsForPackage) {
                val packageOps: PackageOps = opsConvert(Refine.unsafeCast(o))
                for (opEntry in packageOps.ops) {
                    if (!opEntries.contains(opEntry)) {
                        opEntries.add(opEntry)
                    }
                }
            }
        }
    }

    private fun opsConvert(packageOps: AppOpsManagerHidden.PackageOps): PackageOps {
        val packageName = packageOps.packageName
        val uid = packageOps.uid
        val opEntries = buildList {
            packageOps.ops.forEach { opEntry ->
                add(OpEntry(opEntry))
            }
        }
        return PackageOps(packageName, uid, opEntries)
    }

    /**
     * 应用程序 AppOps 聚合数据契约容器。
     *
     * 聚合了包名、所属 UID 以及该包下所有已配置或有访问统计的 [OpEntry] 列表，实现 [Parcelable] 支持跨进程序列化。
     *
     * @property packageName 目标包名，可为 null（按 UID 检索时）
     * @property uid 目标应用程序 UID
     * @property ops 包含的单项操作详细条目列表
     */
    public data class PackageOps(
        val packageName: String?,
        val uid: Int,
        val ops: List<OpEntry>,
    ) : Parcelable {
        public constructor(parcel: Parcel) : this(
            packageName = parcel.readString(),
            uid = parcel.readInt(),
            ops = ArrayList<OpEntry>().also {
                parcel.readTypedList(
                    it, OpEntry
                )
            })

        override fun describeContents(): Int {
            return 0
        }

        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeString(packageName)
            dest.writeInt(uid)
            dest.writeTypedList(ops)
        }

        public companion object CREATOR : Parcelable.Creator<PackageOps> {
            override fun createFromParcel(source: Parcel): PackageOps {
                return PackageOps(source)
            }

            override fun newArray(size: Int): Array<PackageOps?> {
                return arrayOfNulls(size)
            }
        }
    }


    /**
     * 单项应用程序操作条目（OpEntry）的跨版本统一包装器。
     *
     * ## 机制与跨版本统计
     * 封装系统底层的 [AppOpsManagerHidden.OpEntry]，提供全量访问与拒绝时间戳、前后台持续时长统计：
     * - **Android 5.0 - 8.1**：仅提供单一的 [time]、[rejectTime] 与 [duration]；
     * - **Android 9.0 (Pie)**：引入前后台独立统计属性（`lastAccessForegroundTime`、`lastAccessBackgroundTime` 等）；
     * - **Android 10 (Q)+**：进一步引入基于来源标志位 [OpFlags] 与进程状态区间 [UidState] 的精细化多维指标查询。
     *
     * 具备 [Parcelable] 序列化能力，可安全在进程间直接传递。
     */
    @Suppress("DEPRECATION")
    public class OpEntry(private val opEntry: AppOpsManagerHidden.OpEntry) : Parcelable {

        public constructor(opEntry: Parcelable?) : this(
            opEntry = Refine.unsafeCast(opEntry)
        )

        public constructor(parcel: Parcel?) : this(
            opEntry = AppOpsManagerHidden.OpEntry.CREATOR.createFromParcel(parcel)
        )

        /**
         * 对应的 AppOp 操作码数值（例如 0 代表 COARSE_LOCATION）。
         */
        public val op: Int
            get() = opEntry.op

        /**
         * 操作码对应的公开常量名称（如 `"COARSE_LOCATION"`）。
         */
        public val name: String
            get() = opToName(op)

        /**
         * 与当前操作码关联的 Android 运行时权限全限定名称；无关联权限时为 null。
         */
        public val permission: String?
            get() = opToPermission(op)

        /**
         * 当前操作被配置的生效模式（[Mode]，如允许、忽略或仅前台）。
         */
        @get:Mode
        public val mode: Int
            get() = opEntry.mode

        /**
         * 当前操作码在系统中的默认初始模式。
         */
        @get:Mode
        public val defaultMode: Int
            get() = opToDefaultMode(
                op
            )

        /**
         * 最近一次成功访问受保护资源的时间戳（毫秒 Unix 时间戳）。
         */
        public val time: Long
            get() = getLastAccessTime(OP_FLAGS_ALL)

        /**
         * 按指定的来源标志（[OpFlags]）查询最近一次成功访问时间戳。
         *
         * @param flags 来源标志位集合
         * @return 毫秒时间戳
         */
        public fun getLastAccessTime(@OpFlags flags: Int): Long {
            if (isAtLeastAndroid10) {
                return opEntry.getLastAccessTime(flags)
            } else if (isAtLeastAndroid9) {
                return opEntry.lastAccessTime
            }
            return opEntry.time
        }

        /**
         * 查询应用程序处于前台状态时最近一次成功访问的时间戳。
         *
         * @param flags 来源标志位
         * @return 毫秒时间戳
         */
        public fun getLastAccessForegroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastAccessForegroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastAccessForegroundTime
            } else opEntry.time
        }

        /**
         * 查询应用程序处于后台状态时最近一次成功访问的时间戳。
         *
         * @param flags 来源标志位
         * @return 毫秒时间戳
         */
        public fun getLastAccessBackgroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastAccessBackgroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastAccessBackgroundTime
            } else opEntry.time
        }

        /**
         * 在指定的 UID 状态迁移区间（[fromUidState] -> [toUidState]）及来源标志位下查询最近访问时间戳。
         *
         * @param fromUidState 起始 UID 状态
         * @param toUidState 结束 UID 状态
         * @param flags 来源标志位
         * @return 毫秒时间戳
         */
        public fun getLastAccessTime(
            @UidState fromUidState: Int,
            @UidState toUidState: Int,
            @OpFlags flags: Int,
        ): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastAccessTime(fromUidState, toUidState, flags)
            } else if (isAtLeastAndroid9) {
                opEntry.getLastTimeFor(fromUidState)
            } else opEntry.time
        }

        /**
         * 最近一次被系统安全拦截拒绝访问的时间戳（毫秒 Unix 时间戳）。
         */
        public val rejectTime: Long
            get() = getLastRejectTime(OP_FLAGS_ALL)

        /**
         * 按指定的来源标志（[OpFlags]）查询最近一次被拦截拒绝的时间戳。
         *
         * @param flags 来源标志位集合
         * @return 毫秒时间戳
         */
        public fun getLastRejectTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastRejectTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastRejectTime
            } else opEntry.rejectTime
        }

        /**
         * 查询应用程序处于前台状态时最近一次被拦截拒绝的时间戳。
         *
         * @param flags 来源标志位
         * @return 毫秒时间戳
         */
        public fun getLastRejectForegroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastRejectForegroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastRejectForegroundTime
            } else opEntry.rejectTime
        }

        /**
         * 查询应用程序处于后台状态时最近一次被拦截拒绝的时间戳。
         *
         * @param flags 来源标志位
         * @return 毫秒时间戳
         */
        public fun getLastRejectBackgroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastRejectBackgroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastRejectBackgroundTime
            } else opEntry.rejectTime
        }

        /**
         * 在指定的 UID 状态迁移区间及来源标志位下查询最近拒绝时间戳。
         *
         * @param fromUidState 起始 UID 状态
         * @param toUidState 结束 UID 状态
         * @param flags 来源标志位
         * @return 毫秒时间戳
         */
        public fun getLastRejectTime(
            @UidState fromUidState: Int,
            @UidState toUidState: Int,
            @OpFlags flags: Int,
        ): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastRejectTime(fromUidState, toUidState, flags)
            } else if (isAtLeastAndroid9) {
                opEntry.getLastRejectTimeFor(fromUidState)
            } else opEntry.rejectTime
        }

        /**
         * 查询当前操作是否正在活跃运行中（例如录音、录屏、摄像头预览或后台位置正在持续调用）。
         */
        public val isRunning: Boolean
            get() = opEntry.isRunning

        /**
         * 最近一次成功操作的持续执行时长（毫秒）。
         */
        public val duration: Long
            get() = getLastDuration(
                MAX_PRIORITY_UID_STATE, MIN_PRIORITY_UID_STATE, OP_FLAGS_ALL
            )

        /**
         * 按指定的来源标志（[OpFlags]）查询最近一次操作的持续执行时长（Android 11+, API 30）。
         *
         * @param flags 来源标志位
         * @return 持续毫秒数
         */
        @RequiresApi(Build.VERSION_CODES.R)
        public fun getLastDuration(@OpFlags flags: Int): Long {
            return opEntry.getLastDuration(flags)
        }

        /**
         * 查询应用程序处于前台状态时最近一次操作的持续执行时长。
         *
         * @param flags 来源标志位
         * @return 持续毫秒数
         */
        public fun getLastForegroundDuration(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastForegroundDuration(flags)
            } else opEntry.duration.toLong()
        }

        /**
         * 查询应用程序处于后台状态时最近一次操作的持续执行时长。
         *
         * @param flags 来源标志位
         * @return 持续毫秒数
         */
        public fun getLastBackgroundDuration(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastBackgroundDuration(flags)
            } else opEntry.duration.toLong()
        }

        /**
         * 在指定的 UID 状态迁移区间及来源标志位下查询最近操作持续时长。
         *
         * @param fromUidState 起始 UID 状态
         * @param toUidState 结束 UID 状态
         * @param flags 来源标志位
         * @return 持续毫秒数
         */
        public fun getLastDuration(
            @UidState fromUidState: Int,
            @UidState toUidState: Int,
            @OpFlags flags: Int,
        ): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastDuration(fromUidState, toUidState, flags)
            } else opEntry.duration.toLong()
        }

        /**
         * 代理发起当前操作的对端 UID（自 Android 11 起已废弃）。
         */
        @get:RequiresApi(Build.VERSION_CODES.M)
        @get:Deprecated("")
        public val proxyUid: Int
            // Deprecated in R
            get() = opEntry.proxyUid

        /**
         * 按 UID 状态及来源标志查询代理 UID（自 Android 11 起已废弃）。
         */
        @Deprecated("")
        public fun getProxyUid(@UidState uidState: Int, @OpFlags flags: Int): Int {
            if (isAtLeastAndroid10) {
                return opEntry.getProxyUid(uidState, flags)
            } else if (isAtLeastAndroid6) {
                return opEntry.proxyUid
            }
            return 0
        }

        /**
         * 代理发起当前操作的对端应用包名（自 Android 11 起已废弃）。
         */
        @get:RequiresApi(Build.VERSION_CODES.M)
        @get:Deprecated("")
        public val proxyPackageName: String?
            get() = opEntry.proxyPackageName

        /**
         * 按 UID 状态及来源标志查询代理包名（自 Android 11 起已废弃）。
         */
        @Deprecated("")
        public fun getProxyPackageName(@UidState uidState: Int, @OpFlags flags: Int): String? {
            if (isAtLeastAndroid10) {
                return opEntry.getProxyPackageName(uidState, flags)
            } else if (isAtLeastAndroid6) {
                return opEntry.proxyPackageName
            }
            return null
        }

        // TODO(24/12/20): Get proxy info (From API 30)
        override fun describeContents(): Int {
            return 0
        }

        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeParcelable(opEntry, flags)
        }

        /**
         * [OpEntry] 实例反序列化创建器。
         */
        public companion object CREATOR : Parcelable.Creator<OpEntry> {
            override fun createFromParcel(source: Parcel?): OpEntry {
                return OpEntry(source)
            }

            override fun newArray(size: Int): Array<OpEntry> {
                return arrayOf()
            }
        }

    }

}