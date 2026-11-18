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
 * Dexforge 自身及特权运行环境的**能力与权限裁决中枢**。
 *
 * ## 背景与核心职责
 * Dexforge 作为深度系统应用与调试工具，支持多种运行特权模式：
 * 1. **普通应用模式（App）**：以独立第三方应用 UID（如 10234）运行在 Android 沙箱中；
 * 2. **Shizuku / Sui 特权模式（Shell）**：通过 Binder 跨进程桥接到 `com.android.shell`（UID 2000），获取 ADB 级系统权限；
 * 3. **Root 模式（Root Daemon）**：通过底层特权守护进程以最高权限 `root`（UID 0）运行；
 * 4. **系统内置模式（System）**：预装或定制固件下以 `system`（UID 1000）运行。
 *
 * 本类根据当前调用者身份（通过 [Users.getSelfOrRemoteUid] 获取本地或远程 UID）以及 Android 系统版本演进
 * （Android 5.0 至 Android 14+），集中提供以下核心能力：
 * - **特权能力精准裁决**：精准判断当前是否允许执行冻结解冻、组件停用、缓存清理、终止 UID、跨用户读取等高危操作；
 * - **自动自提权（Self-Grant）**：当处于特权环境（具备 `GRANT_RUNTIME_PERMISSIONS`）时，在初始化阶段为 Dexforge 自身授予核心敏感权限；
 * - **跨进程/跨用户边界校验**：统一多用户克隆与跨用户交互的权限边界裁决。
 */
public object SelfPermissions {

    /**
     * Android 系统 Shell 进程的标准包名。
     */
    private const val SHELL_PACKAGE_NAME: String = "com.android.shell"

    /**
     * Linux / Android 平台最高权限 Root 用户的 UID。
     */
    private const val ROOT_UID: Int = 0

    /**
     * Android 系统核心进程（`system_server`）的系统 UID。
     */
    private const val SYSTEM_UID: Int = 1000

    /**
     * Android 电话与通讯录服务的专用 UID。
     */
    private const val PHONE_UID: Int = 1001

    /**
     * Android ADB Shell 与终端执行环境的标准 UID。
     */
    private const val SHELL_UID: Int = 2000

    /**
     * 初始化特权自提权机制。
     *
     * 当 Dexforge 连接到特权服务（具备修改运行时权限能力 [canModifyPermissions]）时，
     * 自动为自身应用授予一批核心敏感权限，避免用户手动授权或功能因权限缺失受限：
     * - [Manifest.permission.DUMP]：转储系统服务内部运行状态；
     * - [ManifestCompat.Permission.GET_APP_OPS_STATS]：读取 AppOps 访问统计与历史；
     * - [ManifestCompat.Permission.INTERACT_ACROSS_USERS]：基础跨用户交互与数据读取；
     * - [Manifest.permission.READ_LOGS]：读取系统底层 Logcat 日志；
     * - [Manifest.permission.WRITE_SECURE_SETTINGS]：修改系统安全与全局偏好设置。
     */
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

    /**
     * 检测当前进程环境是否具备对 `/data/data` 目录的物理写入权限。
     *
     * 通常仅当处于真实 Root 环境且挂载可写时返回 true。
     *
     * @return 具备直接写入 `/data/data` 权限返回 true
     */
    @JvmStatic
    public fun canWriteToDataData(): Boolean {
        return File("/data/data").canWrite()
    }

    /**
     * 判定当前环境是否允许修改指定应用的组件启用/禁用状态（[PackageManager.setComponentEnabledSetting]）。
     *
     * 综合判定规则：
     * 1. 目标涉及跨用户时，必须先满足跨用户权限 [checkCrossUserPermission]；
     * 2. **Android 8.0 (Oreo)+ 限制**：Shell (UID 2000) 只能禁用带有 `android:testOnly="true"` 属性的应用组件，普通正式包组件被系统底层拒绝；
     * 3. 若修改的是 Dexforge 自身包名内的组件，直接允许；
     * 4. 否则调用端必须持有 [Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE] 权限。
     *
     * @param userId 目标用户标识符
     * @param packageName 目标应用程序包名
     * @param testOnlyApp 目标应用是否为测试专用应用（`testOnly`）
     * @return 允许修改返回 true，否则返回 false
     */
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

    /**
     * 判定当前环境是否具备修改 AppOps 操作模式的能力。
     *
     * 依据 Android 系统版本跨版本核验特权权限：
     * - 全版本通用要求：[ManifestCompat.Permission.UPDATE_APP_OPS_STATS]；
     * - **Android 9.0 (Pie)+**：额外需要 [ManifestCompat.Permission.MANAGE_APP_OPS_MODES]；
     * - **Android 10 (Q)+**：额外需要 [ManifestCompat.Permission.MANAGE_APPOPS]。
     *
     * @return 具备完整修改 AppOps 模式能力返回 true
     */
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

