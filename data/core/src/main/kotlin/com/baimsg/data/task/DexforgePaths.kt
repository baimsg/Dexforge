package com.baimsg.data.task

import android.annotation.SuppressLint
import com.baimsg.android.policy.PolicyManager

/**
 * DexForge 设备端文件协议路径的统一定义。
 *
 * 任务输出、注入配置与产物导出相关的路径只在此处维护，避免 Presenter、MCP 与核心层各自拼接。
 */
@SuppressLint("SdCardPath")
public object DexforgePaths {

    /**
     * 系统固件中的 DexForge 发布版本清单路径
     */
    public const val SYSTEM_RELEASE_MANIFEST_PATH: String = "/system/etc/dexforge/release.json"

    /**
     * 32 位与 64 位 ART 运行时库以及 installd 守护进程路径
     */
    public const val LIBART_32_PATH: String = "/apex/com.android.art/lib/libart.so"
    public const val LIBART_64_PATH: String = "/apex/com.android.art/lib64/libart.so"
    public const val INSTALLD_64_PATH: String = "/system/bin/installd"

    /**
     * `no-dexopt` 免编译白名单文件路径
     */
    public const val NO_DEXOPT_POLICY_PATH: String = PolicyManager.POLICY_PATH

    /**
     * 所有应用私有目录中已注入的任务配置
     */
    public const val INJECTED_CONFIG_GLOB: String = "/data/data/*/dexforge/config.json"

    /**
     * 所有应用私有目录中已产生的任务输出目录
     */
    public const val ALL_TASK_DIRS_GLOB: String = "/data/data/*/dexforge-output/tasks/task_*"

    /**
     * 清理注入配置时需要删除的全部位置（含多用户别名与调试回退目录）
     */
    public val INJECTED_CONFIG_CLEANUP_GLOBS: List<String> = listOf(
        "/data/data/*/dexforge",
        "/data/user/0/*/dexforge",
        "/data/local/tmp/dexforge/*.json",
    )

    /**
     * 目标应用私有目录下的任务输出根目录
     */
    public fun outputRoot(packageName: String): String = "/data/data/$packageName/dexforge-output"

    /**
     * 由输出根目录与任务 ID 推导任务目录
     */
    public fun taskDir(outputRoot: String, taskId: String): String = "$outputRoot/tasks/$taskId"

    /**
     * 跨应用按任务 ID 查找任务目录的通配路径
     */
    public fun taskDirGlob(taskId: String): String = "/data/data/*/dexforge-output/tasks/$taskId"

    /**
     * 旧版本写入 `/data/local/tmp` 的任务目录，仅作查找回退
     */
    public fun legacyTaskDir(taskId: String): String = "/data/local/tmp/dexforge-output/tasks/$taskId"

    /**
     * 产物默认导出目录
     */
    public fun exportDir(taskId: String): String = "/sdcard/Download/Dexforge/$taskId"
}
