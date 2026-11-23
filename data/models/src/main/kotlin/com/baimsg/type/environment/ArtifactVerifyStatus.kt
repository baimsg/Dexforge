package com.baimsg.type.environment

/**
 * Create by Baimsg on 2026/11/20
 *
 * 单个系统补丁文件的 SHA-256 校验结果状态。
 */
public enum class ArtifactVerifyStatus {
    /**
     * 实际 SHA-256 与 `release.json` 中的期望值完全一致
     */
    MATCH,

    /**
     * 文件可读，但 `release.json` 中没有对应期望哈希
     */
    READABLE_NO_EXPECTED_HASH,

    /**
     * 实际 SHA-256 与 `release.json` 不一致
     */
    MISMATCH,

    /**
     * 无权限读取或文件不存在
     */
    FAILED;

    public fun isMatch(): Boolean = this == MATCH
}
