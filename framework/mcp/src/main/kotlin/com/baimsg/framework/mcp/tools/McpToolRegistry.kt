package com.baimsg.framework.mcp.tools

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.Build
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.android.policy.PolicyManager
import com.baimsg.android.process.ProcessController
import com.baimsg.android.root.RootAccess
import com.baimsg.android.root.RootFileUtils
import com.baimsg.data.task.DexforgePaths
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.framework.mcp.model.CallToolResult
import com.baimsg.framework.mcp.model.McpTool
import com.baimsg.framework.mcp.model.ToolContent
import com.baimsg.model.task.DiscoverConfig
import com.baimsg.model.task.RestoreConfig
import com.baimsg.model.task.RestoreExecution
import com.baimsg.model.task.RestoreProtection
import com.baimsg.model.task.RestoreSelection
import com.baimsg.model.task.TaskConfig
import com.baimsg.model.task.TaskIdentity
import com.baimsg.model.task.TaskOutput
import com.baimsg.model.task.TaskTarget
import com.baimsg.model.task.TaskManifest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

/**
 * MCP Tool 工具能力注册表与动态调用调度引擎（MCP Tool Registry）。
 *
 * ## 业务职责与协议契约
 * 遵循 Model Context Protocol 标准规范，对外暴露 6 个标准脱壳与逆向工具接口，
 * 使 PC 端 AI Agent（Cursor / Claude Desktop / Antigravity）能够通过自然语言驱动设备执行完整逆向分析闭环：
 * 1. `get_engine_status`: 探查底层 ART 脱壳引擎、Root 提权及本地目录就绪状态；
 * 2. `list_installed_apps`: 动态检索设备上的已安装应用清单（支持包名/应用名检索与系统包过滤）；
 * 3. `apply_policy`: 管理目标应用的 `no-dexopt` 免 AOT 编译策略白名单；
 * 4. `start_task`: 构造标准 `task.json` 协议并冷启动目标应用触发脱壳流程；
 * 5. `get_task_status`: 轮询任务实时状态快照（manifest）与当前恢复进度游标；
 * 6. `export_artifacts`: 校验并将还原生成的 DEX 产物导出至指定外部公共存储目录。
 */
