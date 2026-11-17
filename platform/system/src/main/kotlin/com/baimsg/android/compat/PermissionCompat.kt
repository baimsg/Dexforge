package com.baimsg.android.compat

import android.annotation.SuppressLint
import android.annotation.UserIdInt
import android.content.pm.ApplicationInfo
import android.content.pm.IPackageManager
import android.content.pm.IPackageManagerN
import android.content.pm.PermissionGroupInfo
import android.content.pm.PermissionInfo
import android.content.pm.permission.SplitPermissionInfoParcelable
import android.os.Build
import android.os.RemoteException
import android.permission.IPermissionManager
import android.util.SparseArray
import androidx.annotation.IntDef
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import com.baimsg.common.ktx.packageutils.isAtLastAndroid14
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid10
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid11
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid12
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid6
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid7
import com.baimsg.common.ktx.packageutils.isAtLeastAndroid8
import com.baimsg.android.compat.PermissionCompat.FLAG_PERMISSION_POLICY_FIXED
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.util.ContextUtils
import dev.rikka.tools.refine.Refine

/**
 * Android 系统权限体系与运行时权限（Runtime Permission）的跨版本兼容适配层。
 *
 * ## 架构与机制演进
 * 1. **服务拆分解耦**：
 *    - **Android 5.0 - Android 10**：系统权限判定与授予逻辑直接聚合在 `PackageManagerService`（[IPackageManager]）中；
 *    - **Android 11 (API 30, R)+**：Google 将权限管理服务完全独立为 [IPermissionManager]（服务名为 `permissionmgr`）；
 *    - **Android 14 (API 34, U)+**：接口扩展增加了设备识别参数（`deviceId`，用于多显示屏与虚拟伴侣设备权限隔离），本类通过 NoSuchMethodError 反射/降级机制自适应兼顾各厂商分支。
 * 2. **细粒度权限标志（Permission Flags）**：
 *    - 维护了从 Android 6.0 (M) 引入运行时权限以来所有的权限状态标志位掩码（用户固定、策略固定、默认授予、受限权限豁免、一次性权限、自动休眠撤销等）。
 * 3. **特权授权与撤销**：
 *    - 在 Shizuku / Root 等提权环境下，无需弹窗直接操控应用的权限状态及标志位。
 */
@Suppress("DEPRECATION")
@SuppressLint("WrongConstant")
public object PermissionCompat {

    /**
     * 无任何权限标志位（默认清零状态）。
     */
    public const val FLAG_PERMISSION_NONE: Int = 0

    /**
     * 权限标志：权限状态由用户主动操作设置（授予或拒绝）。
     *
     * 处于此状态时，应用后续仍可在运行时弹窗请求该权限。
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_USER_SET: Int = 1

    /**
     * 权限标志：权限由用户拒绝且已“固定”（即勾选了“不再询问”）。
     *
     * 处于此状态时，应用调用 `requestPermissions` 不会再弹出授权提示框，系统将直接回调拒绝。
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_USER_FIXED: Int = 1 shl 1

    /**
     * 权限标志：权限状态由设备管理员策略（Device Policy Manager, DPM）固定。
     *
     * 处于此状态时，无论是普通用户还是应用程序自身都无法修改该权限的授权状态。
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_POLICY_FIXED: Int = 1 shl 2

    /**
     * 权限标志：权限已被授予，但为了兼容未适配运行时权限的目标应用（targetSdkVersion < 23）做了特殊约束。
     *
     * 当应用升级并声明支持运行时权限时，系统会在升级过程中自动撤销此临时权限。
     * 在 Android 11+ 已更名为 [FLAG_PERMISSION_REVOKED_COMPAT]。
     */
    @RequiresApi(Build.VERSION_CODES.M)
    @Deprecated("Renamed to {@link #FLAG_PERMISSION_REVOKED_COMPAT}.")
    public const val FLAG_PERMISSION_REVOKE_ON_UPGRADE: Int = 1 shl 3

    /**
     * 权限标志：权限状态因属于系统核心内置应用组件而被系统固定（不可由用户撤销）。
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_SYSTEM_FIXED: Int = 1 shl 4

    /**
     * 权限标志：权限是系统在安装时根据默认应用角色或开箱即用规则默认授予的。
     *
     * 例如系统默认电话应用自动获得拨打电话权限。
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_GRANTED_BY_DEFAULT: Int = 1 shl 5

    /**
     * 权限标志：在任何应用程序组件启动运行之前，必须先经过用户明确审查（Review）。
     *
     * 自 Android 7.0 (API 24, N) 引入，用于部分特定合规地区或旧版兼容审查。
     */
    @RequiresApi(Build.VERSION_CODES.N)
    public const val FLAG_PERMISSION_REVIEW_REQUIRED: Int = 1 shl 6

