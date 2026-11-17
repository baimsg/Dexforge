package com.baimsg.android.compat

import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Android 隐藏系统权限与特权权限声明常量集中适配层。
 *
 * ## 职责与机制
 * 汇集了 Android Framework 内部保护级别为 `signature`、`privileged`、`signatureOrSystem`
 * 以及第三方生态特权（如 Termux）的隐藏权限字符串常量。
 * 供 Dexforge 在特权模式（Shizuku / Root）或特权兼容适配层中进行权限校验与授权控制。
 */
public class ManifestCompat {
    /**
     * 系统与特权权限常量集合。
     */
    public object Permission {
        /**
         * 允许向 Termux 发送 Intent 并在其后台运行 Shell 脚本或命令的特权权限。
         */
        public const val TERMUX_RUN_COMMAND: String = "com.termux.permission.RUN_COMMAND"

        /**
         * 允许应用程序调整运行时权限策略（Android 10+, API 29）。
         */
        @RequiresApi(Build.VERSION_CODES.Q)
        public const val ADJUST_RUNTIME_PERMISSIONS_POLICY: String =
            "android.permission.ADJUST_RUNTIME_PERMISSIONS_POLICY"

        /**
         * 允许应用程序清空其他应用的用户数据（User Data）。
         */
        public const val CLEAR_APP_USER_DATA: String = "android.permission.CLEAR_APP_USER_DATA"

        /**
         * 允许在设备上创建新用户或工作资料（Work Profile，Android 7.0+, API 24）。
         */
        @RequiresApi(Build.VERSION_CODES.N)
        public const val CREATE_USERS: String = "android.permission.CREATE_USERS"

        /**
         * 底层硬件电源管理特权权限（例如强制重启、关机）。
         */
        public const val DEVICE_POWER: String = "android.permission.DEVICE_POWER"

        /**
         * 允许强行停止指定包名的应用程序（Kill Process & 清理后台组件）。
         */
        public const val FORCE_STOP_PACKAGES: String = "android.permission.FORCE_STOP_PACKAGES"

        /**
         * 允许读取 AppOps 权限操作统计信息。
         */
        public const val GET_APP_OPS_STATS: String = "android.permission.GET_APP_OPS_STATS"

        /**
         * 允许检索历史 AppOps 操作采样与统计数据（Android 13+, API 33）。
         */
        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        public const val GET_HISTORICAL_APP_OPS_STATS: String = "android.permission.GET_HISTORICAL_APP_OPS_STATS"

        /**
         * 允许检索运行时权限的授权状态与标志位。
         */
        public const val GET_RUNTIME_PERMISSIONS: String = "android.permission.GET_RUNTIME_PERMISSIONS"

        /**
         * 允许在无需弹窗确认的情况下向指定应用授予运行时权限。
         */
        public const val GRANT_RUNTIME_PERMISSIONS: String = "android.permission.GRANT_RUNTIME_PERMISSIONS"

        /**
         * 允许将设备中已存在（其他用户已安装）的包名直接安装到当前用户（Android 10+, API 29）。
         */
        @RequiresApi(Build.VERSION_CODES.Q)
        public const val INSTALL_EXISTING_PACKAGES: String = "com.android.permission.INSTALL_EXISTING_PACKAGES"

        /**
         * 允许进行跨用户空间通信和数据查询。
         */
        public const val INTERACT_ACROSS_USERS: String = "android.permission.INTERACT_ACROSS_USERS"

        /**
         * 允许在所有多用户空间之间无限制地全量交互与跨用户执行特权调用。
         */
        public const val INTERACT_ACROSS_USERS_FULL: String = "android.permission.INTERACT_ACROSS_USERS_FULL"

        /**
         * 允许系统特权组件清理其他应用的内部缓存文件（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        public const val INTERNAL_DELETE_CACHE_FILES: String = "android.permission.INTERNAL_DELETE_CACHE_FILES"

        /**
         * 允许根据 UID 终止指定用户标识下的全部运行进程（Android 6.0+, API 23）。
         */
        @RequiresApi(Build.VERSION_CODES.M)
        public const val KILL_UID: String = "android.permission.KILL_UID"

        /**
         * 允许管理 AppOps 操作限制策略（Android 7.0+, API 24）。
         */
        @RequiresApi(Build.VERSION_CODES.N)
        public const val MANAGE_APP_OPS_RESTRICTIONS: String = "android.permission.MANAGE_APP_OPS_RESTRICTIONS"

        /**
         * 允许修改与管理 AppOps 模式（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        public const val MANAGE_APP_OPS_MODES: String = "android.permission.MANAGE_APP_OPS_MODES"

        /**
         * 统一管理 AppOps 操作框架特权权限（Android 10+, API 29）。
         */
        @RequiresApi(Build.VERSION_CODES.Q)
        public const val MANAGE_APPOPS: String = "android.permission.MANAGE_APPOPS"

        /**
         * 允许修改网络策略（后台网络数据限制、计量网络等）。
         */
        public const val MANAGE_NETWORK_POLICY: String = "android.permission.MANAGE_NETWORK_POLICY"

        /**
         * 允许管理系统通知监听组件（Android 12+, API 31）。
         */
        @RequiresApi(Build.VERSION_CODES.S)
        public const val MANAGE_NOTIFICATION_LISTENERS: String = "android.permission.MANAGE_NOTIFICATION_LISTENERS"

        /**
         * 允许管理系统多用户生命周期（查询、创建、切换、删除用户）。
         */
        public const val MANAGE_USERS: String = "android.permission.MANAGE_USERS"

        /**
         * 允许读取受保护的特权电话状态（如 IMEI、MEID、ICCID 等硬件标识符）。
         */
        public const val READ_PRIVILEGED_PHONE_STATE: String = "android.permission.READ_PRIVILEGED_PHONE_STATE"

        /**
         * 允许获取设备上真实的正在运行任务列表（绕过 Android 5.0+ 后的 `getRecentTasks` 隐私限制）。
         */
        public const val REAL_GET_TASKS: String = "android.permission.REAL_GET_TASKS"

        /**
         * 允许撤销已授予给指定应用程序的运行时权限。
         */
        public const val REVOKE_RUNTIME_PERMISSIONS: String = "android.permission.REVOKE_RUNTIME_PERMISSIONS"

        /**
         * 允许不受常规可见性与权限限制直接启动任何 Activity 组件。
         */
        public const val START_ANY_ACTIVITY: String = "android.permission.START_ANY_ACTIVITY"

        /**
         * 允许挂起（冻结）或恢复指定应用程序的运行状态（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        public const val SUSPEND_APPS: String = "android.permission.SUSPEND_APPS"

        /**
         * 允许更新 AppOps 操作统计指标与时间戳。
         */
        public const val UPDATE_APP_OPS_STATS: String = "android.permission.UPDATE_APP_OPS_STATS"

        /**
         * 允许更新 Android App Links 域验证的用户选择与默认配置（Android 12+, API 31）。
         */
        @RequiresApi(Build.VERSION_CODES.S)
        public const val UPDATE_DOMAIN_VERIFICATION_USER_SELECTION: String =
            "android.permission.UPDATE_DOMAIN_VERIFICATION_USER_SELECTION"

        /**
         * 允许监听 AppOps 操作状态的实时动态变化（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        public const val WATCH_APPOPS: String = "android.permission.WATCH_APPOPS"
    }
}
