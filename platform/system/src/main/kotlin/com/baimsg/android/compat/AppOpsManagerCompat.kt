package com.baimsg.android.compat

import android.annotation.SuppressLint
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
import androidx.core.os.ParcelCompat
import com.android.internal.app.IAppOpsService
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.util.MiuiUtils
import com.baimsg.common.ktx.log.logE
import dev.rikka.tools.refine.Refine
import java.lang.reflect.Field
import java.util.Collections
import java.util.Locale

/**
 * Android 应用操作（AppOps）权限框架的跨版本兼容适配层。
 *
 *
 * ## 核心职责与跨版本机制
 * 1. **权限操作模式（Mode）管理**：提供 [setMode]、[resetAllModes] 与 [checkOperation]，支持以特权身份
 *    查询或强行覆写目标应用的权限运行模式（`MODE_ALLOWED`、`MODE_IGNORED`、`MODE_ERRORED`、`MODE_DEFAULT`、`MODE_FOREGROUND`）；
 * 2. **跨版本 UID/Package 模式适配**：Android 6.0 之前仅支持基于包名级别的配置；Android 8.0+ 引入 UID 模式；
 *    针对小米 MIUI / 澎湃 HyperOS 专有扩展操作码自动走单独的包级配置通道；
 * 3. **操作统计与历史回溯**：通过 [getOpsForPackage] 与 [getPackagesForOps] 解析当前或历史权限使用时长、拒绝时间与拒绝频次；
 * 4. **双向编码反解字典**：建立运行时权限与 AppOps Code、名称以及 Switch Code 之间的双向快速映射，
 *    在系统对普通应用屏蔽反射查询的 Android 高版本环境下提供稳定的元数据反解。
 */
