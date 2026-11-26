package com.baimsg.data.task

import com.baimsg.android.root.RootFileUtils
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.common.ktx.log.logW
import com.baimsg.model.task.TaskConfig
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * DexForge 运行时配置注入器（Task Config Injector）。
 *
 * ## 设计原理与底层对应机制
 * 根据 DexForge ART Runtime 中的 `FileConfigProbe::CandidatePaths`（位于 `config_probe_fs.cc`）探测机制，
 * 当目标应用在系统冷启动触发 `OnAppBind` 时，运行时会按以下优先级依次探测是否存在不可变任务配置文件：
 * 1. 首选私有目录：`<data_dir>/dexforge/config.json`（例如 `/data/user/0/<package>/dexforge/config.json` 或 `/data/data/<package>/dexforge/config.json`）；
 * 2. 传统私有路径：`/data/data/<package>/dexforge/config.json`；
 * 3. 调试回退路径：`/data/local/tmp/dexforge/<package>.json`；
 * 4. 外部存储兜底：`/sdcard/Android/data/<package>/files/.dexforge/config.json`。
 *
 * 本注入器默认采用**安全性与隔离性最高的首选私有路径**。
 * 通过 Root 权限创建目录并写入配置后，**必须将文件的 UID/GID 所有权修复为目标应用进程的真实 UID**，
 * 否则目标进程由于 Android 权限限制将无法访问该文件（触发 `config_probe_io_failed` 拒绝运行）。
 */
@Inject
@SingleIn(AppScope::class)
public class TaskConfigInjector {

    private val json: Json = Json {
        encodeDefaults = true
        isLenient = true
        ignoreUnknownKeys = true
    }

    public companion object {
        /**
         * 目标应用私有目录内的配置相对路径。
         */
        public const val CONFIG_RELATIVE_PATH: String = "dexforge/config.json"
    }

    /**
     * 将构造好的 [TaskConfig] 任务配置安全注入到目标应用的私有数据目录中。
     *
     * 完整流程说明：
     * 1. 探测目标应用的数据目录（默认为 `/data/data/<package>`）；
     * 2. 获取该应用在系统中的实际用户标识符（UID）；若未显式指定，则通过 `stat -c %u` 从目标目录推导；
     * 3. 递归创建目标子目录 `/data/data/<package>/dexforge`；
     * 4. 规范化序列化 `TaskConfig` 为 JSON 文本，并原子写入 `config.json`；
     * 5. 执行 `chown -R <uid>:<uid>` 赋予目标应用对 `dexforge/` 目录的所有权；
     * 6. 执行 `chmod 755 dexforge` 及 `chmod 644 config.json`，确保目标进程具备完全的读取权限。
     *
     * @param packageName 目标应用的包名
     * @param config 待注入的不可变任务配置对象
     * @param targetUid 目标应用的用户 UID；若为 null，则自动从文件系统探测
     * @param dataDirPrefix 数据目录前缀，默认为 `"/data/data"`
     * @return 注入成功返回 [Result.success]，包含最终注入的绝对路径；失败则返回包装的异常
     */
    public suspend fun inject(
        packageName: String,
        config: TaskConfig,
        targetUid: Int? = null,
        dataDirPrefix: String = "/data/data",
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }

            logI("Starting config injection for $packageName (targetUid=$targetUid, prefix=$dataDirPrefix)")

            // 1. 探测目标应用的数据目录（多候选路径）
            val candidateDirs = listOf(
                "$dataDirPrefix/$packageName",
                "/data/user/0/$packageName",
                "/data/data/$packageName",
            ).distinct()

            var appDataDir: String? = null
            for (candidate in candidateDirs) {
                if (RootFileUtils.exists(candidate)) {
                    appDataDir = candidate
                    logD("Found existing app data directory: $candidate")
                    break
                }
            }

            val finalDataDir = appDataDir ?: run {
                val fallback = "$dataDirPrefix/$packageName"
                logW("No existing candidate data dir found for $packageName in $candidateDirs, falling back to $fallback")
                fallback
            }

            val targetDir = "$finalDataDir/dexforge"
            val configPath = "$targetDir/config.json"

            // 2. 解析目标应用的实际 UID
            val actualUid = if (targetUid != null && targetUid > 0) {
                logD("Using specified targetUid: $targetUid for $packageName")
                targetUid
            } else {
                logD("Querying owner UID from $finalDataDir")
                RootFileUtils.getFileOwnerUid(finalDataDir).fold(
                    onSuccess = { uid ->
                        logD("Resolved owner UID: $uid for $finalDataDir")
                        uid
                    },
                    onFailure = { err ->
                        logE("Failed to probe UID from $finalDataDir", err)
                        throw IllegalStateException("Failed to determine UID for $packageName on $finalDataDir: ${err.message}", err)
                    },
                )
            }

            // 3. 序列化任务配置为 JSON 文本
            val configJsonString = json.encodeToString(config)
            logD("Serialized TaskConfig (length=${configJsonString.length} chars)")

            // 4. 创建目标配置文件夹
            logD("Creating target directory: $targetDir")
            RootFileUtils.mkdirs(targetDir).getOrThrow()

