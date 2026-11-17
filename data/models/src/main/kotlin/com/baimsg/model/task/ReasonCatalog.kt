package com.baimsg.model.task

/**
 * DexForge 运行时 reason 诊断码与本地化解释目录。
 */
public object ReasonCatalog {

    public enum class Severity {
        RESUME,
        INSPECT,
        CONFIGURATION,
        ENVIRONMENT,
        UNKNOWN
    }

    public data class ReasonInfo(
        public val code: String,
        public val severity: Severity,
        public val description: String,
        public val suggestion: String,
    )

    private val REASON_MAP: Map<String, ReasonInfo> = mapOf(
        // Discover
        "discover_runtime_limit" to ReasonInfo(
            code = "discover_runtime_limit",
            severity = Severity.RESUME,
            description = "本次 Worker 已用尽 Discover 设定的时间预算",
            suggestion = "任务已保存 Checkpoint，可以继续（Resume）任务",
        ),
        "discover_close_pending" to ReasonInfo(
            code = "discover_close_pending",
            severity = Severity.RESUME,
            description = "停止 Early Capture 后最终重新检查仍未收口",
            suggestion = "可重启目标应用继续收口",
        ),
        "early_capture_arm_failed" to ReasonInfo(
            code = "early_capture_arm_failed",
            severity = Severity.ENVIRONMENT,
            description = "Early Capture 内存捕获钩子启动失败",
            suggestion = "请检查设备 ART 运行时是否正常注入",
        ),
        "discover_artifact_write_failed" to ReasonInfo(
            code = "discover_artifact_write_failed",
            severity = Severity.INSPECT,
            description = "某个已发现的 DEX 未能成功写入到 artifacts 目录",
            suggestion = "请检查 /data/local/tmp 磁盘空间或文件写入权限",
        ),

        // Restore
        "restore_runtime_owner_missing" to ReasonInfo(
            code = "restore_runtime_owner_missing",
            severity = Severity.ENVIRONMENT,
            description = "当前进程不能重新绑定或验证 Restore 运行宿主",
            suggestion = "请确认目标应用进程未异常退出",
        ),
        "restore_method_stalled" to ReasonInfo(
            code = "restore_method_stalled",
            severity = Severity.INSPECT,
            description = "Watchdog 确认单个方法调用超时，该方法已被隔离",
            suggestion = "已自动跳过卡顿方法，可继续执行",
        ),
        "restore_class_stalled" to ReasonInfo(
            code = "restore_class_stalled",
            severity = Severity.INSPECT,
            description = "Watchdog 确认类解析/初始化超时，已隔离当前类",
            suggestion = "已自动跳过问题类，可继续执行",
        ),
        "restore_not_selected" to ReasonInfo(
            code = "restore_not_selected",
            severity = Severity.INSPECT,
            description = "DEX 被任务 selection 白名单排除",
            suggestion = "如需恢复该 DEX，请调整 selection.dex_ids 配置",
        ),
        "restore_cdex_skipped" to ReasonInfo(
            code = "restore_cdex_skipped",
            severity = Severity.INSPECT,
            description = "CDEX 紧凑格式已被保存，但不支持直接标准还原",
            suggestion = "属于正常跳过记录，无需处理",
        ),

        // Publish
        "publish_staging_write_failed" to ReasonInfo(
            code = "publish_staging_write_failed",
            severity = Severity.ENVIRONMENT,
            description = "Restore 还原 DEX 写入暂存区（staging）失败",
            suggestion = "请检查磁盘写入权限和存储空间",
        ),
    )

    /**
     * 获取 reason 的本地化描述信息。
     */
    public fun resolve(code: String): ReasonInfo {
        if (code.isBlank()) {
            return ReasonInfo(
                code = "",
                severity = Severity.UNKNOWN,
                description = "正常运行中",
                suggestion = "",
            )
        }
        return REASON_MAP[code] ?: ReasonInfo(
            code = code,
            severity = Severity.UNKNOWN,
            description = "运行时事件/原因: $code",
            suggestion = "请检查诊断日志以获取更多细节",
        )
    }
}
