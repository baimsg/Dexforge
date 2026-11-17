package com.baimsg.android.self

import android.Manifest
import android.annotation.UserIdInt
import android.app.AppOpsManager
import android.app.AppOpsManagerHidden
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.UserHandleHidden
import androidx.core.content.ContextCompat
import com.baimsg.android.compat.AppOpsManagerCompat
import com.baimsg.android.compat.ManifestCompat
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.android.compat.PermissionCompat
import com.baimsg.android.users.Users
import com.baimsg.android.util.ContextUtils
import java.io.File

/**
 * Create by Baimsg on 2024/5/13
 *
 **/
public object SelfPermissions {

    private const val SHELL_PACKAGE_NAME: String = "com.android.shell"
    private const val ROOT_UID: Int = 0
    private const val SYSTEM_UID: Int = 1000
    private const val PHONE_UID: Int = 1001
    private const val SHELL_UID: Int = 2000

    public fun init() {
        if (!canModifyPermissions()) {
            return
        }
        val permissions = arrayOf(
            Manifest.permission.DUMP,
            ManifestCompat.Permission.GET_APP_OPS_STATS,
            ManifestCompat.Permission.INTERACT_ACROSS_USERS,
            Manifest.permission.READ_LOGS,
            Manifest.permission.WRITE_SECURE_SETTINGS
        )
        val userId = UserHandleHidden.myUserId()
        permissions.forEach { permission ->
            if (!checkSelfPermission(permission)) {
                runCatching {
                    PermissionCompat.grantPermission(
                        ContextUtils.getContext().packageName,
                        permission,
                        userId
                    )
                }
            }
        }
    }

    @JvmStatic
    public fun canWriteToDataData(): Boolean {
        return File("/data/data").canWrite()
    }

