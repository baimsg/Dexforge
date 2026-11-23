package com.baimsg.model.environment

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Create by Baimsg on 2026/11/20
 *
 */
/**
 * `/system/etc/dexforge/release.json` 系统固件发布清单模型。
 */
@Serializable
public data class SystemReleaseManifest(
    @SerialName("schema_version")
    public val schemaVersion: Int = 1,
    @SerialName("kind")
    public val kind: String = "",
    @SerialName("release_id")
    public val releaseId: String = "",
    @SerialName("label")
    public val label: String = "",
    @SerialName("created_at_utc")
    public val createdAtUtc: String = "",
    @SerialName("source_fingerprint")
    public val sourceFingerprint: String = "",
    @SerialName("artifacts")
    public val artifacts: Map<String, ReleaseArtifactSpec> = emptyMap(),
)

/**
 * 发布清单中的单个系统二进制产物哈希与大小契约。
 */
@Serializable
public data class ReleaseArtifactSpec(
    @SerialName("sha256")
    public val sha256: String = "",
    @SerialName("size_bytes")
    public val sizeBytes: Long = -1L,
)
