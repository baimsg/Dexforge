package com.baimsg.model.environment

import com.baimsg.type.environment.ArtifactVerifyStatus

/**
 * Create by Baimsg on 2026/11/20
 *
 * 单个系统补丁产物的校验详情。
 */
public data class ArtifactVerification(
    public val name: String,
    public val path: String,
    public val status: ArtifactVerifyStatus,
    public val actualSha256: String? = null,
    public val expectedSha256: String? = null,
    public val readViaRootFallback: Boolean = false,
    public val errorMessage: String? = null,
) {
    public val isVerified: Boolean
        get() = status == ArtifactVerifyStatus.MATCH
}