package com.baimsg.model.task

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DexForge 运行时当前任务状态权威快照 (manifest.json) 协议模型。
 */
@Serializable
public data class TaskManifest(
    @SerialName("schema_version")
    public val schemaVersion: Int = 1,
    @SerialName("task_id")
    public val taskId: String = "",
    @SerialName("run_id")
    public val runId: String = "",
    @SerialName("config_digest")
    public val configDigest: String = "",
    @SerialName("status")
    public val status: String = ManifestStatus.RUNNING.value,
    @SerialName("active_stage")
    public val activeStage: String = ManifestActiveStage.STARTING.value,
    @SerialName("outcome")
    public val outcome: String = ManifestOutcome.NONE.value,
    @SerialName("reason")
    public val reason: String = "",
    @SerialName("revision")
    public val revision: Long = 0,
    @SerialName("dexes_revision")
    public val dexesRevision: Long = 0,
    @SerialName("last_event_sequence")
    public val lastEventSequence: Long = 0,
    @SerialName("updated_at_ms")
    public val updatedAtMs: Long = 0,
    @SerialName("completed_stages")
    public val completedStages: List<String> = emptyList(),
    @SerialName("discover_summary")
    public val discoverSummary: StageSummary = StageSummary(),
    @SerialName("restore_summary")
    public val restoreSummary: StageSummary = StageSummary(),
    @SerialName("dexes")
    public val dexes: List<DexRecord> = emptyList(),
    @SerialName("quality_flags")
    public val qualityFlags: List<String> = emptyList(),
) {
    public val statusEnum: ManifestStatus
        get() = ManifestStatus.from(status)

    public val activeStageEnum: ManifestActiveStage
        get() = ManifestActiveStage.from(activeStage)

    public val outcomeEnum: ManifestOutcome
        get() = ManifestOutcome.from(outcome)
}

/**
 * 任务总体状态枚举。
 */
@Serializable
public enum class ManifestStatus(public val value: String) {
    @SerialName("running")
    RUNNING("running"),
    @SerialName("paused")
    PAUSED("paused"),
    @SerialName("failed")
    FAILED("failed"),
    @SerialName("completed")
    COMPLETED("completed"),
    @SerialName("unknown")
    UNKNOWN("unknown");

    public companion object {
        public fun from(value: String): ManifestStatus =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

/**
 * 任务当前所处顶层阶段。
 */
@Serializable
public enum class ManifestActiveStage(public val value: String) {
    @SerialName("starting")
    STARTING("starting"),
    @SerialName("discovering")
    DISCOVERING("discovering"),
    @SerialName("frozen")
    FROZEN("frozen"),
    @SerialName("restoring")
    RESTORING("restoring"),
    @SerialName("publishing")
    PUBLISHING("publishing"),
    @SerialName("done")
    DONE("done"),
    @SerialName("unknown")
    UNKNOWN("unknown");

    public companion object {
        public fun from(value: String): ManifestActiveStage =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

/**
 * 终态质量结果。
 */
@Serializable
public enum class ManifestOutcome(public val value: String) {
    @SerialName("none")
    NONE("none"),
    @SerialName("complete")
    COMPLETE("complete"),
    @SerialName("partial")
    PARTIAL("partial"),
    @SerialName("failed")
    FAILED("failed"),
    @SerialName("unknown")
    UNKNOWN("unknown");

    public companion object {
        public fun from(value: String): ManifestOutcome =
            entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: UNKNOWN
    }
}

/**
 * 阶段统计摘要（Discover/Restore 复用此结构）。
 */
@Serializable
public data class StageSummary(
    @SerialName("dex_count")
    public val dexCount: Int = 0,
    @SerialName("class_count")
    public val classCount: Int = 0,
    @SerialName("method_count")
    public val methodCount: Int = 0,
    @SerialName("captured_method_count")
    public val capturedMethodCount: Int = 0,
    @SerialName("skipped_method_count")
    public val skippedMethodCount: Int = 0,
    @SerialName("failed_method_count")
    public val failedMethodCount: Int = 0,
)

/**
 * Discover 阶段捕获的 DEX 投影记录。
 */
@Serializable
public data class DexRecord(
    @SerialName("dex_id")
    public val dexId: String,
    @SerialName("logical_id")
    public val logicalId: String = "",
    @SerialName("location")
    public val location: String = "",
    @SerialName("sha256")
    public val sha256: String = "",
    @SerialName("artifact_path")
    public val artifactPath: String = "",
    @SerialName("restore_family_id")
    public val restoreFamilyId: String = "",
    @SerialName("kind")
    public val kind: String = KIND_DEX,
    @SerialName("source_mask")
    public val sourceMask: Int = 0,
    @SerialName("byte_size")
    public val byteSize: Long = 0,
    @SerialName("inventory")
    public val inventory: DexInventory = DexInventory(),
    @SerialName("canonical")
    public val canonical: Boolean = false,
    @SerialName("repaired")
    public val repaired: Boolean = false,
    @SerialName("available")
    public val available: Boolean = false,
) {
    public companion object {
        public const val KIND_DEX: String = "dex"
        public const val KIND_CDEX: String = "cdex"

        public const val SOURCE_DEX_CACHE: Int = 1 shl 0
        public const val SOURCE_CLASS_LOADER_COOKIE: Int = 1 shl 1
        public const val SOURCE_EARLY_IN_MEMORY: Int = 1 shl 2
    }
}

/**
 * DEX 内部类与方法清单完整度。
 */
@Serializable
public data class DexInventory(
    @SerialName("class_count")
    public val classCount: Int = 0,
    @SerialName("method_id_count")
    public val methodIdCount: Int = 0,
    @SerialName("coded_method_count")
    public val codedMethodCount: Int = 0,
    @SerialName("native_method_count")
    public val nativeMethodCount: Int = 0,
    @SerialName("abstract_method_count")
    public val abstractMethodCount: Int = 0,
    @SerialName("stub_method_count")
    public val stubMethodCount: Int = 0,
    @SerialName("complete")
    public val complete: Boolean = false,
)