    /**
     * 权限标志：应用未在清单中明确请求该权限，但系统因兼容性自动补全；一旦应用主动发起请求，此自动补全标志立即撤销。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_REVOKE_WHEN_REQUESTED: Int = 1 shl 7

    /**
     * 权限标志：权限授予后，其使用状态应在系统安全中心或隐私看板中向用户高敏感度展示。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED: Int = 1 shl 8

    /**
     * 权限标志：权限被拒绝后，其使用状态应在系统设置界面中向用户高敏感度展示。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED: Int = 1 shl 9

    /**
     * 权限标志：权限虽属于受限敏感权限（如后台位置、SMS 等），但记录在案的安装器（Installer）为其提供了特例豁免。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT: Int = 1 shl 11

    /**
     * 权限标志：权限属于受限敏感权限，但由系统预置的白名单或安全策略提供了全局豁免。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT: Int = 1 shl 12

    /**
     * 权限标志：从旧版系统无限制环境 OTA 升级至受限环境时，系统为保障应用连续性自动赋予的升级过渡豁免。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT: Int = 1 shl 13

    /**
     * 权限标志：对目标应用强制启用受限权限拦截约束（禁用时敏感 API 返回空值或无操作，而非直接使应用崩溃）。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_APPLY_RESTRICTION: Int = 1 shl 14

    /**
     * 权限标志：权限是由 Android 角色管理器（RoleManager，如默认拨号、短信、浏览器角色）自动派发并管理的。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_GRANTED_BY_ROLE: Int = 1 shl 15

    /**
     * 权限标志：该权限理论上应被撤销，但为了向前兼容旧版应用而保留（数据访问重定向为空值以防崩溃）。
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_REVOKED_COMPAT: Int = FLAG_PERMISSION_REVOKE_ON_UPGRADE

    /**
     * 权限标志：单次授权（One-Time Permission，例如“仅在本次使用时允许”）。
     *
     * 应用程序退入后台或进程被清理后，系统将自动撤销该次授权。
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_ONE_TIME: Int = 1 shl 16

    /**
     * 权限标志：指示该权限是由 Android 系统“应用休眠（Auto-revoke / Hibernation）”策略因长期未启动而自动回收撤销的。
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_AUTO_REVOKED: Int = 1 shl 17

    /**
     * 权限标志：保留给系统权限控制器（PermissionController）专用的高位掩码区域。
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAGS_PERMISSION_RESERVED_PERMISSION_CONTROLLER: Int = 1 shl 28 or (1 shl 29
            ) or (1 shl 30) or (1 shl 31)

    /**
     * 权限受限豁免复合掩码（包含安装器豁免、系统豁免与升级豁免）。
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAGS_PERMISSION_RESTRICTION_ANY_EXEMPT: Int =
        (FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT
                or FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT
                or FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT)

    /**
     * 当前系统运行版本所支持的全部有效权限标志位掩码合集。
     */
    @PermissionFlags
    public var MASK_PERMISSION_FLAGS_ALL: Int = 0

    init {
        var allPerms = FLAG_PERMISSION_NONE
        if (isAtLeastAndroid6) {
            allPerms = allPerms or (FLAG_PERMISSION_USER_SET
                    or FLAG_PERMISSION_USER_FIXED
                    or FLAG_PERMISSION_POLICY_FIXED
                    or FLAG_PERMISSION_REVOKE_ON_UPGRADE
                    or FLAG_PERMISSION_SYSTEM_FIXED
                    or FLAG_PERMISSION_GRANTED_BY_DEFAULT)
        }
        if (isAtLeastAndroid7) {
            allPerms = allPerms or FLAG_PERMISSION_REVIEW_REQUIRED
        }
        if (isAtLeastAndroid10) {
            allPerms = allPerms or (FLAG_PERMISSION_REVOKE_WHEN_REQUESTED
                    or FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED
                    or FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED
                    or FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT
                    or FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT
                    or FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT
                    or FLAG_PERMISSION_APPLY_RESTRICTION
                    or FLAG_PERMISSION_GRANTED_BY_ROLE)
        }
        if (isAtLeastAndroid11) {
            allPerms = allPerms or (FLAG_PERMISSION_REVOKED_COMPAT
                    or FLAG_PERMISSION_ONE_TIME
                    or FLAG_PERMISSION_AUTO_REVOKED)
        }
        MASK_PERMISSION_FLAGS_ALL = allPerms
    }

