package com.baimsg.model.task

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DexForge 运行时可续跑游标 (checkpoint.json) 协议模型。
 *
 * 记录下次 Worker 恢复执行的位置。任务正常完成进入 done 后此文件会被删除。
 */
@Serializable
public data class TaskCheckpoint(
    @SerialName("schema_version")
    public val schemaVersion: Int = 1,
    @SerialName("task_id")
    public val taskId: String,
    @SerialName("run_id")
    public val runId: String,
    @SerialName("config_digest")
    public val configDigest: String,
    @SerialName("stage")
    public val stage: String,
    @SerialName("phase")
    public val phase: String,
    @SerialName("family_id")
    public val familyId: String = "",
    @SerialName("dex_id")
    public val dexId: String = "",
    @SerialName("class_cursor")
    public val classCursor: Int = 0,
    @SerialName("method_cursor")
    public val methodCursor: Int = 0,
    @SerialName("discovery_round")
    public val discoveryRound: Int = 0,
    @SerialName("attempt")
    public val attempt: Int = 1,
    @SerialName("pending_recovery_count")
    public val pendingRecoveryCount: Int = 0,
    @SerialName("manifest_revision")
    public val manifestRevision: Long = 0,
    @SerialName("revision")
    public val revision: Long = 0,
)