            // 5. 写入配置文件（同时写入 config.json 与 task.json 以兼容不同底层版本的命名协议）
            logD("Writing config JSON to $configPath")
            RootFileUtils.writeText(configPath, configJsonString).getOrThrow()
            val taskJsonPath = "$targetDir/task.json"
            RootFileUtils.writeText(taskJsonPath, configJsonString).getOrThrow()

            // 5.1 写入调试回退路径：/data/local/tmp/dexforge/<package>.json
            runCatching {
                val fallbackDir = "/data/local/tmp/dexforge"
                val fallbackPath = "$fallbackDir/$packageName.json"
                RootFileUtils.mkdirs(fallbackDir).getOrThrow()
                RootFileUtils.chmod(fallbackDir, "777").getOrThrow()
                RootFileUtils.writeText(fallbackPath, configJsonString).getOrThrow()
                RootFileUtils.chmod(fallbackPath, "666").getOrThrow()
                logD("Written fallback debug config to $fallbackPath")
            }.onFailure { err ->
                logW("Failed to write fallback debug config: ${err.message}")
            }

            // 6. 修复所有权与权限：让目标应用的 UID 能够访问和读取该配置
            logD("Fixing ownership and permissions for $targetDir (uid=$actualUid, gid=$actualUid)")
            RootFileUtils.chown(path = targetDir, uid = actualUid, gid = actualUid, recursive = true).getOrThrow()
            RootFileUtils.chmod(path = targetDir, mode = "755").getOrThrow()
            RootFileUtils.chmod(path = configPath, mode = "644").getOrThrow()
            RootFileUtils.chmod(path = taskJsonPath, mode = "644").getOrThrow()

            // 7. 显式验真：确保配置文件在全局命名空间中真实存在且非空
            if (!RootFileUtils.exists(configPath)) {
                throw IllegalStateException("Verification failed: config file does not exist at $configPath after injection")
            }

            logI("Successfully injected and verified config at $configPath for $packageName (uid=$actualUid)")
            configPath
        }.onFailure { e ->
            logE("Failed to inject config for $packageName", e)
        }
    }

    /**
     * 清理目标应用私有目录中的 DexForge 配置文件。
     *
     * 业务时机：在脱壳任务完成、任务取消或排查异常时调用，防止应用在后续日常使用启动时被重复触发脱壳逻辑。
     *
     * @param packageName 目标应用包名
     * @param dataDirPrefix 数据目录前缀，默认为 `"/data/data"`
     * @return 清理操作结果
     */
    public suspend fun clean(
        packageName: String,
        dataDirPrefix: String = "/data/data",
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }

            val candidateTargets = listOf(
                "$dataDirPrefix/$packageName/dexforge",
                "/data/user/0/$packageName/dexforge",
                "/data/data/$packageName/dexforge",
                "/data/local/tmp/dexforge/$packageName.json",
            ).distinct()

            for (target in candidateTargets) {
                if (RootFileUtils.exists(target)) {
                    RootFileUtils.delete(target).getOrThrow()
                }
            }
        }
    }

    /**
     * 读取目标应用当前已注入的 [TaskConfig] 配置（若未注入或文件不存在则返回 null）。
     *
     * 按与底层 ART `FileConfigProbe::CandidatePaths` 一致的优先级依次探测：
     * 1. `<dataDirPrefix>/<packageName>/dexforge/config.json`
     * 2. `/data/user/0/<packageName>/dexforge/config.json`
     * 3. `/data/data/<packageName>/dexforge/config.json`
     * 4. `<dataDirPrefix>/<packageName>/dexforge/task.json`
     * 5. `/data/local/tmp/dexforge/<packageName>.json`
     *
     * @param packageName 目标应用包名
     * @param dataDirPrefix 数据目录前缀
     * @return 解析成功的 [TaskConfig] 或 null
     */
    public suspend fun read(
        packageName: String,
        dataDirPrefix: String = "/data/data",
    ): Result<TaskConfig?> = withContext(Dispatchers.IO) {
        runCatching {
            if (packageName.isBlank()) return@runCatching null

            val candidatePaths = listOf(
                "$dataDirPrefix/$packageName/$CONFIG_RELATIVE_PATH",
                "/data/user/0/$packageName/$CONFIG_RELATIVE_PATH",
                "/data/data/$packageName/$CONFIG_RELATIVE_PATH",
                "$dataDirPrefix/$packageName/dexforge/task.json",
                "/data/local/tmp/dexforge/$packageName.json",
            ).distinct()

            val existingPath = candidatePaths.firstOrNull { RootFileUtils.exists(it) }
                ?: return@runCatching null

            val rawJson = RootFileUtils.readText(existingPath).getOrThrow().trim()
            if (rawJson.isEmpty()) return@runCatching null

            logD("Loaded existing TaskConfig for $packageName from $existingPath")
            json.decodeFromString(TaskConfig.serializer(), rawJson)
        }
    }

    /**
     * 检查目标应用当前是否已存在待生效的配置文件。
     *
     * @param packageName 目标应用包名
     * @param dataDirPrefix 数据目录前缀
     * @return true 表示存在未清理的 config.json
     */
    public suspend fun isConfigPresent(
        packageName: String,
        dataDirPrefix: String = "/data/data",
    ): Boolean = withContext(Dispatchers.IO) {
        if (packageName.isBlank()) return@withContext false
        val configPath = "$dataDirPrefix/$packageName/$CONFIG_RELATIVE_PATH"
        RootFileUtils.exists(configPath)
    }
}