@Suppress("DEPRECATION")
@SuppressLint("SoonBlockedPrivateApi", "ObsoleteSdkInt")
public class AppOpsManagerCompat(
    private val mAppOpsService: IAppOpsService = IAppOpsService.Stub.asInterface(
        ProxyBinder.getService(Context.APP_OPS_SERVICE)
    )
) {

    /**
     * AppOps 操作模式取值范围注解（-1 至 5）。
     */
    @IntRange(from = -1, to = 5)
    @Retention(AnnotationRetention.SOURCE)
    public annotation class Mode

    /**
     * AppOps 标志位注解。
     */
    @Retention(AnnotationRetention.SOURCE)
    public annotation class OpFlags

    /**
     * UID 状态注解。
     */
    @Retention(AnnotationRetention.SOURCE)
    public annotation class UidState

    public companion object {
        public fun checkOperation(op: Int, uid: Int, packageName: String): Int {
            return AppOpsManagerCompat().checkOperation(op, uid, packageName)
        }

        public fun checkOpNoThrow(op: Int, uid: Int, packageName: String): Int {
            return AppOpsManagerCompat().checkOpNoThrow(op, uid, packageName)
        }

        /** 标志位：由自身直接调用的操作 */
        @JvmField
        public val OP_FLAG_SELF: Int

        /** 标志位：由受信代理发起的操作 */
        @JvmField
        public val OP_FLAG_TRUSTED_PROXY: Int

        /** 标志位：由非受信代理发起的操作 */
        @JvmField
        public val OP_FLAG_UNTRUSTED_PROXY: Int

        /** 标志位：通过受信代理代为执行的操作 */
        @JvmField
        public val OP_FLAG_TRUSTED_PROXIED: Int

        /** 标志位：通过非受信代理代为执行的操作 */
        @JvmField
        public val OP_FLAG_UNTRUSTED_PROXIED: Int

        /** 标志位集合：包含所有合法标志位 */
        @JvmField
        public val OP_FLAGS_ALL: Int

        /** 标志位集合：包含所有受信标志位 */
        @JvmField
        public val OP_FLAGS_ALL_TRUSTED: Int

        init {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                OP_FLAG_SELF = AppOpsManagerHidden.OP_FLAG_SELF
                OP_FLAG_TRUSTED_PROXY = AppOpsManagerHidden.OP_FLAG_TRUSTED_PROXY
                OP_FLAG_UNTRUSTED_PROXY = AppOpsManagerHidden.OP_FLAG_UNTRUSTED_PROXY
                OP_FLAG_TRUSTED_PROXIED = AppOpsManagerHidden.OP_FLAG_TRUSTED_PROXIED
                OP_FLAG_UNTRUSTED_PROXIED = AppOpsManagerHidden.OP_FLAG_UNTRUSTED_PROXIED
                OP_FLAGS_ALL = AppOpsManagerHidden.OP_FLAGS_ALL
                OP_FLAGS_ALL_TRUSTED = AppOpsManagerHidden.OP_FLAGS_ALL_TRUSTED
            } else {
                OP_FLAG_SELF = 0
                OP_FLAG_TRUSTED_PROXY = 0
                OP_FLAG_UNTRUSTED_PROXY = 0
                OP_FLAG_TRUSTED_PROXIED = 0
                OP_FLAG_UNTRUSTED_PROXIED = 0
                OP_FLAGS_ALL = 0
                OP_FLAGS_ALL_TRUSTED = 0
            }
        }

        /** UID 状态：持久驻留系统进程状态 */
        @JvmField
        public val UID_STATE_PERSISTENT: Int

        /** UID 状态：顶层前台交互活动状态 */
        @JvmField
        public val UID_STATE_TOP: Int

        /** UID 状态：前台定位服务状态 */
        @JvmField
        public val UID_STATE_FOREGROUND_SERVICE_LOCATION: Int

        /** UID 状态：通用前台服务状态 */
        @JvmField
        public val UID_STATE_FOREGROUND_SERVICE: Int

        /** UID 状态：常规前台进程状态 */
        @JvmField
        public val UID_STATE_FOREGROUND: Int

        /** UID 状态：后台运行状态 */
        @JvmField
        public val UID_STATE_BACKGROUND: Int

        /** UID 状态：缓存待销毁状态 */
        @JvmField
        public val UID_STATE_CACHED: Int

        /** 最高优先级 UID 状态 */
        @JvmField
        public val MAX_PRIORITY_UID_STATE: Int

        /** 最低优先级 UID 状态 */
        @JvmField
        public val MIN_PRIORITY_UID_STATE: Int

        init {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                UID_STATE_PERSISTENT = AppOpsManagerHidden.UID_STATE_PERSISTENT
                UID_STATE_TOP = AppOpsManagerHidden.UID_STATE_TOP
                UID_STATE_FOREGROUND_SERVICE = AppOpsManagerHidden.UID_STATE_FOREGROUND_SERVICE
                UID_STATE_FOREGROUND = AppOpsManagerHidden.UID_STATE_FOREGROUND
                UID_STATE_BACKGROUND = AppOpsManagerHidden.UID_STATE_BACKGROUND
                UID_STATE_CACHED = AppOpsManagerHidden.UID_STATE_CACHED
            } else {
                UID_STATE_PERSISTENT = 0
                UID_STATE_TOP = 0
                UID_STATE_FOREGROUND_SERVICE = 0
                UID_STATE_FOREGROUND = 0
                UID_STATE_BACKGROUND = 0
                UID_STATE_CACHED = 0
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                UID_STATE_FOREGROUND_SERVICE_LOCATION = AppOpsManagerHidden.UID_STATE_FOREGROUND_SERVICE_LOCATION
                MAX_PRIORITY_UID_STATE = AppOpsManagerHidden.MAX_PRIORITY_UID_STATE
                MIN_PRIORITY_UID_STATE = AppOpsManagerHidden.MIN_PRIORITY_UID_STATE
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                UID_STATE_FOREGROUND_SERVICE_LOCATION = 0
                MAX_PRIORITY_UID_STATE = UID_STATE_PERSISTENT
                MIN_PRIORITY_UID_STATE = UID_STATE_CACHED
            } else {
                UID_STATE_FOREGROUND_SERVICE_LOCATION = 0
                MAX_PRIORITY_UID_STATE = 0
                MIN_PRIORITY_UID_STATE = 0
            }
        }

        private val sModes = SparseArrayCompat<String>()
        private val sOpToString: Array<String>

        /** 空操作码常量（-1） */
        public const val OP_NONE: Int = AppOpsManagerHidden.OP_NONE

        /**
         * 控制是否允许应用程序在后台常驻运行（Android 7.0+, API 24）。
         */
        @RequiresApi(Build.VERSION_CODES.N)
        @JvmField
        public val OP_RUN_IN_BACKGROUND: Int

        /**
         * 控制是否允许应用程序在后台调度任意后台任务与作业（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        @JvmField
        public val OP_RUN_ANY_IN_BACKGROUND: Int

        /**
         * 原生定义的 AppOps 操作码总数量。
         */
        @JvmField
        public val _NUM_OP: Int = AppOpsManagerHidden._NUM_OP

        init {
            OP_RUN_IN_BACKGROUND = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                AppOpsManagerHidden.OP_RUN_IN_BACKGROUND
            } else {
                0
            }
            OP_RUN_ANY_IN_BACKGROUND = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                AppOpsManagerHidden.OP_RUN_ANY_IN_BACKGROUND
            } else {
                0
            }
        }

        /** 权限名称到对应 AppOp 操作码的映射字典 */
        private val sPermToOp = HashMap<String, Int>()

        /** 没有关联系统权限但由 AppOps 独立控制的操作码集合 */
        @JvmField
        public val sOpWithoutPerms: List<Int>

        init {
            var opToString = emptyArray<String>()
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                try {
                    val sOpToStringField: Field =
                        AppOpsManagerHidden::class.java.getDeclaredField("sOpToString")
                    sOpToStringField.isAccessible = true
                    @Suppress("UNCHECKED_CAST")
                    opToString = sOpToStringField.get(null) as Array<String>
                } catch (e: Exception) {
                    logE("Failed to get sOpToString via reflection", e)
                }
            }
            sOpToString = opToString

            for (field in AppOpsManager::class.java.declaredFields) {
                field.isAccessible = true
                if (field.type == Int::class.javaPrimitiveType && field.name.startsWith("MODE_")) {
                    try {
                        sModes.put(field.getInt(null), field.name)
                    } catch (ignore: IllegalAccessException) {
                    }
                }
            }

            val opWithoutPermsSet = HashSet<Int>()
            for (i in 0 until _NUM_OP) {
                val permission = AppOpsManagerHidden.opToPermission(i)
                if (permission != null) {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
                        sPermToOp[permission] = i
                    }
                } else {
                    opWithoutPermsSet.add(AppOpsManagerHidden.opToSwitch(i))
                }
            }
            sOpWithoutPerms = ArrayList(opWithoutPermsSet)
        }

        /**
         * 判断指定操作码是否为小米 MIUI / 澎湃 HyperOS 专有扩展权限操作码。
         */
        @JvmStatic
        public fun isMiuiOp(op: Int): Boolean {
            return try {
                MiuiUtils.isMiui() && op > AppOpsManagerHidden.MIUI_OP_START
            } catch (e: Throwable) {
                false
            }
        }

        /**
         * 获取当前系统支持的全部 AppOps 操作码列表（若为 MIUI / HyperOS 固件则自动包含专有操作码）。
         */
        @JvmStatic
        public fun getAllOps(): List<Int> {
            val appOps = ArrayList<Int>()
            for (i in 0 until _NUM_OP) {
                appOps.add(i)
            }
            if (MiuiUtils.isMiui()) {
                try {
                    for (op in (AppOpsManagerHidden.MIUI_OP_START + 1) until AppOpsManagerHidden.MIUI_OP_END) {
                        appOps.add(op)
                    }
                } catch (ignore: Exception) {
                }
            }
            return appOps
        }

        /**
         * 获取没有关联系统权限的独立 AppOps 操作码列表。
         */
        @JvmStatic
        public fun getOpsWithoutPermissions(): List<Int> {
            return sOpWithoutPerms
        }

        /**
         * 获取所有已知的模式常量值列表。
         */
        @JvmStatic
        public fun getModeConstants(): List<Int> {
            val list = ArrayList<Int>(sModes.size())
            for (i in 0 until sModes.size()) {
                list.add(sModes.keyAt(i))
            }
            return list
        }

        /**
         * 将模式整数值转换为可读字符串名称（如 `allow`、`ignore`、`deny` 等）。
         */
        @JvmStatic
        public fun modeToName(@IntRange(from = -1) mode: Int): String {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return AppOpsManagerHidden.modeToName(mode)
            }
            val fieldName = sModes.get(mode) ?: return "mode=$mode"
            return when (mode) {
                AppOpsManager.MODE_ALLOWED -> "allow"
                AppOpsManager.MODE_IGNORED -> "ignore"
                AppOpsManager.MODE_ERRORED -> "deny"
                else -> fieldName.substring(5).lowercase(Locale.ROOT)
            }
        }

        /**
         * 获取控制给定操作的主开关操作码（Switch Op）。
         */
        @JvmStatic
        public fun opToSwitch(op: Int): Int {
            return AppOpsManagerHidden.opToSwitch(op)
        }

        /**
         * 将操作码转为对应的公开字符串标识（如 `android:coarse_location`）。
         */
        @JvmStatic
        public fun opToName(op: Int): String {
            return AppOpsManagerHidden.opToName(op)
        }

        /**
         * 获取操作码对应的权限字符串名称；若无对应权限则返回 null。
         */
        @JvmStatic
        public fun opToPermission(op: Int): String? {
            return AppOpsManagerHidden.opToPermission(op)
        }

        /**
         * 获取给定操作码的平台默认分配模式。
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
         * 将权限字符串转换为对应的 AppOps 操作码整数；无对应操作返回 [OP_NONE]。
         */
        @JvmStatic
        public fun permissionToOpCode(permission: String): Int {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                return AppOpsManagerHidden.permissionToOpCode(permission)
            }
            val boxedOpCode = sPermToOp[permission]
            if (boxedOpCode == null || boxedOpCode >= _NUM_OP) {
                return OP_NONE
            }
            return boxedOpCode
        }

        /**
         * 获取与指定权限关联的 AppOp 字符串标识名称。
         */
        @JvmStatic
        public fun permissionToOp(permission: String): String? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                return AppOpsManagerHidden.permissionToOp(permission)
            }
            val opCode = permissionToOpCode(permission)
            if (opCode == OP_NONE) {
                return null
            }
            return sOpToString[opCode]
        }

        /**
         * 从给定的操作项列表中提取指定操作码的运行模式，未找到时回退至系统默认模式。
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
         * 获取指定包名在系统内当前显式配置的所有操作记录项列表。
         */
        @Throws(RemoteException::class)
        @JvmStatic
        public fun getConfiguredOpsForPackage(
            appOpsManager: AppOpsManagerCompat,
            packageName: String,
            uid: Int
        ): List<OpEntry> {
            val packageOpsList = appOpsManager.getOpsForPackage(uid, packageName, null)
            if (packageOpsList.size == 1) {
                return packageOpsList[0].ops
            }
            return emptyList()
        }

        private fun addAllRelevantOpEntriesWithNoOverride(
            opEntries: MutableList<OpEntry>,
            opsForPackage: List<Parcelable>?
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
            val opEntries = ArrayList<OpEntry>()
            for (opEntry in packageOps.ops) {
                opEntries.add(OpEntry(opEntry))
            }
            return PackageOps(packageName, uid, opEntries)
        }
    }

    /**
     * 针对单个包名的 AppOps 操作项集合封装。
     */
    public open class PackageOps(
        public val packageName: String,
        public val uid: Int,
        public val ops: List<OpEntry>
    ) : Parcelable {

        override fun toString(): String {
            return "PackageOps{mPackageName='$packageName', mUid=$uid, mEntries=$ops}"
        }

        override fun describeContents(): Int = 0

        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeString(packageName)
            dest.writeInt(uid)
            dest.writeTypedList(ops)
        }

        protected constructor(source: Parcel) : this(
            packageName = source.readString() ?: "",
            uid = source.readInt(),
            ops = ArrayList<OpEntry>().apply {
                source.readTypedList(this, OpEntry.CREATOR)
            }
        )

        public companion object CREATOR : Parcelable.Creator<PackageOps> {
            override fun createFromParcel(source: Parcel): PackageOps = PackageOps(source)
            override fun newArray(size: Int): Array<PackageOps?> = arrayOfNulls(size)
        }
    }

    /**
     * 单个 AppOp 操作记录的详细状态包装。
     */
    public open class OpEntry(opEntry: Parcelable) : Parcelable {
        private val mOpEntry: AppOpsManagerHidden.OpEntry = Refine.unsafeCast(opEntry)

        protected constructor(source: Parcel) : this(
            ParcelCompat.readParcelable(
                source,
                AppOpsManagerHidden.OpEntry::class.java.classLoader,
                AppOpsManagerHidden.OpEntry::class.java
            ) ?: error("Parcelable OpEntry was null")
        )

        public val op: Int
            get() = mOpEntry.op

        public val name: String
            get() = opToName(op)

        public val permission: String?
            get() = opToPermission(op)

        public val mode: Int
            @Mode get() = mOpEntry.mode

        public val defaultMode: Int
            @Mode get() = opToDefaultMode(op)

        public val time: Long
            get() = getLastAccessTime(OP_FLAGS_ALL)

        public fun getLastAccessTime(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastAccessTime(flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.lastAccessTime
            } else {
                mOpEntry.time
            }
        }

        public fun getLastAccessForegroundTime(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastAccessForegroundTime(flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.lastAccessForegroundTime
            } else {
                mOpEntry.time
            }
        }

        public fun getLastAccessBackgroundTime(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastAccessBackgroundTime(flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.lastAccessBackgroundTime
            } else {
                mOpEntry.time
            }
        }

        public fun getLastAccessTime(
            @UidState fromUidState: Int,
            @UidState toUidState: Int,
            @OpFlags flags: Int
        ): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastAccessTime(fromUidState, toUidState, flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.getLastTimeFor(fromUidState)
            } else {
                mOpEntry.time
            }
        }

        public val rejectTime: Long
            get() = getLastRejectTime(OP_FLAGS_ALL)

        public fun getLastRejectTime(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastRejectTime(flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.lastRejectTime
            } else {
                mOpEntry.rejectTime
            }
        }

        public fun getLastRejectForegroundTime(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastRejectForegroundTime(flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.lastRejectForegroundTime
            } else {
                mOpEntry.rejectTime
            }
        }

        public fun getLastRejectBackgroundTime(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastRejectBackgroundTime(flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.lastRejectBackgroundTime
            } else {
                mOpEntry.rejectTime
            }
        }

        public fun getLastRejectTime(
            @UidState fromUidState: Int,
            @UidState toUidState: Int,
            @OpFlags flags: Int
        ): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastRejectTime(fromUidState, toUidState, flags)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.P) {
                mOpEntry.getLastRejectTimeFor(fromUidState)
            } else {
                mOpEntry.rejectTime
            }
        }

        public val isRunning: Boolean
            get() = mOpEntry.isRunning

        public val duration: Long
            get() = getLastDuration(MAX_PRIORITY_UID_STATE, MIN_PRIORITY_UID_STATE, OP_FLAGS_ALL)

        @RequiresApi(Build.VERSION_CODES.R)
        public fun getLastDuration(@OpFlags flags: Int): Long {
            return mOpEntry.getLastDuration(flags)
        }

        public fun getLastForegroundDuration(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastForegroundDuration(flags)
            } else {
                mOpEntry.duration.toLong()
            }
        }

        public fun getLastBackgroundDuration(@OpFlags flags: Int): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastBackgroundDuration(flags)
            } else {
                mOpEntry.duration.toLong()
            }
        }

        public fun getLastDuration(
            @UidState fromUidState: Int,
            @UidState toUidState: Int,
            @OpFlags flags: Int
        ): Long {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getLastDuration(fromUidState, toUidState, flags)
            } else {
                mOpEntry.duration.toLong()
            }
        }

        @Deprecated("Deprecated in Android R")
        @RequiresApi(Build.VERSION_CODES.M)
        public fun getProxyUid(): Int {
            return mOpEntry.proxyUid
        }

        @Deprecated("Deprecated in Android R")
        public fun getProxyUid(@UidState uidState: Int, @OpFlags flags: Int): Int {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getProxyUid(uidState, flags)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mOpEntry.proxyUid
            } else {
                0
            }
        }

        @Deprecated("Deprecated in Android R")
        @RequiresApi(Build.VERSION_CODES.M)
        public fun getProxyPackageName(): String? {
            return mOpEntry.proxyPackageName
        }

        @Deprecated("Deprecated in Android R")
        public fun getProxyPackageName(@UidState uidState: Int, @OpFlags flags: Int): String? {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                mOpEntry.getProxyPackageName(uidState, flags)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                mOpEntry.proxyPackageName
            } else {
                null
            }
        }

        override fun describeContents(): Int = 0

        override fun writeToParcel(dest: Parcel, flags: Int) {
            dest.writeParcelable(mOpEntry, flags)
        }

        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is OpEntry) return false
            return op == other.op
        }

        override fun hashCode(): Int = op

        public companion object CREATOR : Parcelable.Creator<OpEntry> {
            override fun createFromParcel(source: Parcel): OpEntry = OpEntry(source)
            override fun newArray(size: Int): Array<OpEntry?> = arrayOfNulls(size)
        }
    }

    /**
     * 查询指定包名或 UID 在某操作上的实际执行模式。
     */
    @Mode
    @Throws(RemoteException::class)
    public fun checkOperation(op: Int, uid: Int, packageName: String): Int {
        return mAppOpsService.checkOperation(op, uid, packageName)
    }

    /**
     * 校验权限操作模式，捕获底层异常免受检抛出（等价于 [AppOpsManager.checkOpNoThrow]）。
     */
    @Mode
    public fun checkOpNoThrow(op: Int, uid: Int, packageName: String): Int {
        return try {
            val mode = mAppOpsService.checkOperation(op, uid, packageName)
            if (mode == AppOpsManager.MODE_FOREGROUND) AppOpsManager.MODE_ALLOWED else mode
        } catch (e: RemoteException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                throw e.rethrowFromSystemServer()
            }
            throw RuntimeException(e)
        }
    }

    /**
     * 获取指定 UID 与包名下已配置的操作项列表。
     */
    @RequiresPermission(ManifestCompat.permission.GET_APP_OPS_STATS)
    @Throws(RemoteException::class)
    public fun getOpsForPackage(
        uid: Int,
        packageName: String,
        ops: IntArray?
    ): List<PackageOps> {
        val opEntries = ArrayList<OpEntry>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                addAllRelevantOpEntriesWithNoOverride(opEntries, mAppOpsService.getUidOps(uid, ops))
            } catch (e: NullPointerException) {
                logE("Could not get app ops for UID $uid", e)
            }
        }
        addAllRelevantOpEntriesWithNoOverride(opEntries, mAppOpsService.getOpsForPackage(uid, packageName, ops))
        return Collections.singletonList(PackageOps(packageName, uid, opEntries))
    }

    /**
     * 根据操作码数组检索持有相关操作的所有软件包及其配置记录。
     */
    @RequiresPermission(ManifestCompat.permission.GET_APP_OPS_STATS)
    @Throws(RemoteException::class)
    public fun getPackagesForOps(ops: IntArray?): List<PackageOps> {
        val opsForPackage = mAppOpsService.getPackagesForOps(ops)
        val packageOpsList = ArrayList<PackageOps>()
        if (opsForPackage != null) {
            for (o in opsForPackage) {
                val packageOps: PackageOps = opsConvert(Refine.unsafeCast(o))
                packageOpsList.add(packageOps)
            }
        }
        return packageOpsList
    }

    /**
     * 修改目标应用的 AppOp 操作运行模式。
     */
    @RequiresPermission("android.permission.MANAGE_APP_OPS_MODES")
    @Throws(RemoteException::class)
    public fun setMode(
        op: Int,
        uid: Int,
        packageName: String,
        @Mode mode: Int
    ) {
        if (isMiuiOp(op) || Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            mAppOpsService.setMode(op, uid, packageName, mode)
        } else {
            mAppOpsService.setUidMode(op, uid, mode)
        }
    }

    /**
     * 重置指定用户和包名的所有 AppOps 权限操作模式为系统初始默认状态。
     */
    @RequiresPermission("android.permission.MANAGE_APP_OPS_MODES")
    @Throws(RemoteException::class)
    public fun resetAllModes(@UserIdInt reqUserId: Int, reqPackageName: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            mAppOpsService.resetAllModes(reqUserId, reqPackageName)
        }
    }
}