    /**
     * 判定当前环境是否具备向应用程序授予或撤销运行时权限的能力。
     *
     * 调用者需具备 [ManifestCompat.Permission.GRANT_RUNTIME_PERMISSIONS]
     * 或 [ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS] 权限。
     *
     * @return 具备运行时权限写控制能力返回 true
     */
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

    /**
     * 检查当前环境是否具备完整的运行时权限查询、授予与撤销能力（满足其一即可判定具有权限管理通道）。
     *
     * 涵盖 [ManifestCompat.Permission.GET_RUNTIME_PERMISSIONS]、
     * [ManifestCompat.Permission.GRANT_RUNTIME_PERMISSIONS] 或
     * [ManifestCompat.Permission.REVOKE_RUNTIME_PERMISSIONS]。
     *
     * @return 具备运行时权限通道返回 true
     */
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

    /**
     * 判定当前环境是否允许为特定多用户空间安装设备中已存在的软件包。
     *
     * 检查调用方是否持有 [Manifest.permission.INSTALL_PACKAGES]（系统级安装权限），
     * 或 Android 10+ 引入的特权权限 [ManifestCompat.Permission.INSTALL_EXISTING_PACKAGES]。
     *
     * @return 允许跨用户安装现有包返回 true
     */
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

    /**
     * 判定当前环境是否具备冻结（挂起、停用或隐藏）与解冻应用程序的能力。
     *
     * 冻结在底层涉及多个维度能力的复合裁决：
     * 1. 停用组件：[Manifest.permission.CHANGE_COMPONENT_ENABLED_STATE]；
     * 2. 隐藏应用（`pm hide`）：[ManifestCompat.Permission.MANAGE_USERS]；
     * 3. 挂起冻结（Suspend，Android 7+）：Android 9+ 需 [ManifestCompat.Permission.SUSPEND_APPS]。
     *
     * @return 具备应用冻结/解冻能力返回 true
     */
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

    /**
     * 判定当前环境是否具备清理其他应用程序内部缓存文件的能力。
     *
     * 适配版本演进：
     * - **Android 9.0 (Pie)+**：检查特权私有权限 [ManifestCompat.Permission.INTERNAL_DELETE_CACHE_FILES]；
     * - **Android 8.1 及以下**：检查标准权限 [Manifest.permission.DELETE_CACHE_FILES]。
     *
     * @return 允许清理其他应用缓存返回 true
     */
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