    @JvmStatic
    public fun canModifyAppComponentStates(
        @UserIdInt userId: Int,
        packageName: String,
        testOnlyApp: Boolean,
    ): Boolean {
        if (!checkCrossUserPermission(userId, false)) {
            return false
        }
        val callingUid = Users.getSelfOrRemoteUid()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // Since Oreo, shell can only disable components of test only apps
            if (callingUid == SHELL_UID && !testOnlyApp) {
                return false
            }
        }
        return if (ContextUtils.getContext().packageName == packageName) {
            // We can change components for this package
            true
        } else checkSelfOrRemotePermission(
            Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE,
            callingUid
        )
    }


    public fun canModifyAppOpMode(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        var canModify =
            checkSelfOrRemotePermission(ManifestCompat.Permission.UPDATE_APP_OPS_STATS, callingUid)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            canModify = canModify and checkSelfOrRemotePermission(
                ManifestCompat.Permission.MANAGE_APP_OPS_MODES,
                callingUid
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                canModify = canModify and checkSelfOrRemotePermission(
                    ManifestCompat.Permission.MANAGE_APPOPS,
                    callingUid
                )
            }
        }
        return canModify
    }

    @JvmStatic
    public fun canModifyPermissions(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return (checkSelfOrRemotePermission(
            ManifestCompat.Permission.GRANT_RUNTIME_PERMISSIONS,
            callingUid
        )
                || checkSelfOrRemotePermission(
            ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS,
            callingUid
        ))
    }

    @JvmStatic
    public fun checkGetGrantRevokeRuntimePermissions(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return (checkSelfOrRemotePermission(
            ManifestCompat.Permission.GET_RUNTIME_PERMISSIONS,
            callingUid
        )
                || checkSelfOrRemotePermission(
            ManifestCompat.Permission.GRANT_RUNTIME_PERMISSIONS,
            callingUid
        )
                || checkSelfOrRemotePermission(
            ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS,
            callingUid
        ))
    }

    @JvmStatic
    public fun canInstallExistingPackages(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        if (checkSelfOrRemotePermission(Manifest.permission.INSTALL_PACKAGES, callingUid)) {
            return true
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            checkSelfOrRemotePermission(
                ManifestCompat.Permission.INSTALL_EXISTING_PACKAGES,
                callingUid
            )
        } else false
    }

    @JvmStatic
    public fun canFreezeUnfreezePackages(): Boolean {
        // 1. Suspend (7+): MANAGE_USERS (<= 9), SUSPEND_APPS (>= 9)
        // 2. Disable: CHANGE_COMPONENT_ENABLED_STATE
        // 2. HIDE: MANAGE_USERS
        val callingUid = Users.getSelfOrRemoteUid()
        var canFreezeUnfreeze = (checkSelfOrRemotePermission(
            Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE,
            callingUid
        )
                || checkSelfOrRemotePermission(ManifestCompat.Permission.MANAGE_USERS, callingUid))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            canFreezeUnfreeze = canFreezeUnfreeze or checkSelfOrRemotePermission(
                ManifestCompat.Permission.SUSPEND_APPS,
                callingUid
            )
        }
        return canFreezeUnfreeze
    }

    @JvmStatic
    public fun canClearAppCache(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            checkSelfOrRemotePermission(
                ManifestCompat.Permission.INTERNAL_DELETE_CACHE_FILES,
                callingUid
            )
        } else checkSelfOrRemotePermission(Manifest.permission.DELETE_CACHE_FILES, callingUid)
    }

    @JvmStatic
    public fun canKillUid(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            checkSelfOrRemotePermission(ManifestCompat.Permission.KILL_UID, callingUid)
        } else callingUid == SYSTEM_UID
    }

    @JvmStatic
    public fun checkNotificationListenerAccess(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            return false
        }
        val callingUid = Users.getSelfOrRemoteUid()
        return if (checkSelfOrRemotePermission(
                ManifestCompat.Permission.MANAGE_NOTIFICATION_LISTENERS,
                callingUid
            )
        ) {
            true
        } else callingUid == ROOT_UID || callingUid == SYSTEM_UID || callingUid == PHONE_UID
    }


    @JvmStatic
    public fun checkUsageStatsPermission(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        if (callingUid == ROOT_UID || callingUid == SYSTEM_UID) {
            return true
        }
        val mode: Int = AppOpsManagerCompat.checkOpNoThrow(
            AppOpsManagerHidden.OP_GET_USAGE_STATS,
            callingUid,
            getCallingPackage(callingUid)
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && mode == AppOpsManager.MODE_DEFAULT) {
            checkSelfOrRemotePermission(Manifest.permission.PACKAGE_USAGE_STATS, callingUid)
        } else mode == AppOpsManager.MODE_ALLOWED
    }

    @JvmStatic
    public fun checkSelfStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }


    @JvmStatic
    public fun checkStoragePermission(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        if (callingUid == ROOT_UID) {
            return true
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val packageName = getCallingPackage(callingUid)
            val opMode: Int = AppOpsManagerCompat.checkOpNoThrow(
                AppOpsManagerHidden.OP_MANAGE_EXTERNAL_STORAGE,
                callingUid,
                packageName
            )
            return when (opMode) {
                AppOpsManager.MODE_DEFAULT -> checkSelfOrRemotePermission(
                    Manifest.permission.MANAGE_EXTERNAL_STORAGE,
                    callingUid
                )

                AppOpsManager.MODE_ALLOWED -> true
                AppOpsManager.MODE_ERRORED, AppOpsManager.MODE_IGNORED -> false
                else -> throw IllegalStateException("Unknown AppOpsManager mode $opMode")
            }
        }
        return checkSelfOrRemotePermission(Manifest.permission.WRITE_EXTERNAL_STORAGE, callingUid)
    }

    /**
     * 检查跨用户权限
     * @param  userId 用户ID
     * @param requireFullPermission 需要完整权限
     */
    @JvmStatic
    public fun checkCrossUserPermission(@UserIdInt userId: Int, requireFullPermission: Boolean): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return checkCrossUserPermission(userId, requireFullPermission, callingUid)
    }

    /**
     * 检查跨用户权限
     * @param  userId 用户ID
     * @param requireFullPermission 需要完整权限
     * @param callingUid 调用者uid
     */
    @JvmStatic
    public fun checkCrossUserPermission(
        @UserIdInt userId: Int,
        requireFullPermission: Boolean,
        callingUid: Int,
    ): Boolean {
        var id = userId
        if (id == UserHandleHidden.USER_NULL) {
            id = UserHandleHidden.myUserId()
        }
        require(id >= 0 || id == UserHandleHidden.USER_ALL) { "Invalid userId $id" }
        if (isSystemOrRootOrShell(callingUid) || id == UserHandleHidden.getUserId(callingUid)) {
            return true
        }
        return if (requireFullPermission) {
            checkSelfOrRemotePermission(
                ManifestCompat.Permission.INTERACT_ACROSS_USERS_FULL,
                callingUid
            )
        } else (checkSelfOrRemotePermission(
            ManifestCompat.Permission.INTERACT_ACROSS_USERS_FULL,
            callingUid
        ) || checkSelfOrRemotePermission(
            ManifestCompat.Permission.INTERACT_ACROSS_USERS,
            callingUid
        ))
    }

    /**
     * 是否是 System
     */
    @JvmStatic
    public fun isSystem(): Boolean {
        return Users.getSelfOrRemoteUid() == SYSTEM_UID
    }

    /**
     * 是否是 System 或 Root
     */
    @JvmStatic
    public fun isSystemOrRoot(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return callingUid == ROOT_UID || callingUid == SYSTEM_UID
    }

    /**
     * 是否是 System 或 Root shell
     * @param callingUid 调用者uid
     */
    @JvmStatic
    public fun isSystemOrRootOrShell(callingUid: Int = Users.getSelfOrRemoteUid()): Boolean {
        return callingUid == ROOT_UID || callingUid == SYSTEM_UID || callingUid == SHELL_UID
    }

    /**
     * 检查自身或远程权限
     * @param permissionName 权限名
     * @param uid
     */
    @JvmStatic
    public fun checkSelfOrRemotePermission(permissionName: String, uid: Int = Users.getSelfOrRemoteUid()): Boolean {
        if (uid == ROOT_UID) {
            // Root UID 已授予所有权限
            return true
        }
        if (uid != Process.myUid()) {
            runCatching {
                return (PackageManagerCompat.getPackageManager()
                    .checkUidPermission(permissionName, uid) == PackageManager.PERMISSION_GRANTED)
            }
        }
        return checkSelfPermission(permissionName)
    }

    /**
     * 检查自身权限
     * @param permissionName 权限名
     */
    @JvmStatic
    public fun checkSelfPermission(permissionName: String): Boolean {
        return ContextCompat.checkSelfPermission(ContextUtils.getContext(), permissionName) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 获取调用包
     * @param callingUid 调用者uid
     */
    @JvmStatic
    public fun getCallingPackage(callingUid: Int): String {
        if (callingUid == ROOT_UID || callingUid == SHELL_UID) {
            return SHELL_PACKAGE_NAME
        }
        return if (callingUid == SYSTEM_UID) {
            "android"
        } else ""
    }
}