    /**
     * 获取指定应用程序在特定用户空间下被授予某权限的内部标志位掩码（Permission Flags）。
     *
     * 跨版本调度机制：
     * - **Android 14 (API 34, U)+**：优先调用 `IPermissionManager.getPermissionFlags(packageName, perm, userId)`，
     *   若遇到包含 `deviceId` 参数的定制固件重载抛出 [NoSuchMethodError]，自动回退至传入设备上下文 ID 的重载；
     * - **Android 12 - 13**：调用 `IPermissionManager.getPermissionFlags(packageName, perm, userId)`；
     * - **Android 11**：调用参数顺序颠倒的旧版 `IPermissionManager.getPermissionFlags(perm, packageName, userId)`；
     * - **Android 6.0 - 10**：调用包管理器 `IPackageManager.getPermissionFlags(perm, packageName, userId)`。
     *
     * @param permissionName 目标权限全限定名称（例如 `android.permission.CAMERA`）
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符（User ID，主用户通常为 0）
     * @return 权限标志位掩码合集 [PermissionFlags]，如未获取到或低于 Android 6.0 则返回 [FLAG_PERMISSION_NONE]
     * @throws SecurityException 当调用进程缺少查询特权权限时抛出
     */
    @Suppress("deprecation")
    @RequiresPermission(
        anyOf = [
            ManifestCompat.Permission.GET_RUNTIME_PERMISSIONS,
            ManifestCompat.Permission.GRANT_RUNTIME_PERMISSIONS,
            ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS
        ]
    )
    @PermissionFlags
    @Throws(SecurityException::class)
    public fun getPermissionFlags(
        permissionName: String,
        packageName: String,
        @UserIdInt userId: Int,
    ): Int {
        try {
            if (isAtLastAndroid14) {
                return try {
                    permissionManager.getPermissionFlags(packageName, permissionName, userId)
                } catch (e: NoSuchMethodError) {
                    permissionManager.getPermissionFlags(
                        packageName, permissionName,
                        ContextUtils.getContext().deviceId, userId
                    )
                }
            } else if (isAtLeastAndroid12) {
                return permissionManager.getPermissionFlags(packageName, permissionName, userId)
            } else if (isAtLeastAndroid11) {
                return permissionManager.getPermissionFlags(permissionName, packageName, userId)
            } else if (isAtLeastAndroid6) {
                return PackageManagerCompat.getPackageManager()
                    .getPermissionFlags(permissionName, packageName, userId)
            }
        } catch (e: RemoteException) {
            throw e
        }
        return FLAG_PERMISSION_NONE
    }

    /**
     * 更新指定应用程序特定权限的标志位掩码（Permission Flags）。
     *
     * 采用位掩码替换规则：仅更新 [flagMask] 中指定的位，将其设置为 [flagValues] 中对应的状态。
     *
     * 注意：当 [checkAdjustPolicyFlagPermission] 为 true 且 [flagMask] 包含 [FLAG_PERMISSION_POLICY_FIXED] 时，
     * 调用方通常需要具备 [ManifestCompat.Permission.ADJUST_RUNTIME_PERMISSIONS_POLICY] 权限。
     *
     * @param permissionName 目标权限名称
     * @param packageName 目标应用程序包名
     * @param flagMask 准备修改的标志位掩码范围
     * @param flagValues 写入的新标志位值（必须是 flagMask 的子集）
     * @param checkAdjustPolicyFlagPermission 是否执行策略固定标志检查
     * @param userId 目标用户标识符
     * @throws RemoteException 底层 Binder IPC 通信异常
     */
    @Suppress("deprecation")
    @RequiresPermission(
        anyOf = [
            ManifestCompat.Permission.GET_RUNTIME_PERMISSIONS,
            ManifestCompat.Permission.GRANT_RUNTIME_PERMISSIONS,
            ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS
        ]
    )
    @Throws(RemoteException::class)
    public fun updatePermissionFlags(
        permissionName: String,
        packageName: String,
        @PermissionFlags flagMask: Int,
        @PermissionFlags flagValues: Int,
        checkAdjustPolicyFlagPermission: Boolean,
        @UserIdInt userId: Int,
    ) {
        val pm: IPackageManager = PackageManagerCompat.getPackageManager()
        if (isAtLastAndroid14) {
            try {
                permissionManager.updatePermissionFlags(
                    packageName, permissionName, flagMask, flagValues,
                    checkAdjustPolicyFlagPermission, userId
                )
            } catch (e: NoSuchMethodError) {
                permissionManager.updatePermissionFlags(
                    packageName, permissionName, flagMask, flagValues,
                    checkAdjustPolicyFlagPermission, ContextUtils.getContext().deviceId, userId
                )
            }
        } else if (isAtLeastAndroid12) {
            permissionManager.updatePermissionFlags(
                packageName, permissionName, flagMask, flagValues,
                checkAdjustPolicyFlagPermission, userId
            )
        } else if (isAtLeastAndroid11) {
            permissionManager.updatePermissionFlags(
                permissionName, packageName, flagMask, flagValues,
                checkAdjustPolicyFlagPermission, userId
            )
        } else if (isAtLeastAndroid10) {
            pm.updatePermissionFlags(
                permissionName, packageName, flagMask, flagValues,
                checkAdjustPolicyFlagPermission, userId
            )
        } else if (isAtLeastAndroid6) {
            pm.updatePermissionFlags(permissionName, packageName, flagMask, flagValues, userId)
        }
    }

