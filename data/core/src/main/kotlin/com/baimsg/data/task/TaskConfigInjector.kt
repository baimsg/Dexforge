package com.baimsg.data.task

import com.baimsg.android.root.RootFileUtils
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

            val appDataDir = "$dataDirPrefix/$packageName"
            val targetDir = "$appDataDir/dexforge"
            val configPath = "$targetDir/config.json"

            // 1. 确认目标应用数据目录存在
            if (!RootFileUtils.exists(appDataDir)) {
                throw IllegalStateException("Target app data directory does not exist: $appDataDir")
            }

            // 2. 解析目标应用的实际 UID
            val actualUid = targetUid ?: RootFileUtils.getFileOwnerUid(appDataDir).getOrThrow()

            // 3. 序列化任务配置为 JSON 文本
            val configJsonString = json.encodeToString(config)

            // 4. 创建目标配置文件夹
            RootFileUtils.mkdirs(targetDir).getOrThrow()

            // 5. 写入配置文件
            RootFileUtils.writeText(configPath, configJsonString).getOrThrow()

            // 6. 修复所有权与权限：让目标应用的 UID 能够访问和读取该配置
            RootFileUtils.chown(path = targetDir, uid = actualUid, gid = actualUid, recursive = true).getOrThrow()
            RootFileUtils.chmod(path = targetDir, mode = "755").getOrThrow()
            RootFileUtils.chmod(path = configPath, mode = "644").getOrThrow()

            configPath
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

            val targetDir = "$dataDirPrefix/$packageName/dexforge"
            if (RootFileUtils.exists(targetDir)) {
                RootFileUtils.delete(targetDir).getOrThrow()
            }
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
