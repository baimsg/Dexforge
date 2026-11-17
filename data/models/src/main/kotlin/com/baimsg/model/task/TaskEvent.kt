package com.baimsg.model.task

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DexForge 运行时生命周期审计事件 (events.jsonl) 协议单行模型。
 */
@Serializable
public data class TaskEvent(
    @SerialName("schema_version")
    public val schemaVersion: Int = 1,
    @SerialName("task_id")
    public val taskId: String,
    @SerialName("run_id")
    public val runId: String,
    @SerialName("config_digest")
    public val configDigest: String,
    @SerialName("sequence")
    public val sequence: Long,
    @SerialName("attempt")
    public val attempt: Int,
    @SerialName("occurred_at_ms")
    public val occurredAtMs: Long,
    @SerialName("stage")
    public val stage: String,
    @SerialName("event")
    public val event: String,
    @SerialName("status")
    public val status: String,
    @SerialName("entity_type")
    public val entityType: String = "",
    @SerialName("entity_id")
    public val entityId: String = "",
    @SerialName("reason")
    public val reason: String = "",
) {
    public val statusEnum: ManifestStatus
        get() = ManifestStatus.from(status)

    public companion object {
        public const val EVENT_TASK_STARTED: String = "task_started"
        public const val EVENT_DISCOVER_STARTED: String = "discover_started"
        public const val EVENT_DISCOVER_PAUSED: String = "discover_paused"
        public const val EVENT_DISCOVER_FROZEN: String = "discover_frozen"
        public const val EVENT_RESTORE_STARTED: String = "restore_started"
        public const val EVENT_RESTORE_PAUSED: String = "restore_paused"
        public const val EVENT_RESTORE_FAILED: String = "restore_failed"
        public const val EVENT_PUBLISH_STARTED: String = "publish_started"
        public const val EVENT_PUBLISH_COMPLETED: String = "publish_completed"
        public const val EVENT_TASK_COMPLETED: String = "task_completed"
        public const val EVENT_TASK_FAILED: String = "task_failed"
    }
}