    /**
     * 跨版本向指定应用程序授予指定运行时权限。
     *
     * 该操作在特权环境下执行，无需向用户展示授权确认弹窗。
     *
     * @param packageName 目标应用程序包名
     * @param permissionName 待授予的运行时权限名称（如 `android.permission.RECORD_AUDIO`）
     * @param userId 目标用户标识符
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Suppress("deprecation")
    @RequiresPermission(ManifestCompat.Permission.GRANT_RUNTIME_PERMISSIONS)
    @Throws(RemoteException::class)
    public fun grantPermission(
        packageName: String,
        permissionName: String,
        @UserIdInt userId: Int,
    ) {
        val pm: IPackageManager = PackageManagerCompat.getPackageManager()
        if (isAtLastAndroid14) {
            try {
                permissionManager.grantRuntimePermission(packageName, permissionName, userId)
            } catch (e: NoSuchMethodError) {
                permissionManager.grantRuntimePermission(
                    packageName, permissionName,
                    ContextUtils.getContext().deviceId, userId
                )
            }
        } else if (isAtLeastAndroid11) {
            permissionManager.grantRuntimePermission(packageName, permissionName, userId)
        } else if (isAtLeastAndroid6) {
            pm.grantRuntimePermission(packageName, permissionName, userId)
        } else {
            pm.grantPermission(packageName, permissionName)
        }
    }

    /**
     * 跨版本从指定应用程序撤销指定运行时权限（默认无撤销原因）。
     *
     * @param packageName 目标应用程序包名
     * @param permissionName 待撤销的运行时权限名称
     * @param userId 目标用户标识符
     * @throws RemoteException 底层 IPC 通信异常
     */
    @RequiresPermission(ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS)
    @Throws(RemoteException::class)
    public fun revokePermission(
        packageName: String,
        permissionName: String,
        @UserIdInt userId: Int,
    ) {
        revokePermission(packageName, permissionName, userId, null)
    }

