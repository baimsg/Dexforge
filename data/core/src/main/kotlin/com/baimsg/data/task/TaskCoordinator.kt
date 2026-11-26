package com.baimsg.data.task

import com.baimsg.android.policy.PolicyManager
import com.baimsg.android.process.ProcessController
import com.baimsg.android.root.RootAccess
import com.baimsg.android.root.RootFileUtils
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.common.ktx.log.logW
import com.baimsg.model.task.ManifestActiveStage
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.TaskConfig
import com.baimsg.model.task.TaskManifest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * 已注入到目标应用沙箱的待命/生效任务配置快照。
 */
public data class InjectedConfigRecord(
    public val packageName: String,
    public val configPath: String,
    public val config: TaskConfig,
    public val processPid: Int?,
    public val hasMatchingTaskDir: Boolean,
)

/**
 * 单个任务输出目录（`tasks/<task_id>`）的聚合摘要记录。
 */
public data class TaskRecordSummary(
    public val taskId: String,
    public val packageName: String,
    public val taskDir: String,
    public val manifest: TaskManifest?,
    public val hasCheckpoint: Boolean,
    public val processPid: Int?,
    public val hasActiveConfig: Boolean,
    public val exportedDexCount: Int,
    public val exportDir: String,
    public val updatedAtMs: Long,
) {
    public val status: ManifestStatus
        get() = manifest?.statusEnum ?: ManifestStatus.UNKNOWN

    public val activeStage: ManifestActiveStage
        get() = manifest?.activeStageEnum ?: ManifestActiveStage.UNKNOWN

    public val isTerminal: Boolean
        get() = status == ManifestStatus.COMPLETED ||
            status == ManifestStatus.FAILED ||
            activeStage == ManifestActiveStage.DONE

    public val isRunning: Boolean
        get() = !isTerminal && processPid != null && status == ManifestStatus.RUNNING

    public val isPausedOrResumable: Boolean
        get() = !isTerminal && (status == ManifestStatus.PAUSED || (processPid == null && manifest != null))
}

/**
 * 任务中心全量扫描快照（包含已注入配置列表与历史/运行中任务记录列表）。
 */
public data class TaskCenterOverview(
    public val injectedConfigs: List<InjectedConfigRecord> = emptyList(),
    public val taskRecords: List<TaskRecordSummary> = emptyList(),
)

/**
 * DexForge 任务编排与生命周期总协调器（Task Coordinator）。
 *
 * ## 架构定位与业务职责
 * 本协调器作为 DexForge 核心业务层（Core Domain）的统一对外门面（Facade），
 * 负责打通应用层、底层系统特权管道与 AOSP ART 文件协议之间的完整闭环：
 * 1. **权限前置核验**：确保设备具备完整的 Root 执行能力；
 * 2. **编译策略协调**：自动联动 [PolicyManager] 确保目标应用豁免 AOT 预编译（no-dexopt）；
 * 3. **安全配置注入**：联动 [TaskConfigInjector] 向目标应用私有目录写入符合 Protocol V1 规范的 `task.json` 并修复 UID 访问权；
 * 4. **冷启动触发执行**：通过 [ProcessController] 强杀旧进程并拉起入口组件，使 ART 触发 `OnAppBind` 钩子进入脱壳逻辑；
 * 5. **实时协议追踪**：挂载 [TaskObserver]，向表现层（Circuit Presenter）或 MCP Server 暴露统一的响应式执行流 [Flow]；
 * 6. **产物归档与导出**：任务完成后自动提取 `artifacts/` 中的 DEX 产物并导出至指定公共目录。
 */