@Inject
@SingleIn(AppScope::class)
public class McpToolRegistry(
    private val application: Application,
    private val coordinator: TaskCoordinator,
) {

    private val json: Json = Json {
        encodeDefaults = true
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    /**
     * 获取当前注册的所有 MCP 工具定义列表。
     */
    public fun listTools(): List<McpTool> = listOf(
        McpTool(
            name = "get_engine_status",
            description = "获取设备端 DexForge ART 运行时环境、Root 提权状态与工作目录就绪情况",
            inputSchema = buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {}
            },
        ),
        McpTool(
            name = "list_installed_apps",
            description = "检索设备已安装的应用列表，支持按关键字过滤及区分系统应用",
            inputSchema = buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    putJsonObject("keyword") {
                        put("type", "string")
                        put("description", "可选的应用名称或包名模糊搜索关键字")
                    }
                    putJsonObject("is_system") {
                        put("type", "boolean")
                        put("description", "是否仅检索系统应用；为 false 则仅检索第三方应用，缺省为全量检索")
                    }
                }
            },
        ),
        McpTool(
            name = "apply_policy",
            description = "配置目标应用的 no-dexopt 免编译策略（写入 /data/misc/installd/dexforge-no-dexopt.list），防止 AOT 预编译破坏运行时钩子",
            inputSchema = buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    putJsonObject("package_name") {
                        put("type", "string")
                        put("description", "目标应用的完整包名，例如 com.example.target")
                    }
                    putJsonObject("enable_no_dexopt") {
                        put("type", "boolean")
                        put("description", "true 表示开启免预编译白名单，false 表示移除")
                    }
                }
                putJsonArray("required") {
                    add("package_name")
                    add("enable_no_dexopt")
                }
            },
        ),
        McpTool(
            name = "start_task",
            description = "构造规范 task.json 注入到目标应用私有目录，冷启动目标应用进程触发 DexForge 脱壳与代码还原",
            inputSchema = buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    putJsonObject("package_name") {
                        put("type", "string")
                        put("description", "目标应用完整包名")
                    }
                    putJsonObject("stages") {
                        put("type", "string")
                        put("description", "脱壳阶段模式：'discover'（仅内存扫描转储）或 'restore'（指令级抽取与还原），缺省为 'discover'")
                    }
                    putJsonObject("max_runtime_ms") {
                        put("type", "integer")
                        put("description", "任务最大运行超时预算（毫秒），缺省为 180000ms（3分钟）")
                    }
                    putJsonObject("auto_no_dexopt") {
                        put("type", "boolean")
                        put("description", "是否自动开启 no-dexopt 免编译策略，缺省为 true")
                    }
                }
                putJsonArray("required") {
                    add("package_name")
                }
            },
        ),
        McpTool(
            name = "get_task_status",
            description = "读取目标任务的最新权威状态快照（manifest.json）、恢复进度游标（checkpoint.json）以及目标进程存活状态",
            inputSchema = buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    putJsonObject("task_id") {
                        put("type", "string")
                        put("description", "任务唯一标识符（例如 task_1710668000）")
                    }
                    putJsonObject("package_name") {
                        put("type", "string")
                        put("description", "可选的目标应用包名，用于探测进程 PID 存活状态")
                    }
                }
                putJsonArray("required") {
                    add("task_id")
                }
            },
        ),
        McpTool(
            name = "export_artifacts",
            description = "校验并将指定任务恢复生成的 DEX 产物（artifacts/patched/*.dex 或 artifacts/dex/*.dex）导出至公共存储目录",
            inputSchema = buildJsonObject {
                put("type", "object")
                putJsonObject("properties") {
                    putJsonObject("task_id") {
                        put("type", "string")
                        put("description", "任务唯一标识符")
                    }
                    putJsonObject("destination_dir") {
                        put("type", "string")
                        put("description", "导出目标绝对路径，缺省为 /sdcard/Download/Dexforge/<task_id>")
                    }
                }
                putJsonArray("required") {
                    add("task_id")
                }
            },
        ),
    )

    /**
     * 调度执行指定的 MCP 工具。
     *
     * @param name 工具名称
     * @param arguments 调用实参 JSON 字典
     * @return 包含文本结果与错误状态的 [CallToolResult]
     */
    public suspend fun callTool(name: String, arguments: JsonObject?): CallToolResult = withContext(Dispatchers.IO) {
        val args = arguments ?: JsonObject(emptyMap())
        try {
            val responseText = when (name) {
                "get_engine_status" -> executeGetEngineStatus()
                "list_installed_apps" -> executeListInstalledApps(args)
                "apply_policy" -> executeApplyPolicy(args)
                "start_task" -> executeStartTask(args)
                "get_task_status" -> executeGetTaskStatus(args)
                "export_artifacts" -> executeExportArtifacts(args)
                else -> throw IllegalArgumentException("Unknown tool name: $name")
            }
            CallToolResult(
                content = listOf(ToolContent(text = responseText)),
                isError = false,
            )
        } catch (t: Throwable) {
            CallToolResult(
                content = listOf(ToolContent(text = "Error executing tool '$name': ${t.message ?: t.toString()}")),
                isError = true,
            )
        }
    }

    private suspend fun executeGetEngineStatus(): String {
        val rootGranted = RootAccess.isGranted()
        val tmpAccessible = RootFileUtils.exists("/data/local/tmp")
        val noDexoptFileExists = RootFileUtils.exists(PolicyManager.POLICY_PATH)
        val dexforgeOutputDir = RootFileUtils.exists("/data/local/tmp/dexforge-output")

        val result = buildJsonObject {
            put("engine_name", "DexForge ART Runtime")
            put("android_version", Build.VERSION.RELEASE)
            put("sdk_int", Build.VERSION.SDK_INT)
            put("device_model", Build.MODEL)
            put("root_access_granted", rootGranted)
            put("tmp_dir_accessible", tmpAccessible)
            put("no_dexopt_policy_ready", noDexoptFileExists)
            put("output_root_exists", dexforgeOutputDir)
            put("status", if (rootGranted && tmpAccessible) "ready" else "degraded")
        }
        return json.encodeToString(JsonObject.serializer(), result)
    }

    private suspend fun executeListInstalledApps(args: JsonObject): String {
        val keyword = args["keyword"]?.jsonPrimitive?.content?.trim()
        val isSystemFilter = args["is_system"]?.jsonPrimitive?.booleanOrNull

        val packages = PackageManagerCompat.getInstalledPackages(0, 0)
        val pm = application.packageManager

        val filtered = packages.filter { pkgInfo ->
            val isSystem = (pkgInfo.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM != 0
            if (isSystemFilter != null && isSystem != isSystemFilter) {
                return@filter false
            }
            if (!keyword.isNullOrBlank()) {
                val label = pkgInfo.applicationInfo?.loadLabel(pm)?.toString() ?: ""
                pkgInfo.packageName.contains(keyword, ignoreCase = true) ||
                    label.contains(keyword, ignoreCase = true)
            } else {
                true
            }
        }.take(100) // 保护输出大小

        val appsJson = buildJsonArray {
            for (pkg in filtered) {
                add(
                    buildJsonObject {
                        put("package_name", pkg.packageName)
                        put("label", pkg.applicationInfo?.loadLabel(pm)?.toString() ?: pkg.packageName)
                        put("uid", pkg.applicationInfo?.uid ?: -1)
                        put("version_name", pkg.versionName ?: "")
                        put("version_code", pkg.versionCode)
                        put("is_system", (pkg.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM != 0)
                    },
                )
            }
        }

        val result = buildJsonObject {
            put("total_matched", filtered.size)
            put("apps", appsJson)
        }
        return json.encodeToString(JsonObject.serializer(), result)
    }

    private suspend fun executeApplyPolicy(args: JsonObject): String {
        val packageName = requireNotNull(args["package_name"]?.jsonPrimitive?.content) {
            "Missing required argument 'package_name'"
        }
        val enable = requireNotNull(args["enable_no_dexopt"]?.jsonPrimitive?.booleanOrNull) {
            "Missing required argument 'enable_no_dexopt'"
        }

        val operationResult = if (enable) {
            PolicyManager.enableNoDexopt(packageName)
        } else {
            PolicyManager.disableNoDexopt(packageName)
        }

        operationResult.getOrThrow()

        val isNowEnabled = PolicyManager.isNoDexoptEnabled(packageName)
        val result = buildJsonObject {
            put("package_name", packageName)
            put("no_dexopt_enabled", isNowEnabled)
            put("message", if (isNowEnabled) "Package successfully added to no-dexopt whitelist" else "Package removed from no-dexopt whitelist")
        }
        return json.encodeToString(JsonObject.serializer(), result)
    }

    private suspend fun executeStartTask(args: JsonObject): String {
        val packageName = requireNotNull(args["package_name"]?.jsonPrimitive?.content) {
            "Missing required argument 'package_name'"
        }
        val stageStr = args["stages"]?.jsonPrimitive?.content ?: TaskConfig.STAGE_DISCOVER
        val maxRuntimeMs = args["max_runtime_ms"]?.jsonPrimitive?.longOrNull ?: 180000L
        val autoNoDexopt = args["auto_no_dexopt"]?.jsonPrimitive?.booleanOrNull ?: true

        val taskId = "mcp_task_${System.currentTimeMillis()}"
        val taskConfig = TaskConfig(
            schemaVersion = 1,
            task = TaskIdentity(id = taskId, skipIfCompleted = false),
            target = TaskTarget(process = packageName),
            output = TaskOutput(root = DexforgePaths.outputRoot(packageName)),
            stages = stageStr,
            discover = DiscoverConfig(maxRuntimeMs = maxRuntimeMs.toInt()),
            restore = if (stageStr == TaskConfig.STAGE_RESTORE) {
                RestoreConfig(
                    selection = RestoreSelection(candidateMode = RestoreSelection.MODE_DECLARED_ALL),
                    execution = RestoreExecution(maxRuntimeMs = maxRuntimeMs.toInt()),
                    protection = RestoreProtection(),
                )
            } else {
                null
            },
        )

        coordinator.startTask(
            packageName = packageName,
            config = taskConfig,
            autoEnableNoDexopt = autoNoDexopt,
        ).getOrThrow()

        val taskDir = "${taskConfig.output.root}/tasks/$taskId"
        val result = buildJsonObject {
            put("task_id", taskId)
            put("package_name", packageName)
            put("stages", stageStr)
            put("task_dir", taskDir)
            put("status", "started")
            put("message", "Task successfully injected and target app cold-started. VMRuntime.OnAppBind triggered.")
        }
        return json.encodeToString(JsonObject.serializer(), result)
    }

    private suspend fun executeGetTaskStatus(args: JsonObject): String {
        val taskId = requireNotNull(args["task_id"]?.jsonPrimitive?.content) {
            "Missing required argument 'task_id'"
        }
        val packageName = args["package_name"]?.jsonPrimitive?.content

        val taskDir = coordinator.resolveTaskDir(taskId)
        val manifestPath = "$taskDir/manifest.json"
        val checkpointPath = "$taskDir/checkpoint.json"

        if (!RootFileUtils.exists(manifestPath)) {
            val result = buildJsonObject {
                put("task_id", taskId)
                put("status", "waiting_for_manifest")
                put("message", "manifest.json has not been created yet by ART runtime")
            }
            return json.encodeToString(JsonObject.serializer(), result)
        }

        val manifestContent = RootFileUtils.readText(manifestPath).getOrThrow()
        val manifest = json.decodeFromString(TaskManifest.serializer(), manifestContent)

        val pid = if (!packageName.isNullOrBlank()) {
            ProcessController.getPid(packageName).getOrNull()
        } else {
            null
        }

        val checkpointExists = RootFileUtils.exists(checkpointPath)

        val result = buildJsonObject {
            put("task_id", taskId)
            put("status", manifest.status)
            put("active_stage", manifest.activeStage)
            put("outcome", manifest.outcome)
            put("revision", manifest.revision)
            pid?.let { put("target_process_pid", it) } ?: put("target_process_pid", null as Int?)
            put("target_process_alive", pid != null)
            put("dex_count", manifest.dexes.size)
            put("checkpoint_active", checkpointExists)
            put("updated_at_ms", manifest.updatedAtMs)
        }
        return json.encodeToString(JsonObject.serializer(), result)
    }

    private suspend fun executeExportArtifacts(args: JsonObject): String {
        val taskId = requireNotNull(args["task_id"]?.jsonPrimitive?.content) {
            "Missing required argument 'task_id'"
        }
        val taskDir = coordinator.resolveTaskDir(taskId)
        val destDir = args["destination_dir"]?.jsonPrimitive?.content
            ?: DexforgePaths.exportDir(taskId)

        val exportedFiles = coordinator.exportArtifacts(taskDir, destDir).getOrThrow()

        val filesJson = buildJsonArray {
            for (f in exportedFiles) {
                add(f)
            }
        }

        val result = buildJsonObject {
            put("task_id", taskId)
            put("destination_dir", destDir)
            put("exported_file_count", exportedFiles.size)
            put("files", filesJson)
        }
        return json.encodeToString(JsonObject.serializer(), result)
    }
}