    /**
     * 判定当前环境是否具备根据 UID 强行终止目标进程（Kill UID）的能力。
     *
     * - **Android 6.0 (M)+**：检查特权权限 [ManifestCompat.Permission.KILL_UID]；
     * - **Android 5.x**：仅系统核心 UID（[SYSTEM_UID]）具备此底层能力。
     *
     * @return 允许杀死指定 UID 进程返回 true
     */
    @JvmStatic
    public fun canKillUid(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            checkSelfOrRemotePermission(ManifestCompat.Permission.KILL_UID, callingUid)
        } else callingUid == SYSTEM_UID
    }

    /**
     * 检查当前环境是否能够访问或管理通知监听服务（NotificationListenerService）。
     *
     * 需 Android 8.1 (API 27, O_MR1)+ 支持，且调用者需持有 [ManifestCompat.Permission.MANAGE_NOTIFICATION_LISTENERS]
     * 权限，或调用者本身属于 Root、System、Phone 等核心特权 UID。
     *
     * @return 具备通知监听管理能力返回 true
     */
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

    /**
     * 检查当前环境是否被授予读取应用使用情况统计（UsageStats）的权限。
     *
     * - Root 或 System 身份默认具备无限制访问能力；
     * - 普通或 Shell 身份通过检查 [AppOpsManagerHidden.OP_GET_USAGE_STATS] 操作码与 [Manifest.permission.PACKAGE_USAGE_STATS] 权限。
     *
     * @return 具备读取使用统计权限返回 true
     */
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

    /**
     * 检查 Dexforge 自身应用进程是否已被授予全局外部存储读写权限。
     *
     * - **Android 11 (API 30, R)+**：检查是否拥有所有文件访问权限（[Environment.isExternalStorageManager]）；
     * - **Android 10 及以下**：检查是否持有传统存储写入权限 [Manifest.permission.WRITE_EXTERNAL_STORAGE]。
     *
     * @return 自身应用拥有外部存储权限返回 true
     */
    @JvmStatic
    public fun checkSelfStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE)
    }

    /**
     * 综合检查调用端（包括远程特权端或自身端）的外部存储访问权限状态。
     *
     * - Root 身份天然具备存储读写权限；
     * - Android 11+ 优先通过 AppOps 检查 [AppOpsManagerHidden.OP_MANAGE_EXTERNAL_STORAGE]，兜底检查 `MANAGE_EXTERNAL_STORAGE` 权限；
     * - Android 10- 检查 `WRITE_EXTERNAL_STORAGE`。
     *
     * @return 调用端具备有效存储权限返回 true
     */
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
     * 检查当前环境是否被允许跨多用户空间与特定 [userId] 用户进行交互（默认使用当前特权 UID）。
     *
     * @param userId 目标操作的目标用户标识符
     * @param requireFullPermission 是否必须要求具备完整权限（`INTERACT_ACROSS_USERS_FULL`）
     * @return 具备跨用户交互权限返回 true
     */
    @JvmStatic
    public fun checkCrossUserPermission(@UserIdInt userId: Int, requireFullPermission: Boolean): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return checkCrossUserPermission(userId, requireFullPermission, callingUid)
    }

    /**
     * 检查特定调用者 [callingUid] 是否被允许跨多用户空间与目标 [userId] 进行交互与数据访问。
     *
     * 裁决规则：
     * 1. 目标用户若是主叫自身的同一用户空间，或者主叫是 System / Root / Shell，直接放行；
     * 2. 若要求完整权限，必须持有 [ManifestCompat.Permission.INTERACT_ACROSS_USERS_FULL]；
     * 3. 否则持有 [ManifestCompat.Permission.INTERACT_ACROSS_USERS] 即可放行。
     *
     * @param userId 目标用户标识符
     * @param requireFullPermission 是否强校验完整权限
     * @param callingUid 调用者身份 UID
     * @return 校验通过返回 true，否则返回 false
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
     * 判定当前调用环境是否为系统核心进程（`system_server`，UID 1000）。
     */
    @JvmStatic
    public fun isSystem(): Boolean {
        return Users.getSelfOrRemoteUid() == SYSTEM_UID
    }

    /**
     * 判定当前调用环境是否为最高特权用户（Root UID 0 或 System UID 1000）。
     */
    @JvmStatic
    public fun isSystemOrRoot(): Boolean {
        val callingUid = Users.getSelfOrRemoteUid()
        return callingUid == ROOT_UID || callingUid == SYSTEM_UID
    }

    /**
     * 判定指定 [callingUid] 是否属于三大核心系统与特权身份（Root / System / Shell）。
     *
     * @param callingUid 准备检验的 UID，默认为当前有效特权 UID
     * @return 属于 0, 1000 或 2000 时返回 true
     */
    @JvmStatic
    public fun isSystemOrRootOrShell(callingUid: Int = Users.getSelfOrRemoteUid()): Boolean {
        return callingUid == ROOT_UID || callingUid == SYSTEM_UID || callingUid == SHELL_UID
    }

    /**
     * 统一检查自身应用进程或远程特权服务端（Root / Shizuku）是否具备指定权限。
     *
     * 调度策略：
     * 1. **Root UID (0)**：Linux 最高特权，默认豁免所有 Android 权限检查，直接返回 true；
     * 2. **远程特权进程（UID != 自身 UID）**：向系统底层的包管理器查询对应 UID 的权限授予状态（`checkUidPermission`）；
     * 3. **本地应用进程**：调用标准 [ContextCompat.checkSelfPermission] 进行上下文检查。
     *
     * @param permissionName 待校验的权限全限定名称
     * @param uid 目标 UID，默认为当前有效特权 UID
     * @return 权限已授予返回 true，被拒绝或未持有返回 false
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
     * 仅检查 Dexforge 自身应用进程上下文是否已被系统授予指定权限。
     *
     * @param permissionName 待校验的权限全限定名称
     * @return 已授予返回 true
     */
    @JvmStatic
    public fun checkSelfPermission(permissionName: String): Boolean {
        return ContextCompat.checkSelfPermission(ContextUtils.getContext(), permissionName) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * 断言当前应用进程已被授予指定的系统权限，否则抛出 [SecurityException]。
     *
     * @param permissionName 待校验的权限全限定名称
     * @throws SecurityException 当调用者不持有该权限时抛出
     */
    @Throws(SecurityException::class)
    @JvmStatic
    public fun requireSelfPermission(permissionName: String) {
        if (!checkSelfPermission(permissionName)) {
            throw SecurityException("Dexforge does not have the required permission: $permissionName")
        }
    }

    /**
     * 根据特权 UID 反查或推导出传递给系统 API 的合法调用包名（Calling Package Name）。
     *
     * 在调用许多系统隐藏接口时（如 Android 14 的 PMS / AppOps），系统底层会校验调用 UID 与传入的包名是否匹配：
     * - **Root (0) 或 Shell (2000)**：返回 `"com.android.shell"`；
     * - **System (1000)**：返回平台核心包名 `"android"`；
     * - 其余普通身份返回空字符串。
     *
     * @param callingUid 调用者 UID
     * @return 匹配系统安全检查的调用包名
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