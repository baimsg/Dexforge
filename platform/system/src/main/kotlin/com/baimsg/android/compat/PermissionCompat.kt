package com.baimsg.android.compat

import android.annotation.SuppressLint
import android.annotation.UserIdInt
import android.content.Context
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
import com.baimsg.android.ipc.ProxyBinder
import com.baimsg.android.util.ContextUtils
import com.baimsg.android.util.ExUtils
import dev.rikka.tools.refine.Refine

/**
 * Android 运行时权限与权限管理服务（[IPermissionManager]）的跨版本兼容封装。
 *
 * 1:1 对标 AppManager 的 [PermissionCompat]。
 */
@Suppress("DEPRECATION")
public object PermissionCompat {
    public const val FLAG_PERMISSION_NONE: Int = 0

    /**
     * Permission flag: The permission is set in its current state
     * by the user and apps can still request it at runtime.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_USER_SET: Int = 1

    /**
     * Permission flag: The permission is set in its current state
     * by the user and it is fixed, i.e. apps can no longer request
     * this permission.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_USER_FIXED: Int = 1 shl 1

    /**
     * Permission flag: The permission is set in its current state
     * by device policy and neither apps nor the user can change
     * its state.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_POLICY_FIXED: Int = 1 shl 2

    /**
     * Permission flag: The permission is set in a granted state but
     * access to resources it guards is restricted by other means to
     * enable revoking a permission on legacy apps that do not support
     * runtime permissions.
     */
    @Deprecated("Renamed to FLAG_PERMISSION_REVOKED_COMPAT.")
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_REVOKE_ON_UPGRADE: Int = 1 shl 3

    /**
     * Permission flag: The permission is set in its current state
     * because the app is a component that is a part of the system.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_SYSTEM_FIXED: Int = 1 shl 4

    /**
     * Permission flag: The permission is granted by default because it
     * enables app functionality that is expected to work out-of-the-box
     * for providing a smooth user experience.
     */
    @RequiresApi(Build.VERSION_CODES.M)
    public const val FLAG_PERMISSION_GRANTED_BY_DEFAULT: Int = 1 shl 5

    /**
     * Permission flag: The permission has to be reviewed before any of
     * the app components can run.
     */
    @RequiresApi(Build.VERSION_CODES.N)
    public const val FLAG_PERMISSION_REVIEW_REQUIRED: Int = 1 shl 6

    /**
     * Permission flag: The permission has not been explicitly requested by
     * the app but has been added automatically by the system. Revoke once
     * the app does explicitly request it.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_REVOKE_WHEN_REQUESTED: Int = 1 shl 7

    /**
     * Permission flag: The permission's usage should be made highly visible to the user
     * when granted.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED: Int = 1 shl 8

    /**
     * Permission flag: The permission's usage should be made highly visible to the user
     * when denied.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED: Int = 1 shl 9

    /**
     * Permission flag: The permission is restricted but the app is exempt
     * from the restriction and is allowed to hold this permission in its
     * full form and the exemption is provided by the installer on record.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT: Int = 1 shl 11

    /**
     * Permission flag: The permission is restricted but the app is exempt
     * from the restriction and is allowed to hold this permission in its
     * full form and the exemption is provided by the system due to its
     * permission policy.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT: Int = 1 shl 12

    /**
     * Permission flag: The permission is restricted but the app is exempt
     * from the restriction and is allowed to hold this permission and the
     * exemption is provided by the system when upgrading from an OS version
     * where the permission was not restricted to an OS version where the
     * permission is restricted.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT: Int = 1 shl 13

    /**
     * Permission flag: The permission is disabled but may be granted.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_APPLY_RESTRICTION: Int = 1 shl 14

    /**
     * Permission flag: The permission is granted because the application holds a role.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAG_PERMISSION_GRANTED_BY_ROLE: Int = 1 shl 15

    /**
     * Permission flag: The permission should have been revoked but is kept granted for
     * compatibility.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_REVOKED_COMPAT: Int = FLAG_PERMISSION_REVOKE_ON_UPGRADE

    /**
     * Permission flag: The permission is one-time and should be revoked automatically on app
     * inactivity.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_ONE_TIME: Int = 1 shl 16

    /**
     * Permission flag: Whether permission was revoked by auto-revoke.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAG_PERMISSION_AUTO_REVOKED: Int = 1 shl 17

    /**
     * Permission flags: Reserved for use by the permission controller.
     */
    @RequiresApi(Build.VERSION_CODES.R)
    public const val FLAGS_PERMISSION_RESERVED_PERMISSION_CONTROLLER: Int =
        (1 shl 28) or (1 shl 29) or (1 shl 30) or (1 shl 31)

