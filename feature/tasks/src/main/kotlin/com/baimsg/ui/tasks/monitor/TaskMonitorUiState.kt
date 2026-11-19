package com.baimsg.ui.tasks.monitor

import androidx.compose.runtime.Stable
import com.baimsg.data.task.TaskExecutionSnapshot
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 脱壳与代码还原任务实时监控界面的响应式 UI 状态契约（Task Monitor UI State）。
 *
 * 遵循 Slack Circuit 单向数据流架构，聚合了当前被监控任务的静态参数、
 * 底层协议轮询引擎发射的权威快照 [snapshot]，以及前端交互状态（停止中、导出中、提示反馈等）。
 */
@Stable
public data class TaskMonitorUiState(
    /**
     * 目标应用完整包名
     */
    public val packageName: String,
    /**
     * 目标应用人类可读名称（例如 "微信"）
     */
    public val packageLabel: String,
    /**
     * 任务全局唯一标识符（例如 "task_1710668000"）
     */
    public val taskId: String,
    /**
     * 任务在设备磁盘上的绝对输出目录
     */
    public val taskDir: String,
    /**
     * 任务实时执行状态快照；为 null 表示正在等待首帧协议文件解析
     */
    public val snapshot: TaskExecutionSnapshot?,
    /**
     * 是否正在执行强制停止清理操作
     */
    public val isStopping: Boolean,
    /**
     * 是否正在执行产物提取与导出操作
     */
    public val isExporting: Boolean,
    /**
     * 停止或导出操作的一次性结果提示；为 null 表示无活跃提示
     */
    public val message: TaskMonitorMessage?,
    /**
     * 状态单向分发下游事件汇
     */
    public val eventSink: (TaskMonitorUiEvent) -> Unit,
) : CircuitUiState

/**
 * 任务监控界面的一次性操作结果，文案由 UI 层解析。
 */
public sealed interface TaskMonitorMessage {
    /**
     * 已导出 [count] 个 DEX 文件至 [directory]
     */
    public data class Exported(public val count: Int, public val directory: String) : TaskMonitorMessage

    /**
     * 产物目录中没有可导出的 DEX
     */
    public data object NothingToExport : TaskMonitorMessage

    /**
     * 导出失败，[reason] 为底层异常信息
     */
    public data class ExportFailed(public val reason: String?) : TaskMonitorMessage

    /**
     * 停止任务失败，[reason] 为底层异常信息
     */
    public data class StopFailed(public val reason: String?) : TaskMonitorMessage
}

/**
 * 任务监控界面用户交互事件密封接口。
 */
public sealed interface TaskMonitorUiEvent : CircuitUiEvent {
    /**
     * 点击顶部返回按钮，退出监控界面
     */
    public data object Back : TaskMonitorUiEvent

    /**
     * 点击强制停止当前脱壳任务进程并清理私有目录配置
     */
    public data object StopTask : TaskMonitorUiEvent

    /**
     * 点击导出当前任务已解密/已还原的 DEX 产物至公共存储目录
     */
    public data object ExportArtifacts : TaskMonitorUiEvent

    /**
     * 结果提示已展示，清除提示状态
     */
    public data object MessageShown : TaskMonitorUiEvent
}