    /**
     * 跨版本从指定应用程序撤销指定运行时权限，并记录撤销原因。
     *
     * @param packageName 目标应用程序包名
     * @param permissionName 待撤销的运行时权限名称
     * @param userId 目标用户标识符
     * @param reason 撤销原因字符串（可为 null，用于写入安全审计日志）
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Suppress("deprecation")
    @RequiresPermission(ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS)
    @Throws(RemoteException::class)
    public fun revokePermission(
        packageName: String,
        permissionName: String,
        @UserIdInt userId: Int,
        reason: String?,
    ) {
        val pm: IPackageManager = PackageManagerCompat.getPackageManager()
        if (isAtLastAndroid14) {
            try {
                permissionManager.revokeRuntimePermission(
                    packageName,
                    permissionName,
                    userId,
                    reason
                )
            } catch (e: NoSuchMethodError) {
                permissionManager.revokeRuntimePermission(
                    packageName, permissionName,
                    ContextUtils.getContext().deviceId, userId, reason
                )
            }
        } else if (isAtLeastAndroid11) {
            permissionManager.revokeRuntimePermission(packageName, permissionName, userId, reason)
        } else if (isAtLeastAndroid6) {
            pm.revokeRuntimePermission(packageName, permissionName, userId)
        } else {
            pm.revokePermission(packageName, permissionName)
        }
    }

    /**
     * 跨版本检查特定包名在指定用户空间下是否已被授予某权限。
     *
     * @param permissionName 待校验的权限名称
     * @param packageName 目标应用程序包名
     * @param userId 目标用户标识符
     * @return [PackageManager.PERMISSION_GRANTED] (0) 或 [PackageManager.PERMISSION_DENIED] (-1)
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Suppress("deprecation")
    @Throws(RemoteException::class)
    public fun checkPermission(
        permissionName: String,
        packageName: String,
        @UserIdInt userId: Int,
    ): Int {
        val pm: IPackageManager = PackageManagerCompat.getPackageManager()
        return if (isAtLeastAndroid6) {
            pm.checkPermission(permissionName, packageName, userId)
        } else {
            pm.checkPermission(permissionName, packageName)
        }
    }

    /**
     * 跨版本查询特定权限的元数据定义（[PermissionInfo]）。
     *
     * @param permissionName 待查询的权限全限定名称
     * @param packageName 声明该权限的包名（Android 8.0+ 支持；低于 8.0 时由系统自动推断）
     * @param flags 查询控制标志位
     * @return 权限元数据实例，未找到时返回 null
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Suppress("deprecation")
    @Throws(RemoteException::class)
    public fun getPermissionInfo(
        permissionName: String?,
        packageName: String?,
        flags: Int,
    ): PermissionInfo? {
        val pm: IPackageManager = PackageManagerCompat.getPackageManager()
        return if (isAtLeastAndroid11) {
            permissionManager.getPermissionInfo(permissionName, packageName, flags)
        } else if (isAtLeastAndroid8) {
            pm.getPermissionInfo(permissionName, packageName, flags)
        } else pm.getPermissionInfo(permissionName, flags)
    }

    /**
     * 跨版本查询权限所属组的元数据信息（[PermissionGroupInfo]）。
     *
     * @param groupName 权限组名称（如 `android.permission-group.CAMERA`）
     * @param flags 查询控制标志位
     * @return 权限组元数据信息
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Suppress("deprecation")
    @Throws(RemoteException::class)
    public fun getPermissionGroupInfo(groupName: String?, flags: Int): PermissionGroupInfo {
        return if (isAtLeastAndroid11) {
            permissionManager.getPermissionGroupInfo(groupName, flags)
        } else PackageManagerCompat.getPackageManager().getPermissionGroupInfo(groupName, flags)
    }

    /**
     * 跨版本查询指定权限组下的所有从属权限列表。
     *
     * @param groupName 目标权限组名称
     * @param flags 查询控制标志位
     * @return 该权限组下的所有 [PermissionInfo] 列表
     * @throws RemoteException 底层 IPC 通信异常
     */
    @Suppress("deprecation")
    @Throws(RemoteException::class)
    public fun queryPermissionsByGroup(groupName: String?, flags: Int): List<PermissionInfo> {
        return if (isAtLeastAndroid11) {
            permissionManager.queryPermissionsByGroup(groupName, flags).list
        } else {
            val pm: IPackageManager = PackageManagerCompat.getPackageManager()
            if (isAtLeastAndroid7) {
                val pmN = Refine.unsafeCast<IPackageManagerN>(pm)
                pmN.queryPermissionsByGroup(groupName, flags).list
            } else pm.queryPermissionsByGroup(groupName, flags)
        }
    }

    /**
     * 获取系统定义的拆分权限规则列表（Split Permissions）。
     *
     * 拆分权限机制自 Android 10 (Q, API 29) 引入。当应用目标 SDK 低于某一版本时，请求一个较宽泛的旧权限
     * 会被系统自动拆分并衍生附加的新权限（例如请求前台位置自动附带申请后台位置权限）。
     *
     * @return 系统定义的 [SplitPermissionInfoParcelable] 列表；低于 Android 10 返回空列表
     * @throws RemoteException 底层 IPC 通信异常
     */
    @get:Throws(RemoteException::class)
    public val splitPermissions: List<SplitPermissionInfoParcelable>
        get() {
            if (isAtLeastAndroid11) {
                return permissionManager.getSplitPermissions()
            } else if (isAtLeastAndroid10) {
                return PackageManagerCompat.getPackageManager().getSplitPermissions()
            }
            return emptyList()
        }

    /**
     * 判断操作策略固定（Policy Fixed）标志位时是否必须校验 [ManifestCompat.Permission.ADJUST_RUNTIME_PERMISSIONS_POLICY]。
     *
     * @param info 目标应用程序信息
     * @return 当目标应用 `targetSdkVersion >= Android 10 (Q)` 时返回 true
     */
    public fun getCheckAdjustPolicyFlagPermission(info: ApplicationInfo): Boolean {
        return info.targetSdkVersion >= Build.VERSION_CODES.Q
    }