    /**
     * Permission flags: Bitwise or of all permission flags allowing an
     * exemption for a restricted permission.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    public const val FLAGS_PERMISSION_RESTRICTION_ANY_EXEMPT: Int =
        FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT or
                FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT or
                FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT

    /**
     * 默认设备标识（Android 14+ 虚拟设备架构默认宿主设备标识）。
     */
    public const val PERSISTENT_DEVICE_ID_DEFAULT: Int = 0

    /**
     * Mask for all permission flags.
     */
    @PermissionFlags
    @JvmField
    public val MASK_PERMISSION_FLAGS_ALL: Int = run {
        var allPerms = FLAG_PERMISSION_NONE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            allPerms = allPerms or (
                    FLAG_PERMISSION_USER_SET or
                            FLAG_PERMISSION_USER_FIXED or
                            FLAG_PERMISSION_POLICY_FIXED or
                            FLAG_PERMISSION_REVOKE_ON_UPGRADE or
                            FLAG_PERMISSION_SYSTEM_FIXED or
                            FLAG_PERMISSION_GRANTED_BY_DEFAULT
                    )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            allPerms = allPerms or FLAG_PERMISSION_REVIEW_REQUIRED
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            allPerms = allPerms or (
                    FLAG_PERMISSION_REVOKE_WHEN_REQUESTED or
                            FLAG_PERMISSION_USER_SENSITIVE_WHEN_GRANTED or
                            FLAG_PERMISSION_USER_SENSITIVE_WHEN_DENIED or
                            FLAG_PERMISSION_RESTRICTION_INSTALLER_EXEMPT or
                            FLAG_PERMISSION_RESTRICTION_SYSTEM_EXEMPT or
                            FLAG_PERMISSION_RESTRICTION_UPGRADE_EXEMPT or
                            FLAG_PERMISSION_APPLY_RESTRICTION or
                            FLAG_PERMISSION_GRANTED_BY_ROLE
                    )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            allPerms = allPerms or (
                    FLAG_PERMISSION_REVOKED_COMPAT or
                            FLAG_PERMISSION_ONE_TIME or
                            FLAG_PERMISSION_AUTO_REVOKED
                    )
        }
        allPerms
    }

    /**
     * Permission flags set when granting or revoking a permission.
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

    private fun getDeviceId(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            try {
                ContextUtils.getContext().deviceId
            } catch (t: Throwable) {
                PERSISTENT_DEVICE_ID_DEFAULT
            }
        } else {
            PERSISTENT_DEVICE_ID_DEFAULT
        }
    }

    @RequiresPermission(
        anyOf = [
            ManifestCompat.permission.GET_RUNTIME_PERMISSIONS,
            ManifestCompat.permission.GRANT_RUNTIME_PERMISSIONS,
            ManifestCompat.permission.REVOKE_RUNTIME_PERMISSIONS
        ]
    )
    @PermissionFlags
    @Throws(SecurityException::class)
    @JvmStatic
    public fun getPermissionFlags(
        permissionName: String,
        packageName: String,
        @UserIdInt userId: Int
    ): Int {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val permissionManager = getPermissionManager()
                try {
                    return permissionManager.getPermissionFlags(packageName, permissionName, userId)
                } catch (e: NoSuchMethodError) {
                    try {
                        return permissionManager.getPermissionFlags(
                            packageName,
                            permissionName,
                            getDeviceId(),
                            userId
                        )
                    } catch (e2: NoSuchMethodError) {
                        return permissionManager.getPermissionFlags(
                            packageName,
                            permissionName,
                            PERSISTENT_DEVICE_ID_DEFAULT,
                            userId
                        )
                    }
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                return getPermissionManager().getPermissionFlags(packageName, permissionName, userId)
            } else if (Build.VERSION.SDK_INT == Build.VERSION_CODES.R) {
                return getPermissionManager().getPermissionFlags(permissionName, packageName, userId)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                return PackageManagerCompat.getPackageManager().getPermissionFlags(permissionName, packageName, userId)
            }
        } catch (e: RemoteException) {
            return ExUtils.rethrowFromSystemServer(e)
        }
        return FLAG_PERMISSION_NONE
    }

    /**
     * Replace a set of flags with another or 0.
     */
    @RequiresPermission(
        anyOf = [
            ManifestCompat.permission.GET_RUNTIME_PERMISSIONS,
            ManifestCompat.permission.GRANT_RUNTIME_PERMISSIONS,
            ManifestCompat.permission.REVOKE_RUNTIME_PERMISSIONS
        ]
    )
    @Throws(RemoteException::class)
    @JvmStatic
    public fun updatePermissionFlags(
        permissionName: String,
        packageName: String,
        @PermissionFlags flagMask: Int,
        @PermissionFlags flagValues: Int,
        checkAdjustPolicyFlagPermission: Boolean,
        @UserIdInt userId: Int
    ) {
        val pm = PackageManagerCompat.getPackageManager()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val permissionManager = getPermissionManager()
            try {
                permissionManager.updatePermissionFlags(
                    packageName,
                    permissionName,
                    flagMask,
                    flagValues,
                    checkAdjustPolicyFlagPermission,
                    userId
                )
            } catch (e: NoSuchMethodError) {
                try {
                    permissionManager.updatePermissionFlags(
                        packageName,
                        permissionName,
                        flagMask,
                        flagValues,
                        checkAdjustPolicyFlagPermission,
                        getDeviceId(),
                        userId
                    )
                } catch (e2: NoSuchMethodError) {
                    permissionManager.updatePermissionFlags(
                        packageName,
                        permissionName,
                        flagMask,
                        flagValues,
                        checkAdjustPolicyFlagPermission,
                        PERSISTENT_DEVICE_ID_DEFAULT,
                        userId
                    )
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getPermissionManager().updatePermissionFlags(
                packageName,
                permissionName,
                flagMask,
                flagValues,
                checkAdjustPolicyFlagPermission,
                userId
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getPermissionManager().updatePermissionFlags(
                permissionName,
                packageName,
                flagMask,
                flagValues,
                checkAdjustPolicyFlagPermission,
                userId
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            pm.updatePermissionFlags(
                permissionName,
                packageName,
                flagMask,
                flagValues,
                checkAdjustPolicyFlagPermission,
                userId
            )
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.updatePermissionFlags(permissionName, packageName, flagMask, flagValues, userId)
        }
    }

    /**
     * Grant a permission. May also require ManifestCompat.permission.ADJUST_RUNTIME_PERMISSIONS_POLICY.
     */
    @RequiresPermission(ManifestCompat.permission.GRANT_RUNTIME_PERMISSIONS)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun grantPermission(
        packageName: String,
        permissionName: String,
        @UserIdInt userId: Int
    ) {
        val pm = PackageManagerCompat.getPackageManager()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val permissionManager = getPermissionManager()
            try {
                permissionManager.grantRuntimePermission(packageName, permissionName, userId)
            } catch (e: NoSuchMethodError) {
                try {
                    permissionManager.grantRuntimePermission(
                        packageName,
                        permissionName,
                        getDeviceId(),
                        userId
                    )
                } catch (e2: NoSuchMethodError) {
                    permissionManager.grantRuntimePermission(
                        packageName,
                        permissionName,
                        PERSISTENT_DEVICE_ID_DEFAULT,
                        userId
                    )
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getPermissionManager().grantRuntimePermission(packageName, permissionName, userId)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.grantRuntimePermission(packageName, permissionName, userId)
        } else {
            pm.grantPermission(packageName, permissionName)
        }
    }

    /**
     * Revoke a permission. May also require ManifestCompat.permission.ADJUST_RUNTIME_PERMISSIONS_POLICY.
     */
    @RequiresPermission(ManifestCompat.permission.REVOKE_RUNTIME_PERMISSIONS)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun revokePermission(
        packageName: String,
        permissionName: String,
        @UserIdInt userId: Int
    ) {
        revokePermission(packageName, permissionName, userId, null)
    }

    /**
     * Revoke a permission. May also require ManifestCompat.permission.ADJUST_RUNTIME_PERMISSIONS_POLICY.
     */
    @RequiresPermission(ManifestCompat.permission.REVOKE_RUNTIME_PERMISSIONS)
    @Throws(RemoteException::class)
    @JvmStatic
    public fun revokePermission(
        packageName: String,
        permissionName: String,
        @UserIdInt userId: Int,
        reason: String?
    ) {
        val pm = PackageManagerCompat.getPackageManager()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val permissionManager = getPermissionManager()
            try {
                permissionManager.revokeRuntimePermission(packageName, permissionName, userId, reason)
            } catch (e: NoSuchMethodError) {
                try {
                    permissionManager.revokeRuntimePermission(
                        packageName,
                        permissionName,
                        getDeviceId(),
                        userId,
                        reason
                    )
                } catch (e2: NoSuchMethodError) {
                    permissionManager.revokeRuntimePermission(
                        packageName,
                        permissionName,
                        PERSISTENT_DEVICE_ID_DEFAULT,
                        userId,
                        reason
                    )
                }
            }
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getPermissionManager().revokeRuntimePermission(packageName, permissionName, userId, reason)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            pm.revokeRuntimePermission(packageName, permissionName, userId)
        } else {
            pm.revokePermission(packageName, permissionName)
        }
    }

    @JvmStatic
    public fun checkPermission(
        permissionName: String,
        packageName: String,
        @UserIdInt userId: Int
    ): Int {
        val pm = PackageManagerCompat.getPackageManager()
        try {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pm.checkPermission(permissionName, packageName, userId)
            } else {
                pm.checkPermission(permissionName, packageName)
            }
        } catch (e: RemoteException) {
            return ExUtils.rethrowFromSystemServer(e)
        }
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun getPermissionInfo(
        permissionName: String,
        packageName: String,
        flags: Int
    ): PermissionInfo? {
        val pm = PackageManagerCompat.getPackageManager()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getPermissionManager().getPermissionInfo(permissionName, packageName, flags)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            pm.getPermissionInfo(permissionName, packageName, flags)
        } else {
            pm.getPermissionInfo(permissionName, flags)
        }
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun getPermissionGroupInfo(groupName: String, flags: Int): PermissionGroupInfo {
        return PackageManagerCompat.getPackageManager().getPermissionGroupInfo(groupName, flags)
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun queryPermissionsByGroup(groupName: String, flags: Int): List<PermissionInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            getPermissionManager().queryPermissionsByGroup(groupName, flags).list
        } else {
            val pm = PackageManagerCompat.getPackageManager()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val pmN: IPackageManagerN = Refine.unsafeCast(pm)
                pmN.queryPermissionsByGroup(groupName, flags).list
            } else {
                pm.queryPermissionsByGroup(groupName, flags)
            }
        }
    }

    @Throws(RemoteException::class)
    @JvmStatic
    public fun getSplitPermissions(): List<SplitPermissionInfoParcelable> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return getPermissionManager().splitPermissions
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return PackageManagerCompat.getPackageManager().splitPermissions
        }
        return emptyList()
    }

    @JvmStatic
    public fun getCheckAdjustPolicyFlagPermission(info: ApplicationInfo): Boolean {
        return info.targetSdkVersion >= Build.VERSION_CODES.Q
    }

    @JvmStatic
    public fun getPermissionManager(): IPermissionManager {
        return IPermissionManager.Stub.asInterface(ProxyBinder.getService("permissionmgr"))
    }

    @SuppressLint("WrongConstant")
    @JvmStatic
    public fun getPermissionFlagsWithString(@PermissionFlags flags: Int): SparseArray<String> {
        val permissionFlagsWithString = SparseArray<String>()
        for (i in 0 until 18) {
            if ((flags and (1 shl i)) != 0) {
                permissionFlagsWithString.put(1 shl i, permissionFlagToString(1 shl i))
            }
        }
        return permissionFlagsWithString
    }

    @SuppressLint("NewApi")
    @JvmStatic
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
            FLAG_PERMISSION_NONE -> "0"
            else -> flag.toString()
        }
    }
}
