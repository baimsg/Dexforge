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
 * Create by Baimsg on 2024/5/14
 *
 **/
@Suppress("DEPRECATION")
@SuppressLint("WrongConstant")
public object PermissionCompat {


    public const val FLAG_PERMISSION_NONE: Int = 0

    /**
     * 权限标志：权限由用户设置为当前状态，应用程序仍然可以在运行时请求它.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_USER_SET: Int = 1

    /**
     * 权限标志：权限由用户设置为当前状态，并且已修复，即应用程序无法再请求此权限.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_USER_FIXED: Int = 1 shl 1

    /**
     * 权限标志：权限由设备策略设置为当前状态，应用程序和用户都无法更改其状态.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_POLICY_FIXED: Int = 1 shl 2

    /**
     * 权限标志：权限设置为已授予状态，但对其所保护的资源的访问受到其他方式的限制，
     * 以便能够撤销对不支持运行时权限的旧版应用程序的权限.
     * 如果由于应用程序更新为支持运行时权限而将该权限升级为运行时，则该权限将在升级过程中被撤销.
     *
     */
    @RequiresApi(Build.VERSION_CODES.M)
    @Deprecated("Renamed to {@link #FLAG_PERMISSION_REVOKED_COMPAT}.")
    public const val FLAG_PERMISSION_REVOKE_ON_UPGRADE: Int = 1 shl 3

    /**
     * 权限标志：权限设置为当前状态，因为应用程序是系统的一部分的组件.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_SYSTEM_FIXED: Int = 1 shl 4

    /**
     * 权限标志：默认情况下授予该权限，因为它启用了预期开箱即用的应用程序功能，以提供流畅的用户体验.
     * 例如手机应用需要有手机权限.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_GRANTED_BY_DEFAULT: Int = 1 shl 5

    /**
     * 权限标志：在任何应用程序组件运行之前必须先审查权限.
     */
    @RequiresApi(Build.VERSION_CODES.N)
    public const val FLAG_PERMISSION_REVIEW_REQUIRED: Int = 1 shl 6

    /**
     * 权限标志：应用未明确请求但系统自动添加的权限 一旦应用明确请求就撤销.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_REVOKE_WHEN_REQUESTED: Int = 1 shl 7

    /**
     * 权限标志：授予权限时，应使用户高度可见的权限使用情况.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED: Int = 1 shl 8

    /**
     * 权限标志：当被拒绝时，权限的使用应该对用户高度可见.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED: Int = 1 shl 9

    /**
     * 权限标志：权限受到限制，但应用程序不受限制，并允许以完整形式保留此权限，并且豁免由记录在案的安装程序提供.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT: Int = 1 shl 11

    /**
     * 权限标志：权限受到限制，但应用程序不受限制，并允许以完整形式保留此权限，并且由于其权限策略，系统提供了豁免.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT: Int = 1 shl 12

    /**
     * 权限标志：权限受到限制，但应用程序不受限制，允许保留该权限，
     * 并且从不限制权限的操作系统版本升级到有权限的操作系统版本时，系统提供豁免 受限制的.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT: Int = 1 shl 13

    /**
     * 权限标志：权限已禁用，但可以授予 如果禁用，受权限保护的数据应受到无操作（空列表、默认错误等）的保护，而不是使客户端崩溃.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_APPLY_RESTRICTION: Int = 1 shl 14

    /**
     * 权限标志：由于应用程序拥有角色而授予权限.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_GRANTED_BY_ROLE: Int = 1 shl 15

    /**
     * 权限标志：该权限应该已被撤销，但为了兼容性而保留.
     * 受权限保护的数据应该受到无操作（空列表、默认错误等）的保护，而不是使客户端崩溃.
     * 如果应用程序升级支持，该权限将被撤销.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_REVOKED_COMPAT: Int = FLAG_PERMISSION_REVOKE_ON_UPGRADE

    /**
     * 权限标志：该权限是一次性的，应在应用程序不活动时自动撤销
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_ONE_TIME: Int = 1 shl 16

    /**
     * 权限标志：权限是否被自动撤销撤销.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_AUTO_REVOKED: Int = 1 shl 17

    /**
     * 权限标志：保留供权限控制器使用.
     * 除了权限控制器之外的平台和任何包不应假定有关这些标志的任何定义.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAGS_PERMISSION_RESERVED_PERMISSION_CONTROLLER: Int = 1 shl 28 or (1 shl 29
            ) or (1 shl 30) or (1 shl 31)

    /**
     * 权限标志：按位或所有权限标志允许豁免受限权限.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAGS_PERMISSION_RESTRICTION_ANY_EXEMPT: Int =
        (FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT
                or FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT
                or FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT)

    /**
     * 所有权限标志的掩码.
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
     * 将一组标志替换为另一个标志或“0”.
     * 当 checkAdjustPolicyFlagPermission 为“true”且 flagMask 具有
     * [FLAG_PERMISSION_POLICY_FIXED] 时，需要 [ManifestCompat.permission.ADJUST_RUNTIME_PERMISSIONS_POLICY]].
     *
     * @param flagMask   The flags to be replaced
     * @param flagValues The new flags to set (is a subset of flagMask)
     * @see [PermissionFlagsTest.java](https://cs.android.com/android/platform/superproject/+/master:cts/tests/tests/permission/src/android/permission/cts/PermissionFlagsTest.java)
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
     * 授予许可 可能还需要 [ManifestCompat.permission.ADJUST_RUNTIME_PERMISSIONS_POLICY].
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
     * 撤销许可 可能还需要 [ManifestCompat.Permission.ADJUST_RUNTIME_PERMISSIONS_POLICY].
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
     * 撤销许可 可能还需要 [ManifestCompat.Permission.ADJUST_RUNTIME_PERMISSIONS_POLICY].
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

    @Suppress("deprecation")
    @Throws(RemoteException::class)
    public fun getPermissionGroupInfo(groupName: String?, flags: Int): PermissionGroupInfo {
        return if (isAtLeastAndroid11) {
            permissionManager.getPermissionGroupInfo(groupName, flags)
        } else PackageManagerCompat.getPackageManager().getPermissionGroupInfo(groupName, flags)
    }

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

    public fun getCheckAdjustPolicyFlagPermission(info: ApplicationInfo): Boolean {
        return info.targetSdkVersion >= Build.VERSION_CODES.Q
    }

    public val permissionManager: IPermissionManager
        get() = IPermissionManager.Stub.asInterface(ProxyBinder.getService("permissionmgr"))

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
     * 授予或撤销权限时设置的权限标志.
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
