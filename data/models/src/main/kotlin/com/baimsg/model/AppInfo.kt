package com.baimsg.model

import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Create by Baimsg on 2025/2/13
 *
 */
public data class AppInfo(
    val packageName: String,
    val packageLabel: String,
    val uid: Int,
    val userId: Int,
    val flags: Int,
    val sharedUserId: String,
    val versionName: String,
    val versionCode: Long,
    val targetSdkVersion: Int,
    val certName: String,
    val certAlgo: String,
    val hookEnabled: Boolean,
    val isInstalled: Boolean,
    val hasActivities: Boolean,
    val installedTime: Instant,
    val lastUpdatedTime: Instant,
    val lastActionTime: Instant,
) {
    public companion object {
        public val PREVIEW: AppInfo = AppInfo(
            packageName = "com.baimsg.test",
            packageLabel = "调试助手",
            uid = 0,
            userId = 0,
            flags = 0,
            sharedUserId = "0",
            versionName = "1.0.0",
            versionCode = 1,
            targetSdkVersion = 32,
            certName = "",
            certAlgo = "",
            hookEnabled = false,
            isInstalled = true,
            hasActivities = true,
            installedTime = Clock.System.now(),
            lastUpdatedTime = Clock.System.now(),
            lastActionTime = Clock.System.now(),
        )
    }
}