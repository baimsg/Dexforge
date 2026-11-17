package com.baimsg.model.task

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DexForge 运行时不可变任务输入 (task.json) 协议模型。
 *
 * 对应底层 Protocol V1 规范。
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class TaskConfig(
    @SerialName("schema_version")
    public val schemaVersion: Int = 1,
    @SerialName("task")
    public val task: TaskIdentity,
    @SerialName("target")
    public val target: TaskTarget = TaskTarget(),
    @SerialName("output")
    public val output: TaskOutput = TaskOutput(),
    @SerialName("stages")
    public val stages: String = STAGE_DISCOVER,
    @SerialName("discover")
    public val discover: DiscoverConfig = DiscoverConfig(),
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("restore")
    public val restore: RestoreConfig? = null,
) {
    public companion object {
        public const val STAGE_DISCOVER: String = "discover"
        public const val STAGE_RESTORE: String = "restore"
    }
}

/**
 * 任务身份标识。
 */
@Serializable
public data class TaskIdentity(
    @SerialName("id")
    public val id: String,
    @SerialName("skip_if_completed")
    public val skipIfCompleted: Boolean = true,
)

/**
 * 目标进程范围限定。
 */
@Serializable
public data class TaskTarget(
    @SerialName("process")
    public val process: String? = null,
    @SerialName("include_child_processes")
    public val includeChildProcesses: Boolean = false,
)

/**
 * 任务输出根目录。
 */
@Serializable
public data class TaskOutput(
    @SerialName("root")
    public val root: String = "/data/local/tmp/dexforge-output",
)

/**
 * Discover 阶段详细配置。
 */
@Serializable
public data class DiscoverConfig(
    @SerialName("early_in_memory_capture")
    public val earlyInMemoryCapture: Boolean = true,
    @SerialName("first_scan_delay_ms")
    public val firstScanDelayMs: Int = 10000,
    @SerialName("active_scan_interval_ms")
    public val activeScanIntervalMs: Int = 3000,
    @SerialName("idle_scan_interval_ms")
    public val idleScanIntervalMs: Int = 3000,
    @SerialName("finish_idle_rounds")
    public val finishIdleRounds: Int = 1,
    @SerialName("early_in_memory_capture_min_ms")
    public val earlyInMemoryCaptureMinMs: Int = 10000,
    @SerialName("max_runtime_ms")
    public val maxRuntimeMs: Int = 260000,
    @SerialName("cookie_max_attempts")
    public val cookieMaxAttempts: Int = 2,
    @SerialName("max_dex_records")
    public val maxDexRecords: Int = 256,
)

/**
 * Restore 阶段详细配置。
 */
@Serializable
public data class RestoreConfig(
    @SerialName("selection")
    public val selection: RestoreSelection = RestoreSelection(),
    @SerialName("execution")
    public val execution: RestoreExecution = RestoreExecution(),
    @SerialName("protection")
    public val protection: RestoreProtection = RestoreProtection(),
)

/**
 * Restore 候选方法选择策略。
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class RestoreSelection(
    @SerialName("candidate_mode")
    public val candidateMode: String = MODE_DECLARED_ALL,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("stub_kinds")
    public val stubKinds: List<String>? = null,
    @SerialName("dex_ids")
    public val dexIds: List<String> = emptyList(),
) {
    public companion object {
        public const val MODE_DECLARED_ALL: String = "declared_all"
        public const val MODE_STUB: String = "stub"

        public val DEFAULT_STUB_KINDS: List<String> = listOf("nop", "goto", "return")
    }
}

/**
 * Restore 执行参数。
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
public data class RestoreExecution(
    @SerialName("include_constructors")
    public val includeConstructors: Boolean = true,
    @SerialName("initialize_classes")
    public val initializeClasses: Boolean = true,
    @SerialName("max_runtime_ms")
    public val maxRuntimeMs: Int = 600000,
    @EncodeDefault(EncodeDefault.Mode.NEVER)
    @SerialName("stall_timeout_ms")
    public val stallTimeoutMs: Int = 0,
)

/**
 * Restore fake invoke 期间的异常与终止拦截保护。
 */
@Serializable
public data class RestoreProtection(
    @SerialName("java_termination")
    public val javaTermination: Boolean = true,
    @SerialName("uncaught_exception")
    public val uncaughtException: Boolean = true,
)
