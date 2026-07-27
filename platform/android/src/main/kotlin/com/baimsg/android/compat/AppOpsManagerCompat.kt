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
 * Create by Baimsg on 2023/12/9
 *
 **/
public object AppOpsManagerCompat {

    private val mAppOpsService: IAppOpsService by lazy {
        IAppOpsService.Stub.asInterface(ProxyBinder.getService(Context.APP_OPS_SERVICE))
    }

    @IntRange(from = -1, to = 5)
    @Retention(AnnotationRetention.SOURCE)
    public annotation class Mode

    public val OP_FLAG_SELF: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_SELF else 0
    }

    public val OP_FLAG_TRUSTED_PROXY: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_TRUSTED_PROXY else 0
    }

    public val OP_FLAG_UNTRUSTED_PROXY: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_UNTRUSTED_PROXY else 0
    }

    public val OP_FLAG_TRUSTED_PROXIED: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_TRUSTED_PROXIED else 0
    }

    public val OP_FLAG_UNTRUSTED_PROXIED: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAG_UNTRUSTED_PROXIED else 0
    }

    public val OP_FLAGS_ALL: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAGS_ALL else 0
    }

    public val OP_FLAGS_ALL_TRUSTED: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.OP_FLAGS_ALL_TRUSTED else 0
    }

    @Retention(AnnotationRetention.SOURCE)
    public annotation class OpFlags

    public val UID_STATE_PERSISTENT: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_PERSISTENT else 0
    }

    public val UID_STATE_TOP: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_TOP else 0
    }

    public val UID_STATE_FOREGROUND_SERVICE_LOCATION: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.UID_STATE_FOREGROUND_SERVICE_LOCATION else 0
    }

    public val UID_STATE_FOREGROUND_SERVICE: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_FOREGROUND_SERVICE else 0
    }

    public val UID_STATE_FOREGROUND: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_FOREGROUND else 0
    }

    public val UID_STATE_BACKGROUND: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_BACKGROUND else 0
    }

    public val UID_STATE_CACHED: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.UID_STATE_CACHED else 0
    }

    public val MAX_PRIORITY_UID_STATE: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.MAX_PRIORITY_UID_STATE else if (isAtLeastAndroid9) UID_STATE_PERSISTENT else 0
    }

    public val MIN_PRIORITY_UID_STATE: Int by lazy {
        if (isAtLeastAndroid10) AppOpsManagerHidden.MIN_PRIORITY_UID_STATE else if (isAtLeastAndroid9) UID_STATE_CACHED else 0
    }

    @Retention(AnnotationRetention.SOURCE)
    public annotation class UidState

    private val sModes = SparseArrayCompat<String>()
    private var sOpToString: Array<String> = emptyArray()
    public const val OP_NONE: Int = AppOpsManagerHidden.OP_NONE

    /**
     * 控制是否允许应用程序在后台运行.
     */
    @get:RequiresApi(Build.VERSION_CODES.N)
    public val OP_RUN_IN_BACKGROUND: Int by lazy {
        if (isAtLeastAndroid7) AppOpsManagerHidden.OP_RUN_IN_BACKGROUND else 0
    }

    /**
     * 在后台运行作业
     */
    @get:RequiresApi(Build.VERSION_CODES.P)
    public val OP_RUN_ANY_IN_BACKGROUND: Int by lazy {
        if (isAtLeastAndroid9) AppOpsManagerHidden.OP_RUN_ANY_IN_BACKGROUND else 0
    }

    public val _NUM_OP: Int = AppOpsManagerHidden._NUM_OP

    /**
     * 从权限映射到相应的应用程序操作.
     */
    private val sPermToOp = HashMap<String, Int>()

    /**
     * 某些操作没有任何与其关联的权限，并且默认情况下处于启用状态
     * 我们对这些ops的父母感兴趣.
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

    @JvmStatic
    public fun isMiuiOp(op: Int): Boolean {
        return runCatching {
            MiuiUtils.isMiui() && op > AppOpsManagerHidden.MIUI_OP_START
        }.getOrDefault(false)
    }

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

    @JvmStatic
    public fun getOpsWithoutPermissions(): List<Int> {
        return sOpWithoutPerms
    }

    @JvmStatic
    public fun getModeConstants(): List<Int> {
        return buildList {
            for (i in 0 until sModes.size()) {
                add(sModes.keyAt(i))
            }
        }
    }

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
     * 检索控制给定操作的操作开关.
     */
    @JvmStatic
    public fun opToSwitch(op: Int): Int {
        return AppOpsManagerHidden.opToSwitch(op)
    }

    @JvmStatic
    public fun opToName(op: Int): String {
        return AppOpsManagerHidden.opToName(op)
    }

    /**
     * 检索与操作关联的权限，如果没有则返回 null.
     */
    @JvmStatic
    public fun opToPermission(op: Int): String? {
        return AppOpsManagerHidden.opToPermission(op)
    }

    /**
     * 检索操作的默认模式.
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
     * 检索权限的应用程序操作码，如果没有权限，则检索 [.OP_NONE].
     * 该API旨在用于将运行时或 app op 权限映射到相应的应用程序操作.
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
     * 获取与给定权限关联的应用程序操作名称.
     * 应用程序操作名称是此类中定义的公共常量之一，例如“#OPSTR_COARSE_LOCATION”.
     * 该API旨在用于将运行时权限映射到相应的应用程序操作.
     *
     * @param permission The permission.
     * @return The app op associated with the permission or null.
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
     * 获取给定包或 uid 的操作模式.
     * 这表示实际工作状态，不一定是使用[.setMode]设置的相同模式.
     *
     * @param op          One of the OP_*
     * @param uid         User ID for the package(s)
     * @param packageName Name of the package
     * @return One of the MODE_*
     */
    @Mode
    @Throws(RemoteException::class)
    @JvmStatic
    public fun checkOperation(op: Int, uid: Int, packageName: String?): Int {
        return mAppOpsService.checkOperation(op, uid, packageName)
    }

    /**
     * 与 [AppOpsManager.checkOpNoThrow] 相同 与应用程序管理器本身一起使用.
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

    @RequiresPermission(ManifestCompat.Permission.GET_APP_OPS_STATS)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun getPackagesForOps(ops: IntArray?): List<PackageOps> = buildList {
        val opsForPackage = mAppOpsService.getPackagesForOps(ops)
        opsForPackage?.forEach {
            add(opsConvert(Refine.unsafeCast(it)))
        }
    }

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


    @Suppress("DEPRECATION")
    public class OpEntry(private val opEntry: AppOpsManagerHidden.OpEntry) : Parcelable {

        public constructor(opEntry: Parcelable?) : this(
            opEntry = Refine.unsafeCast(opEntry)
        )

        public constructor(parcel: Parcel?) : this(
            opEntry = AppOpsManagerHidden.OpEntry.CREATOR.createFromParcel(parcel)
        )

        public val op: Int
            get() = opEntry.op

        public val name: String
            get() = opToName(op)

        public val permission: String?
            get() = opToPermission(op)

        @get:Mode
        public val mode: Int
            get() = opEntry.mode

        @get:Mode
        public val defaultMode: Int
            get() = opToDefaultMode(
                op
            )

        public val time: Long
            get() = getLastAccessTime(OP_FLAGS_ALL)

        public fun getLastAccessTime(@OpFlags flags: Int): Long {
            if (isAtLeastAndroid10) {
                return opEntry.getLastAccessTime(flags)
            } else if (isAtLeastAndroid9) {
                return opEntry.lastAccessTime
            }
            return opEntry.time
        }

        public fun getLastAccessForegroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastAccessForegroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastAccessForegroundTime
            } else opEntry.time
        }

        public fun getLastAccessBackgroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastAccessBackgroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastAccessBackgroundTime
            } else opEntry.time
        }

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

        public val rejectTime: Long
            get() = getLastRejectTime(OP_FLAGS_ALL)

        public fun getLastRejectTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastRejectTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastRejectTime
            } else opEntry.rejectTime
        }

        public fun getLastRejectForegroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastRejectForegroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastRejectForegroundTime
            } else opEntry.rejectTime
        }

        public fun getLastRejectBackgroundTime(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastRejectBackgroundTime(flags)
            } else if (isAtLeastAndroid9) {
                opEntry.lastRejectBackgroundTime
            } else opEntry.rejectTime
        }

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

        public val isRunning: Boolean
            get() = opEntry.isRunning

        public val duration: Long
            get() = getLastDuration(
                MAX_PRIORITY_UID_STATE, MIN_PRIORITY_UID_STATE, OP_FLAGS_ALL
            )

        @RequiresApi(Build.VERSION_CODES.R)
        public fun getLastDuration(@OpFlags flags: Int): Long {
            return opEntry.getLastDuration(flags)
        }

        public fun getLastForegroundDuration(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastForegroundDuration(flags)
            } else opEntry.duration.toLong()
        }

        public fun getLastBackgroundDuration(@OpFlags flags: Int): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastBackgroundDuration(flags)
            } else opEntry.duration.toLong()
        }

        public fun getLastDuration(
            @UidState fromUidState: Int,
            @UidState toUidState: Int,
            @OpFlags flags: Int,
        ): Long {
            return if (isAtLeastAndroid10) {
                opEntry.getLastDuration(fromUidState, toUidState, flags)
            } else opEntry.duration.toLong()
        }

        @get:RequiresApi(Build.VERSION_CODES.M)
        @get:Deprecated("")
        public val proxyUid: Int
            // Deprecated in R
            get() = opEntry.proxyUid

        // Deprecated in R
        @Deprecated("")
        public fun getProxyUid(@UidState uidState: Int, @OpFlags flags: Int): Int {
            if (isAtLeastAndroid10) {
                return opEntry.getProxyUid(uidState, flags)
            } else if (isAtLeastAndroid6) {
                return opEntry.proxyUid
            }
            return 0
        }

        @get:RequiresApi(Build.VERSION_CODES.M)
        @get:Deprecated("")
        public val proxyPackageName: String?
            get() = opEntry.proxyPackageName

        // Deprecated in R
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