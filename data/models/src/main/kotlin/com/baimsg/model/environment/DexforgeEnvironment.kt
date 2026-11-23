package com.baimsg.model.environment

/**
 * Create by Baimsg on 2026/11/20
 *
 * DexForge 运行环境探测结果。
 *
 * @property releaseManifest `/system/etc/dexforge/release.json` 解析结果（无 Root 直读）
 * @property libart64Verification 64 位 `libart.so` SHA-256 校验结果
 * @property libart32Verification 32 位 `libart.so` SHA-256 校验结果
 * @property installd64Verification `installd` 守护进程 SHA-256 校验结果
 * @property noDexoptPackages `no-dexopt` 白名单中的应用包名
 * @property activeConfigsCount 仍残留在应用私有目录中的注入配置数量
 * @property totalTasksCount 设备上已产生的任务输出目录数量
 */
public data class DexforgeEnvironment(
    public val releaseManifest: SystemReleaseManifest?,
    public val libart64Verification: ArtifactVerification,
    public val libart32Verification: ArtifactVerification,
    public val installd64Verification: ArtifactVerification,
    public val noDexoptPackages: Set<String>,
    public val activeConfigsCount: Int,
    public val totalTasksCount: Int,
) {
    public val art64Patched: Boolean
        get() = libart64Verification.isVerified

    public val art32Patched: Boolean
        get() = libart32Verification.isVerified

    public val installdPatched: Boolean
        get() = installd64Verification.isVerified
}
