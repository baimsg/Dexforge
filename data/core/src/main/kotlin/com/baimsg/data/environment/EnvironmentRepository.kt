package com.baimsg.data.environment

import com.baimsg.android.policy.PolicyManager
import com.baimsg.android.root.RootAccess
import com.baimsg.android.root.RootFileUtils
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.data.task.DexforgePaths
import com.baimsg.model.environment.ArtifactVerification
import com.baimsg.model.environment.DexforgeEnvironment
import com.baimsg.model.environment.SystemReleaseManifest
import com.baimsg.type.environment.ArtifactVerifyStatus
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest


/**
 * DexForge 运行环境的探测与清理。
 *
 * - 系统补丁校验（`release.json`、`libart32`、`libart64`、`installd64`）优先采用普通 App 权限无 Root 直读并计算 SHA-256，
 *   同时向 Logcat 输出 `DexForgeAccessCheck` 标签日志；
 * - 若某个文件因 SELinux 限制无法无 Root 直读且当前已获得 Root 权限，则可选使用特权通道补齐 UI 状态。
 */
@Inject
@SingleIn(AppScope::class)
public class EnvironmentRepository(
    private val dispatchers: AppCoroutineDispatchers,
) {
    private val json: Json = Json {
        ignoreUnknownKeys = true
    }

    private val _environment = MutableStateFlow<DexforgeEnvironment?>(null)

    /**
     * 最近一次环境探测结果缓存流。
     */
    public val environment: StateFlow<DexforgeEnvironment?> = _environment.asStateFlow()

    /**
     * 探测系统发布清单、ART 与 installd 补丁 SHA-256、免编译策略与任务残留状态。
     */
    public suspend fun probe(includeRootStats: Boolean = RootAccess.isGranted()): DexforgeEnvironment =
        withContext(dispatchers.io) {
            val manifest = readReleaseManifestUnprivileged()

            val libart32 = verifyArtifact(
                name = "libart32",
                path = DexforgePaths.LIBART_32_PATH,
                expectedSha256 = manifest?.artifacts?.get("libart32")?.sha256,
                allowRootFallback = includeRootStats,
            )
            val libart64 = verifyArtifact(
                name = "libart64",
                path = DexforgePaths.LIBART_64_PATH,
                expectedSha256 = manifest?.artifacts?.get("libart64")?.sha256,
                allowRootFallback = includeRootStats,
            )
            val installd64 = verifyArtifact(
                name = "installd64",
                path = DexforgePaths.INSTALLD_64_PATH,
                expectedSha256 = manifest?.artifacts?.get("installd64")?.sha256,
                allowRootFallback = includeRootStats,
            )

            val noDexoptPackages = if (includeRootStats) {
                PolicyManager.listNoDexoptPackages().getOrDefault(emptySet())
            } else {
                emptySet()
            }
            val activeConfigsCount = if (includeRootStats) {
                countFiles(DexforgePaths.INJECTED_CONFIG_GLOB)
            } else {
                0
            }
            val totalTasksCount = if (includeRootStats) {
                countFiles(DexforgePaths.ALL_TASK_DIRS_GLOB)
            } else {
                0
            }

            DexforgeEnvironment(
                releaseManifest = manifest,
                libart64Verification = libart64,
                libart32Verification = libart32,
                installd64Verification = installd64,
                noDexoptPackages = noDexoptPackages,
                activeConfigsCount = activeConfigsCount,
                totalTasksCount = totalTasksCount,
            ).also {
                _environment.value = it
            }
        }

    /**
     * 无 Root 直读 `/system/etc/dexforge/release.json`，并按 `DexForgeAccessCheck` 格式输出 Logcat。
     */
    private fun readReleaseManifestUnprivileged(): SystemReleaseManifest? {
        val manifestPath = DexforgePaths.SYSTEM_RELEASE_MANIFEST_PATH
        return try {
            val text = File(manifestPath).readText(Charsets.UTF_8)
            val parsed = json.decodeFromString(SystemReleaseManifest.serializer(), text)
            logI(
                "manifest=READABLE " +
                        "release_id=${parsed.releaseId.ifBlank { "unknown" }} " +
                        "label=${parsed.label}",
            )
            parsed
        } catch (error: Exception) {
            logE(
                "manifest=FAILED path=$manifestPath " +
                        "error=${error.javaClass.simpleName}: ${error.message}",
            )
            null
        }
    }

    /**
     * 优先以普通 App 权限直接计算文件 SHA-256 并输出 `DexForgeAccessCheck` 日志；
     * 若无 Root 直读因 SELinux 被拒且 [allowRootFallback] 为 true，则通过特权通道兜底计算。
     */
    private suspend fun verifyArtifact(
        name: String,
        path: String,
        expectedSha256: String?,
        allowRootFallback: Boolean,
    ): ArtifactVerification {
        val cleanExpected = expectedSha256?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }

        // 1. 先执行纯粹的无 सु (unprivileged) 直读并打印标准 DexForgeAccessCheck 日志
        try {
            val actual = sha256Unprivileged(File(path))
            val status = resolveStatus(actual, cleanExpected)
            logI(
                "$name=${status.name} path=$path actual_sha256=$actual",
            )
            return ArtifactVerification(
                name = name,
                path = path,
                status = status,
                actualSha256 = actual,
                expectedSha256 = cleanExpected,
                readViaRootFallback = false,
            )
        } catch (error: Exception) {
            logE(
                "$name=FAILED path=$path error=${error.javaClass.simpleName}: ${error.message}",
            )

            // 2. 若普通权限因 SELinux 被拒（如 /system/bin/installd），在已授权 Root 时使用特权通道补齐校验
            if (allowRootFallback) {
                RootFileUtils.sha256(path).getOrNull()?.let { rootActual ->
                    val status = resolveStatus(rootActual, cleanExpected)
                    logI(
                        "$name=${status.name} (via_root_fallback) path=$path actual_sha256=$rootActual",
                    )
                    return ArtifactVerification(
                        name = name,
                        path = path,
                        status = status,
                        actualSha256 = rootActual,
                        expectedSha256 = cleanExpected,
                        readViaRootFallback = true,
                    )
                }
            }

            return ArtifactVerification(
                name = name,
                path = path,
                status = ArtifactVerifyStatus.FAILED,
                expectedSha256 = cleanExpected,
                errorMessage = "${error.javaClass.simpleName}: ${error.message}",
            )
        }
    }

    private fun resolveStatus(actual: String, expected: String?): ArtifactVerifyStatus = when {
        expected == null -> ArtifactVerifyStatus.READABLE_NO_EXPECTED_HASH
        actual.equals(expected, ignoreCase = true) -> ArtifactVerifyStatus.MATCH
        else -> ArtifactVerifyStatus.MISMATCH
    }

    private fun sha256Unprivileged(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { byte ->
            "%02x".format(byte.toInt() and 0xff)
        }
    }

    /**
     * 实时切换指定包名的 `no-dexopt` 免预编译白名单状态，并立即同步更新内存中的 [environment] 状态流。
     *
     * @param packageName 目标应用包名
     * @param enabled true 表示加入白名单，false 表示从白名单移除
     * @return 操作后的最新白名单生效状态
     */
    public suspend fun setNoDexopt(
        packageName: String,
        enabled: Boolean,
    ): Result<Boolean> = withContext(dispatchers.io) {
        runCatching {
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                throw SecurityException("Root access is required to modify no-dexopt policy")
            }
            if (enabled) {
                PolicyManager.enableNoDexopt(packageName).getOrThrow()
                runCatching { PolicyManager.resetCompilerFilterToVerify(packageName) }
            } else {
                PolicyManager.disableNoDexopt(packageName).getOrThrow()
            }
            val updatedPackages = PolicyManager.listNoDexoptPackages().getOrThrow()
            val currentEnv = _environment.value
            if (currentEnv != null) {
                _environment.value = currentEnv.copy(noDexoptPackages = updatedPackages)
            } else {
                probe(includeRootStats = true)
            }
            packageName in updatedPackages
        }
    }

    /**
     * 轻量刷新运行时动态统计项（免编译白名单、活跃注入配置数、累计任务目录数），
     * 复用已缓存的系统固件补丁 SHA-256 校验结果，避免重复计算大文件哈希导致界面阻塞。
     */
    public suspend fun refreshRuntimeStats(): DexforgeEnvironment = withContext(dispatchers.io) {
        val currentEnv = _environment.value ?: return@withContext probe()
        if (!RootAccess.isGranted()) return@withContext currentEnv

        val noDexoptPackages = PolicyManager.listNoDexoptPackages().getOrDefault(currentEnv.noDexoptPackages)
        val activeConfigsCount = countFiles(DexforgePaths.INJECTED_CONFIG_GLOB)
        val totalTasksCount = countFiles(DexforgePaths.ALL_TASK_DIRS_GLOB)

        currentEnv.copy(
            noDexoptPackages = noDexoptPackages,
            activeConfigsCount = activeConfigsCount,
            totalTasksCount = totalTasksCount,
        ).also {
            _environment.value = it
        }
    }

    /**
     * 清理所有应用中残留的注入配置。
     *
     * @return 清理前检测到的配置数量
     */
    public suspend fun cleanInjectedConfigs(): Int = withContext(dispatchers.io) {
        val count = countFiles(DexforgePaths.INJECTED_CONFIG_GLOB)
        RootFileUtils.deleteGlob(*DexforgePaths.INJECTED_CONFIG_CLEANUP_GLOBS.toTypedArray())
        count
    }

    private suspend fun countFiles(glob: String): Int =
        RootFileUtils.listFiles(glob).getOrDefault(emptyList()).size

}
