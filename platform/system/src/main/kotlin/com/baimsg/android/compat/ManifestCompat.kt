package com.baimsg.android.compat

import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Android 隐藏系统权限与特权权限声明常量集中适配层。
 *
 * 1:1 严格对标移植自 AppManager 的 [ManifestCompat]。
 * 汇集了 Android Framework 内部保护级别为 `signature`、`privileged`、`signatureOrSystem`
 * 以及第三方特权环境（如 Termux）的隐藏权限字符串常量。
 */
public object ManifestCompat {

    /**
     * 系统与特权权限常量集合。
     *
     * 保持与 AppManager 原版 [ManifestCompat.permission] 结构与全小写命名 1:1 严格对标。
     */
    public object permission {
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
         * 允许执行系统备份与还原特权操作。
         */
        public const val BACKUP: String = "android.permission.BACKUP"

        /**
         * 允许修改与切换系统覆盖层应用（Overlay Packages，Android 8.0+, API 26）。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        public const val CHANGE_OVERLAY_PACKAGES: String = "android.permission.CHANGE_OVERLAY_PACKAGES"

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
        public const val GET_HISTORICAL_APP_OPS_STATS: String =
            "android.permission.GET_HISTORICAL_APP_OPS_STATS"

        /**
         * 允许获取应用的运行时权限分配信息。
         */
        public const val GET_RUNTIME_PERMISSIONS: String = "android.permission.GET_RUNTIME_PERMISSIONS"

        /**
         * 允许直接授予应用指定的运行时权限（免弹窗特权）。
         */
        public const val GRANT_RUNTIME_PERMISSIONS: String = "android.permission.GRANT_RUNTIME_PERMISSIONS"

        /**
         * 允许向系统注入底层按键与触摸输入事件。
         */
        public const val INJECT_EVENTS: String = "android.permission.INJECT_EVENTS"

        /**
         * 允许安装设备上其他用户空间已存在的现有应用安装包（Android 10+, API 29）。
         */
        @RequiresApi(Build.VERSION_CODES.Q)
        public const val INSTALL_EXISTING_PACKAGES: String =
            "com.android.permission.INSTALL_EXISTING_PACKAGES"

        /**
         * 允许基础跨用户交互与数据读取。
         */
        public const val INTERACT_ACROSS_USERS: String = "android.permission.INTERACT_ACROSS_USERS"

        /**
         * 允许完全且无限制地跨多用户空间进行所有系统调用与数据交互。
         */
        public const val INTERACT_ACROSS_USERS_FULL: String =
            "android.permission.INTERACT_ACROSS_USERS_FULL"

        /**
         * 允许直接删除应用的内部缓存文件（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        public const val INTERNAL_DELETE_CACHE_FILES: String =
            "android.permission.INTERNAL_DELETE_CACHE_FILES"

        /**
         * 允许依据 UID 强制终止对应应用进程（Android 6.0+, API 23）。
         */
        @RequiresApi(Build.VERSION_CODES.M)
        public const val KILL_UID: String = "android.permission.KILL_UID"

        /**
         * 允许管理与配置 AppOps 限制清单（Android 7.0+, API 24）。
         */
        @RequiresApi(Build.VERSION_CODES.N)
        public const val MANAGE_APP_OPS_RESTRICTIONS: String =
            "android.permission.MANAGE_APP_OPS_RESTRICTIONS"

        /**
         * 允许管理与设置应用 AppOps 操作模式（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        public const val MANAGE_APP_OPS_MODES: String = "android.permission.MANAGE_APP_OPS_MODES"

        /**
         * 允许全功能管理系统底层 AppOps 框架策略（Android 10+, API 29）。
         */
        @RequiresApi(Build.VERSION_CODES.Q)
        public const val MANAGE_APPOPS: String = "android.permission.MANAGE_APPOPS"

        /**
         * 允许管理系统网络底层策略（如计量网络限制、数据节省程序）。
         */
        public const val MANAGE_NETWORK_POLICY: String = "android.permission.MANAGE_NETWORK_POLICY"

        /**
         * 允许管理系统通知监听组件服务（Android 12+, API 31）。
         */
        @RequiresApi(Build.VERSION_CODES.S)
        public const val MANAGE_NOTIFICATION_LISTENERS: String =
            "android.permission.MANAGE_NOTIFICATION_LISTENERS"

        /**
         * 允许管理系统底层传感器服务的特权权限（Android 9.0+, API 28）。
         */
        @RequiresApi(Build.VERSION_CODES.P)
        public const val MANAGE_SENSORS: String = "android.permission.MANAGE_SENSORS"

        /**
         * 允许管理系统多用户账户生命周期（创建、切换、删除用户等）。
         */
        public const val MANAGE_USERS: String = "android.permission.MANAGE_USERS"

        /**
         * 允许读取与修改网络底层特权设置（Android 8.0+, API 26）。
         */
        @RequiresApi(Build.VERSION_CODES.O)
        public const val NETWORK_SETTINGS: String = "android.permission.NETWORK_SETTINGS"

        /**
         * 允许读取特权级电话状态与硬件标识（如 IMEI）。
         */
        public const val READ_PRIVILEGED_PHONE_STATE: String =
            "android.permission.READ_PRIVILEGED_PHONE_STATE"

        /**
         * 允许获取设备上真实的正在运行任务列表（绕过 Android 5.0+ 后的 `getRecentTasks` 隐私限制）。
         */
        public const val REAL_GET_TASKS: String = "android.permission.REAL_GET_TASKS"

        /**
         * 允许撤销已授予给指定应用程序的运行时权限。
         */
        public const val REVOKE_RUNTIME_PERMISSIONS: String =
            "android.permission.REVOKE_RUNTIME_PERMISSIONS"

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

    /**
     * 兼容 Kotlin 大写类引用风格（例如 [ManifestCompat.Permission]）。
     */
    @JvmField
    public val Permission: permission = permission
}