@Inject
@SingleIn(AppScope::class)
public class TaskCoordinator(
    private val injector: TaskConfigInjector,
    private val observer: TaskObserver,
) {
    private val lenientJson: Json = Json {
        encodeDefaults = true
        isLenient = true
        ignoreUnknownKeys = true
    }

    /**
     * 读取目标应用私有目录中当前已保存的任务配置（若不存在则返回 null）。
     *
     * @param packageName 目标应用包名
     * @return 已存在的 [TaskConfig] 或 null
     */
    public suspend fun readConfig(
        packageName: String,
    ): Result<TaskConfig?> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                return@runCatching null
            }
            injector.read(packageName = packageName).getOrThrow()
        }
    }

    /**
     * 仅保存并将 [TaskConfig] 注入到目标应用私有目录（不强杀或冷启动目标应用）。
     *
     * @param packageName 目标应用包名
     * @param config 符合 DexForge Protocol V1 规范的任务配置
     * @param autoEnableNoDexopt 是否同步确保目标应用在 `no-dexopt` 白名单中
     * @param targetUid 目标应用 UID
     * @return 注入成功的配置文件绝对路径
     */
    public suspend fun saveConfig(
        packageName: String,
        config: TaskConfig,
        autoEnableNoDexopt: Boolean = false,
        targetUid: Int? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            require(config.task.id.isNotBlank()) { "Task ID cannot be blank" }

            if (!RootAccess.isGranted()) {
                val granted = RootAccess.request()
                if (!granted) {
                    throw SecurityException("Root access is required to save DexForge task config")
                }
            }

            if (autoEnableNoDexopt) {
                runCatching {
                    if (!PolicyManager.isNoDexoptEnabled(packageName)) {
                        PolicyManager.enableNoDexopt(packageName).getOrThrow()
                    }
                    PolicyManager.resetCompilerFilterToVerify(packageName)
                }.onFailure { err ->
                    logW("Failed to configure no-dexopt policy during saveConfig: ${err.message}")
                }
            }

            injector.inject(
                packageName = packageName,
                config = config,
                targetUid = targetUid,
            ).getOrThrow()
        }
    }

    /**
     * 清除目标应用私有目录与回退路径中已注入的脱壳任务配置。
     *
     * @param packageName 目标应用包名
     */
    public suspend fun cleanConfig(
        packageName: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                throw SecurityException("Root access is required to clean DexForge task config")
            }
            injector.clean(packageName = packageName).getOrThrow()
        }
    }

    /**
     * 一键式创建并启动脱壳/恢复任务，并返回实时监听流。
     *
     * @param packageName 目标应用的完整包名
     * @param config 符合 DexForge Protocol V1 规范的不可变任务配置
     * @param targetActivity 可选的入口 Activity 类名；若不指定则通过系统 Launcher 模拟点击启动
     * @param autoEnableNoDexopt 是否自动将目标应用加入 `no-dexopt` 白名单，默认为 true
     * @param targetUid 目标应用的用户 UID；若未指定则由注入器自动探测
     * @return 成功则返回持续发射 [TaskExecutionSnapshot] 快照的冷流，失败则返回异常
     */
    public suspend fun startTask(
        packageName: String,
        config: TaskConfig,
        targetActivity: String? = null,
        autoEnableNoDexopt: Boolean = true,
        targetUid: Int? = null,
    ): Result<Flow<TaskExecutionSnapshot>> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            require(config.task.id.isNotBlank()) { "Task ID cannot be blank" }

            logI("Starting task coordinator workflow: pkg=$packageName, taskId=${config.task.id}, uid=$targetUid")

            // 1. 检查并确保拥有 Root 权限
            logI("[Step 1/6] Checking Root access...")
            if (!RootAccess.isGranted()) {
                val granted = RootAccess.request()
                if (!granted) {
                    logE("Root access not granted for DexForge")
                    throw SecurityException("Root access is required to run DexForge tasks")
                }
            }
            logD("[Step 1/6] Root access confirmed")

            // 2. 检查并按需配置 no-dexopt 免编译策略
            if (autoEnableNoDexopt) {
                logI("[Step 2/6] Configuring no-dexopt policy for $packageName...")
                runCatching {
                    if (!PolicyManager.isNoDexoptEnabled(packageName)) {
                        PolicyManager.enableNoDexopt(packageName).getOrThrow()
                        logD("[Step 2/6] Added $packageName to no-dexopt list")
                    } else {
                        logD("[Step 2/6] Package $packageName already in no-dexopt list")
                    }
                    PolicyManager.resetCompilerFilterToVerify(packageName)
                }.onFailure { err ->
                    logW("[Step 2/6] Failed to configure no-dexopt policy (proceeding anyway): ${err.message}")
                }
            } else {
                logD("[Step 2/6] autoEnableNoDexopt is disabled")
            }

            // 3. 强杀目标应用旧进程，保证内存环境纯净
            logI("[Step 3/6] Force-stopping $packageName...")
            ProcessController.forceStop(packageName).getOrThrow()
            logD("[Step 3/6] Force-stop completed for $packageName")

            // 4. 将 task.json 配置注入到目标应用私有沙箱目录中，并修复 UID 属组
            logI("[Step 4/6] Injecting task config for $packageName (targetUid=$targetUid)...")
            val injectedPath = injector.inject(
                packageName = packageName,
                config = config,
                targetUid = targetUid,
            ).getOrThrow()
            logD("[Step 4/6] Config injected to $injectedPath")

            // 任务输出目录由 ART 运行时自行创建，这里只推导路径供观察器使用
            val taskDir = DexforgePaths.taskDir(config.output.root, config.task.id)

            // 5. 显式冷启动目标应用，触发 VMRuntime.OnAppBind
            logI("[Step 5/6] Launching $packageName (activity=$targetActivity)...")
            ProcessController.launch(packageName = packageName, mainActivityClass = targetActivity).getOrThrow()
            logD("[Step 5/6] $packageName launched")

            // 6. 挂载异步任务观察流
            logI("[Step 6/6] Launching task observer on $taskDir...")
            observer.observe(taskDir = taskDir, targetPackage = packageName)
        }.onFailure { e ->
            logE("TaskCoordinator startTask failed for $packageName (taskId=${config.task.id})", e)
        }
    }

    /**
     * 按 task_id 查找任务输出目录。
     *
     * 任务输出位于应用私有目录 `/data/data/<pkg>/dexforge-output/tasks/<task_id>`，
     * 调用方通常只知道 task_id，因此用 Root 通配查找；找不到时回退旧的 tmp 目录。
     *
     * @param taskId 任务 ID
     * @return 任务目录的绝对路径
     */
    public suspend fun resolveTaskDir(taskId: String): String = withContext(Dispatchers.IO) {
        RootFileUtils.listFiles(DexforgePaths.taskDirGlob(taskId))
            .getOrDefault(emptyList())
            .firstOrNull()
            ?: DexforgePaths.legacyTaskDir(taskId)
    }

    /**
     * 重新拉起目标应用进程以从 `checkpoint.json` 续跑已暂停或进程意外中断的任务。
     *
     * @param packageName 目标应用包名
     * @param targetActivity 可选入口 Activity
     * @return 操作结果
     */
    public suspend fun resumeTask(
        packageName: String,
        targetActivity: String? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                throw SecurityException("Root access is required to resume DexForge task")
            }

            // 1. 强杀可能残留的挂起进程
            ProcessController.forceStop(packageName).getOrThrow()

            // 2. 冷启动目标应用，触发 ART 钩子读取现有 config.json 与 checkpoint.json 续跑
            ProcessController.launch(packageName = packageName, mainActivityClass = targetActivity).getOrThrow()
        }
    }

    /**
     * 强行终止正在运行中的脱壳任务并清理现场。
     *
     * 步骤：
     * 1. 杀死目标应用进程；
     * 2. 清除应用私有目录中的 `config.json`，避免应用恢复日常使用时被二次劫持。
     *
     * @param packageName 目标应用包名
     * @return 操作结果
     */
    public suspend fun stopTask(packageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(packageName.isNotBlank()) { "PackageName cannot be blank" }

            // 1. 强杀目标应用
            ProcessController.forceStop(packageName).getOrThrow()

            // 2. 清理配置文件
            injector.clean(packageName).getOrThrow()
        }
    }

    /**
     * 导出指定任务已生成的 DEX 产物至目标目录。
     *
     * 将任务目录 `<taskDir>/artifacts/dex/` 或 `<taskDir>/artifacts/patched/` 下的所有 `.dex` 文件
     * 复制到目标导出路径（例如 `/sdcard/Download/Dexforge/<task_id>/`）。
     *
     * @param taskDir 任务输出的绝对根目录
     * @param destinationDir 导出的目标目录
     * @return 导出的文件路径列表
     */
    public suspend fun exportArtifacts(
        taskDir: String,
        destinationDir: String,
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            require(taskDir.isNotBlank()) { "TaskDir cannot be blank" }
            require(destinationDir.isNotBlank()) { "DestinationDir cannot be blank" }

            RootFileUtils.mkdirs(destinationDir).getOrThrow()

            val candidates = listOf(
                "$taskDir/artifacts/patched", // 优先查找 Restore 还原产物
                "$taskDir/artifacts/dex",     // 其次查找 Discover 原始产物
            )

            for (candidateDir in candidates) {
                if (RootFileUtils.exists(candidateDir)) {
                    RootFileUtils.copy("$candidateDir/*.dex", destinationDir)
                }
            }

            // 查询目标目录中已复制出来的所有 DEX 绝对路径
            RootFileUtils.listFiles("$destinationDir/*.dex").getOrDefault(emptyList())
        }
    }

    /**
     * 扫描全设备当前已注入的任务配置与所有已生成的任务目录（供任务中心统一展示与调度）。
     */
    public suspend fun scanTaskCenterOverview(): Result<TaskCenterOverview> = withContext(Dispatchers.IO) {
        runCatching {
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                return@runCatching TaskCenterOverview()
            }

            // 1. 扫描所有已注入的 config.json（包含应用沙箱与回退目录）
            val configPaths = RootFileUtils.listFiles(
                "${DexforgePaths.INJECTED_CONFIG_GLOB} /data/local/tmp/dexforge/*.json",
            ).getOrDefault(emptyList())

            val parsedConfigsByPkg = linkedMapOf<String, Pair<String, TaskConfig>>()
            for (path in configPaths) {
                val pkg = extractPackageFromConfigPath(path) ?: continue
                if (pkg in parsedConfigsByPkg) continue
                val content = RootFileUtils.readText(path).getOrNull()?.takeIf { it.isNotBlank() } ?: continue
                val parsed = runCatching { lenientJson.decodeFromString<TaskConfig>(content) }.getOrNull() ?: continue
                parsedConfigsByPkg[pkg] = path to parsed
            }

            // 2. 扫描所有任务输出目录
            val taskDirPaths = RootFileUtils.listFiles(
                "${DexforgePaths.ALL_TASK_DIRS_GLOB} /data/local/tmp/dexforge-output/tasks/task_*",
            ).getOrDefault(emptyList()).distinct()

            // 3. 收集涉及的所有包名并一次性缓存进程 PID
            val allPackages = mutableSetOf<String>()
            allPackages.addAll(parsedConfigsByPkg.keys)
            val taskMetaList = mutableListOf<Triple<String, String, String>>() // (taskDir, pkg, taskId)
            for (taskDir in taskDirPaths) {
                val taskId = taskDir.substringAfterLast('/').takeIf { it.startsWith("task_") } ?: continue
                val pkg = extractPackageFromTaskDir(taskDir) ?: continue
                allPackages.add(pkg)
                taskMetaList.add(Triple(taskDir, pkg, taskId))
            }

            val pidByPackage = allPackages.associateWith { pkg ->
                if (pkg.isNotBlank()) ProcessController.getPid(pkg).getOrNull() else null
            }

            val existingTaskKeys = taskMetaList.map { (_, pkg, taskId) -> "$pkg::$taskId" }.toSet()

            // 4. 构建每个任务输出目录的摘要记录
            val taskRecords = taskMetaList.map { (taskDir, pkg, taskId) ->
                val manifestContent = RootFileUtils.readText("$taskDir/manifest.json")
                    .getOrNull()
                    ?.takeIf { it.isNotBlank() }
                val manifest = manifestContent?.let { raw ->
                    runCatching { lenientJson.decodeFromString<TaskManifest>(raw) }.getOrNull()
                }
                val hasCheckpoint = RootFileUtils.exists("$taskDir/checkpoint.json")
                val exportDir = DexforgePaths.exportDir(taskId)
                val exportedDexCount = RootFileUtils.listFiles("$exportDir/*.dex")
                    .getOrDefault(emptyList())
                    .size

                val fallbackTimestamp = taskId.removePrefix("task_").toLongOrNull() ?: 0L
                val updatedAtMs = manifest?.updatedAtMs?.takeIf { it > 0L } ?: fallbackTimestamp

                TaskRecordSummary(
                    taskId = taskId,
                    packageName = pkg,
                    taskDir = taskDir,
                    manifest = manifest,
                    hasCheckpoint = hasCheckpoint,
                    processPid = pidByPackage[pkg],
                    hasActiveConfig = pkg in parsedConfigsByPkg,
                    exportedDexCount = exportedDexCount,
                    exportDir = exportDir,
                    updatedAtMs = updatedAtMs,
                )
            }.sortedWith(
                compareByDescending<TaskRecordSummary> { it.isRunning }
                    .thenByDescending { it.isPausedOrResumable }
                    .thenByDescending { it.updatedAtMs },
            )

            // 5. 构建已注入配置列表
            val injectedConfigs = parsedConfigsByPkg.map { (pkg, pair) ->
                val (configPath, config) = pair
                InjectedConfigRecord(
                    packageName = pkg,
                    configPath = configPath,
                    config = config,
                    processPid = pidByPackage[pkg],
                    hasMatchingTaskDir = "$pkg::${config.task.id}" in existingTaskKeys,
                )
            }

            TaskCenterOverview(
                injectedConfigs = injectedConfigs,
                taskRecords = taskRecords,
            )
        }
    }

    /**
     * 删除指定的单个历史任务输出目录。
     */
    public suspend fun deleteTaskRecord(taskDir: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(taskDir.isNotBlank()) { "TaskDir cannot be blank" }
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                throw SecurityException("Root access is required to delete task record")
            }
            RootFileUtils.delete(taskDir).getOrThrow()
        }
    }

    /**
     * 通过 Root `appops` 确保宿主应用拥有 `SYSTEM_ALERT_WINDOW` 悬浮窗权限，无需用户手动跳转系统设置。
     *
     * @param hostPackageName 宿主应用包名
     */
    public suspend fun ensureOverlayPermission(hostPackageName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(hostPackageName.isNotBlank()) { "HostPackageName cannot be blank" }
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                throw SecurityException("Root access is required to auto-grant overlay permission")
            }
            PolicyManager.grantOverlayPermission(hostPackageName).getOrThrow()
        }
    }

    /**
     * 批量删除给定的历史任务目录列表。
     */
    public suspend fun deleteTaskRecords(taskDirs: List<String>): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val validDirs = taskDirs.filter { it.isNotBlank() }
            if (validDirs.isEmpty()) return@runCatching 0
            if (!RootAccess.isGranted() && !RootAccess.request()) {
                throw SecurityException("Root access is required to delete task records")
            }
            RootFileUtils.deleteGlob(*validDirs.map { "'$it'" }.toTypedArray()).getOrThrow()
            validDirs.size
        }
    }

    private fun extractPackageFromConfigPath(path: String): String? {
        if (path.startsWith("/data/data/")) {
            return path.removePrefix("/data/data/").substringBefore('/').takeIf { it.isNotBlank() }
        }
        if (path.startsWith("/data/user/0/")) {
            return path.removePrefix("/data/user/0/").substringBefore('/').takeIf { it.isNotBlank() }
        }
        if (path.startsWith("/data/local/tmp/dexforge/") && path.endsWith(".json")) {
            return path.removePrefix("/data/local/tmp/dexforge/").removeSuffix(".json").takeIf { it.isNotBlank() }
        }
        return null
    }

    private fun extractPackageFromTaskDir(taskDir: String): String? {
        if (taskDir.startsWith("/data/data/")) {
            return taskDir.removePrefix("/data/data/").substringBefore('/').takeIf { it.isNotBlank() }
        }
        if (taskDir.startsWith("/data/user/0/")) {
            return taskDir.removePrefix("/data/user/0/").substringBefore('/').takeIf { it.isNotBlank() }
        }
        return null
    }
}
