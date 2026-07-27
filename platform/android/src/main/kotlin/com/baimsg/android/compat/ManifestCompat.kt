package com.baimsg.android.compat

import android.os.Build
import androidx.annotation.RequiresApi

/**
 * Create by Baimsg on 2024/4/22
 *
 **/
public class ManifestCompat {
    public object Permission {
        public const val TERMUX_RUN_COMMAND: String = "com.termux.permission.RUN_COMMAND"

        @RequiresApi(Build.VERSION_CODES.Q)
        public const val ADJUST_RUNTIME_PERMISSIONS_POLICY: String =
            "android.permission.ADJUST_RUNTIME_PERMISSIONS_POLICY"
        public const val CLEAR_APP_USER_DATA: String = "android.permission.CLEAR_APP_USER_DATA"

        @RequiresApi(Build.VERSION_CODES.N)
        public const val CREATE_USERS: String = "android.permission.CREATE_USERS"
        public const val DEVICE_POWER: String = "android.permission.DEVICE_POWER"
        public const val FORCE_STOP_PACKAGES: String = "android.permission.FORCE_STOP_PACKAGES"
        public const val GET_APP_OPS_STATS: String = "android.permission.GET_APP_OPS_STATS"

        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        public const val GET_HISTORICAL_APP_OPS_STATS: String = "android.permission.GET_HISTORICAL_APP_OPS_STATS"
        public const val GET_RUNTIME_PERMISSIONS: String = "android.permission.GET_RUNTIME_PERMISSIONS"
        public const val GRANT_RUNTIME_PERMISSIONS: String = "android.permission.GRANT_RUNTIME_PERMISSIONS"

        @RequiresApi(Build.VERSION_CODES.Q)
        public const val INSTALL_EXISTING_PACKAGES: String = "com.android.permission.INSTALL_EXISTING_PACKAGES"
        public const val INTERACT_ACROSS_USERS: String = "android.permission.INTERACT_ACROSS_USERS"
        public const val INTERACT_ACROSS_USERS_FULL: String = "android.permission.INTERACT_ACROSS_USERS_FULL"

        @RequiresApi(Build.VERSION_CODES.P)
        public const val INTERNAL_DELETE_CACHE_FILES: String = "android.permission.INTERNAL_DELETE_CACHE_FILES"

        @RequiresApi(Build.VERSION_CODES.M)
        public const val KILL_UID: String = "android.permission.KILL_UID"

        @RequiresApi(Build.VERSION_CODES.N)
        public const val MANAGE_APP_OPS_RESTRICTIONS: String = "android.permission.MANAGE_APP_OPS_RESTRICTIONS"

        @RequiresApi(Build.VERSION_CODES.P)
        public const val MANAGE_APP_OPS_MODES: String = "android.permission.MANAGE_APP_OPS_MODES"

        @RequiresApi(Build.VERSION_CODES.Q)
        public const val MANAGE_APPOPS: String = "android.permission.MANAGE_APPOPS"
        public const val MANAGE_NETWORK_POLICY: String = "android.permission.MANAGE_NETWORK_POLICY"

        @RequiresApi(Build.VERSION_CODES.S)
        public const val MANAGE_NOTIFICATION_LISTENERS: String = "android.permission.MANAGE_NOTIFICATION_LISTENERS"
        public const val MANAGE_USERS: String = "android.permission.MANAGE_USERS"
        public const val READ_PRIVILEGED_PHONE_STATE: String = "android.permission.READ_PRIVILEGED_PHONE_STATE"
        public const val REAL_GET_TASKS: String = "android.permission.REAL_GET_TASKS"
        public const val REVOKE_RUNTIME_PERMISSIONS: String = "android.permission.REVOKE_RUNTIME_PERMISSIONS"
        public const val START_ANY_ACTIVITY: String = "android.permission.START_ANY_ACTIVITY"

        @RequiresApi(Build.VERSION_CODES.P)
        public const val SUSPEND_APPS: String = "android.permission.SUSPEND_APPS"
        public const val UPDATE_APP_OPS_STATS: String = "android.permission.UPDATE_APP_OPS_STATS"

        @RequiresApi(Build.VERSION_CODES.S)
        public const val UPDATE_DOMAIN_VERIFICATION_USER_SELECTION: String =
            "android.permission.UPDATE_DOMAIN_VERIFICATION_USER_SELECTION"

        @RequiresApi(Build.VERSION_CODES.P)
        public const val WATCH_APPOPS: String = "android.permission.WATCH_APPOPS"
    }
}
