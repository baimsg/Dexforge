package com.baimsg.common.app

/**
 * Create by Baimsg on 2025/2/12
 *
 */
public data class ApplicationInfo(
    val packageName: String,
    val debugBuild: Boolean,
    val versionName: String,
    val versionCode: Long,
    val cachePath: () -> String,
    val filePath: () -> String,
)
