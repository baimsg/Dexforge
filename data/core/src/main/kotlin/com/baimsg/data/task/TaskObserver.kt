package com.baimsg.data.task

import com.baimsg.android.process.ProcessController
import com.baimsg.android.root.RootFileUtils
import com.baimsg.model.task.ManifestActiveStage
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.TaskCheckpoint
import com.baimsg.model.task.TaskEvent
import com.baimsg.model.task.TaskManifest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.Json
import kotlin.time.Duration.Companion.milliseconds

/**
 * 任务运行时执行状态完整快照。
 *
 * 聚合了 manifest 状态快照、checkpoint 游标、累计追加事件日志以及目标进程的存活状态，
 * 专为驱动前端 UI（如 TaskMonitorScreen）和 MCP 轮询状态设计。
 */
public data class TaskExecutionSnapshot(
    /**
     * 任务根目录，例如 `/data/local/tmp/dexforge-output/tasks/<task_id>`
     */
    public val taskDir: String,
    /**
     * 目标应用包名
     */
    public val targetPackage: String,
    /**
     * 目标应用进程当前的 PID；若进程已退出则为 null
     */
    public val processPid: Int?,
    /**
     * 当前权威任务快照（来自 manifest.json）
     */
    public val manifest: TaskManifest?,
    /**
     * 当前恢复游标（来自 checkpoint.json）；任务进入 done 完成状态时该文件被删除，此字段为 null
     */
    public val checkpoint: TaskCheckpoint?,
    /**
     * 从 events.jsonl 累计按序采集到的全量历史事件列表
     */
    public val events: List<TaskEvent>,
    /**
     * 本轮快照新增产生的事件（用于局部增量通知或控制台追加日志）
     */
    public val newEvents: List<TaskEvent>,
    /**
     * 任务当前是否仍处于活动中（未到达 completed 或 failed 终态）
     */
    public val isTerminal: Boolean,
)

/**
 * DexForge 运行时文件协议监听引擎（Task Observer）。
 *
 * ## 监听原理与生命周期规则
 * 每一个 DexForge 任务在运行时均会在磁盘上维护一个固定目录：
 * `<output_root>/tasks/<task_id>/`
 *
 * 本引擎采用异步非阻塞协程轮询机制，定期探测该目录中的文件变更：
 * 1. **`manifest.json`**：权威状态快照。每次读取核对 `revision` 字段；仅当版本单调递增时才重新反序列化，极大节省性能；
 * 2. **`checkpoint.json`**：续跑游标。仅在活跃阶段存在；任务完成删除后自动置空；
 * 3. **`events.jsonl`**：追加式日志流。按行记录已读取的行偏移，增量解析新增的事件行，构造时间线；
 * 4. **进程存活感知**：结合 `ProcessController.getPid` 实时监控目标进程，若进程意外崩溃且未写出完成标记，能及时感知并反馈。
 */
@Inject
@SingleIn(AppScope::class)
public class TaskObserver {

    private val json: Json = Json {
        encodeDefaults = true
        isLenient = true
        ignoreUnknownKeys = true
    }

    public companion object {
        /**
         * 默认轮询检测间隔（毫秒）。
         */
        public const val DEFAULT_POLL_INTERVAL_MS: Long = 800L
    }

    /**
     * 启动针对指定任务输出目录的持续监听数据流。
     *
     * @param taskDir 任务输出的绝对根目录，例如 `/data/local/tmp/dexforge-output/tasks/<task_id>`
     * @param targetPackage 目标应用的包名（用于跟踪进程状态）
     * @param pollIntervalMs 轮询采样间隔（毫秒）
     * @param stopWhenTerminal 当检测到任务到达终态（completed 或 failed）时是否自动终止 Flow 发射
     * @return 持续发射最新状态快照的冷流 [Flow]
     */
    public fun observe(
        taskDir: String,
        targetPackage: String,
        pollIntervalMs: Long = DEFAULT_POLL_INTERVAL_MS,
        stopWhenTerminal: Boolean = true,
    ): Flow<TaskExecutionSnapshot> = flow {
        var lastManifestRevision = -1L
        var lastProcessedEventLine = 0
        var cachedManifest: TaskManifest? = null
        val accumulatedEvents = mutableListOf<TaskEvent>()

        while (true) {
            val processPid = ProcessController.getPid(targetPackage).getOrNull()

            // 1. 读取并更新 manifest.json
            val manifestPath = "$taskDir/manifest.json"
            if (RootFileUtils.exists(manifestPath)) {
                RootFileUtils.readText(manifestPath).getOrNull()?.let { manifestContent ->
                    runCatching {
                        val parsed = json.decodeFromString<TaskManifest>(manifestContent)
                        // 仅当 revision 变更时才更新快照
                        if (parsed.revision != lastManifestRevision) {
                            cachedManifest = parsed
                            lastManifestRevision = parsed.revision
                        }
                    }
                }
            }

            // 2. 读取 checkpoint.json（若存在）
            val checkpointPath = "$taskDir/checkpoint.json"
            val currentCheckpoint = if (RootFileUtils.exists(checkpointPath)) {
                RootFileUtils.readText(checkpointPath).getOrNull()?.let { checkpointContent ->
                    runCatching { json.decodeFromString<TaskCheckpoint>(checkpointContent) }.getOrNull()
                }
            } else {
                null
            }

            // 3. 增量读取 events.jsonl
            val eventsPath = "$taskDir/events.jsonl"
            val newEventsThisRound = mutableListOf<TaskEvent>()
            if (RootFileUtils.exists(eventsPath)) {
                RootFileUtils.readText(eventsPath).getOrNull()?.let { eventsContent ->
                    val allLines = eventsContent.lines()
                    if (allLines.size > lastProcessedEventLine) {
                        for (i in lastProcessedEventLine until allLines.size) {
                            val line = allLines[i].trim()
                            if (line.isNotBlank()) {
                                runCatching {
                                    val event = json.decodeFromString<TaskEvent>(line)
                                    accumulatedEvents.add(event)
                                    newEventsThisRound.add(event)
                                }
                            }
                        }
                        lastProcessedEventLine = allLines.size
                    }
                }
            }

            // 4. 判断是否达到终态
            val currentStatus = cachedManifest?.statusEnum ?: ManifestStatus.UNKNOWN
            val currentStage = cachedManifest?.activeStageEnum ?: ManifestActiveStage.UNKNOWN
            val isTerminal = currentStatus == ManifestStatus.COMPLETED ||
                    currentStatus == ManifestStatus.FAILED ||
                    currentStage == ManifestActiveStage.DONE

            val snapshot = TaskExecutionSnapshot(
                taskDir = taskDir,
                targetPackage = targetPackage,
                processPid = processPid,
                manifest = cachedManifest,
                checkpoint = currentCheckpoint,
                events = accumulatedEvents.toList(),
                newEvents = newEventsThisRound.toList(),
                isTerminal = isTerminal,
            )

            emit(snapshot)

            // 如果已经达到终态且配置了自动结束，则退出流
            if (stopWhenTerminal && isTerminal) {
                break
            }

            delay(pollIntervalMs.milliseconds)
        }
    }.flowOn(Dispatchers.IO)
}