    /**
     * 获取 Android 11+ 底层权限管理核心服务（`permissionmgr`）的 Binder 客户端代理。
     */
    public val permissionManager: IPermissionManager
        get() = IPermissionManager.Stub.asInterface(ProxyBinder.getService("permissionmgr"))

    /**
     * 将权限标志位整数按位拆解为 SparseArray 字典映射（位 -> 字符串名称）。
     *
     * @param flags 权限标志位掩码整数
     * @return 映射字典
     */
    @SuppressLint("WrongConstant")
    public fun getPermissionFlagsWithString(@PermissionFlags flags: Int): SparseArray<String> {
        val permissionFlagsWithString = SparseArray<String>()
        for (i in 0..17) {
            if (flags and (1 shl i) != 0) {
                permissionFlagsWithString.put(1 shl i, permissionFlagToString(1 shl i))
            }
        }
        return permissionFlagsWithString
    }

    /**
     * 将单一权限标志位整数转为其可读的名称常量字符串。
     *
     * @param flag 单一权限标志位
     * @return 易读的常量名称字符串（如 `"USER_SET"`, `"POLICY_FIXED"` 等）
     */
    @SuppressLint("NewApi")
    public fun permissionFlagToString(@PermissionFlags flag: Int): String {
        return when (flag) {
            FLAG_PERMISSION_GRANTED_BY_DEFAULT -> "GRANTED_BY_DEFAULT"
            FLAG_PERMISSION_POLICY_FIXED -> "POLICY_FIXED"
            FLAG_PERMISSION_SYSTEM_FIXED -> "SYSTEM_FIXED"
            FLAG_PERMISSION_USER_SET -> "USER_SET"
            FLAG_PERMISSION_USER_FIXED -> "USER_FIXED"
            FLAG_PERMISSION_REVIEW_REQUIRED -> "REVIEW_REQUIRED"
            FLAG_PERMISSION_REVOKE_WHEN_REQUESTED -> "REVOKE_WHEN_REQUESTED"
            FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED -> "USER_SENSITIVE_WHEN_GRANTED"
            FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED -> "USER_SENSITIVE_WHEN_DENIED"
            FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT -> "RESTRICTION_INSTALLER_EXEMPT"
            FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT -> "RESTRICTION_SYSTEM_EXEMPT"
            FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT -> "RESTRICTION_UPGRADE_EXEMPT"
            FLAG_PERMISSION_APPLY_RESTRICTION -> "APPLY_RESTRICTION"
            FLAG_PERMISSION_GRANTED_BY_ROLE -> "GRANTED_BY_ROLE"
            FLAG_PERMISSION_REVOKED_COMPAT -> "REVOKED_COMPAT"
            FLAG_PERMISSION_ONE_TIME -> "ONE_TIME"
            FLAG_PERMISSION_AUTO_REVOKED -> "AUTO_REVOKED"
            else -> flag.toString()
        }
    }

    /**
     * 授予或撤销权限时设置的权限标志位整数注解（[FLAG_PERMISSION_*]）。
     */
    @SuppressLint("NewApi")
    @RequiresApi(Build.VERSION_CODES.M)
    @IntDef(
        flag = true,
        value = [
            FLAG_PERMISSION_NONE,
            FLAG_PERMISSION_USER_SET,
            FLAG_PERMISSION_USER_FIXED,
            FLAG_PERMISSION_POLICY_FIXED,
//            FLAG_PERMISSION_REVOKE_ON_UPGRADE,
            FLAG_PERMISSION_SYSTEM_FIXED,
            FLAG_PERMISSION_GRANTED_BY_DEFAULT,
            FLAG_PERMISSION_REVIEW_REQUIRED,
            FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED,
            FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED,
            FLAG_PERMISSION_REVOKE_WHEN_REQUESTED,
            FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT,
            FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT,
            FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT,
            FLAG_PERMISSION_APPLY_RESTRICTION,
            FLAG_PERMISSION_GRANTED_BY_ROLE,
            FLAG_PERMISSION_REVOKED_COMPAT,
            FLAG_PERMISSION_ONE_TIME,
            FLAG_PERMISSION_AUTO_REVOKED
        ]
    )
    @Retention(AnnotationRetention.SOURCE)
    public annotation class PermissionFlags
}
