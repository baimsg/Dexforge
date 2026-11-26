package com.baimsg.ui.tasks.monitor

import androidx.compose.runtime.Stable
import com.baimsg.data.task.TaskExecutionSnapshot
import com.baimsg.ui.UiMessage
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 脱壳与代码还原任务实时监控界面的响应式 UI 状态契约（Task Monitor UI State）。
 *
 * 遵循 Slack Circuit 单向数据流架构，聚合了当前被监控任务的静态参数、
 * 底层协议轮询引擎发射的权威快照 [snapshot]，以及前端交互状态（停止中、续跑中、导出中、Toast 消息队列等）。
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
    public val snapshot: TaskExecutionSnapshot? = null,
    /**
     * 是否正在执行强制停止清理操作
     */
    public val isStopping: Boolean = false,
    /**
     * 是否正在重新拉起目标进程以从 checkpoint 断点续跑
     */
    public val isResuming: Boolean = false,
    /**
     * 是否正在执行产物提取与导出操作
     */
    public val isExporting: Boolean = false,
    /**
     * 用户是否已在当前会话中主动点击「停止任务」终止并清理了注入配置
     */
    public val isStoppedByUser: Boolean = false,
    /**
     * 全局悬浮监控小窗当前是否正在显示
     */
    public val isFloatingHudShowing: Boolean = false,
    /**
     * 界面内通过 [com.baimsg.ui.UiMessageToaster] 呈现的 Toast 消息列表
     */
    public val messages: List<UiMessage> = emptyList(),
    /**
     * 状态单向分发下游事件汇
     */
    public val eventSink: (TaskMonitorUiEvent) -> Unit,
) : CircuitUiState

/**
 * 任务监控界面用户交互事件密封接口。
 */
public sealed interface TaskMonitorUiEvent : CircuitUiEvent {
    /**
     * 点击顶部返回按钮，退出监控界面
     */
    public data object Back : TaskMonitorUiEvent

    /**
     * 点击顶部「配置」按钮，跳转至该应用的脱壳任务配置页
     */
    public data object OpenConfig : TaskMonitorUiEvent

    /**
     * 点击顶部「小窗」按钮，开启或关闭全局悬浮监控小窗
     */
    public data object ToggleFloatingHud : TaskMonitorUiEvent

    /**
     * 点击强制停止当前脱壳任务进程并清理私有目录配置
     */
    public data object StopTask : TaskMonitorUiEvent

    /**
     * 点击重新拉起目标应用进程，从现有配置与 checkpoint.json 断点续跑
     */
    public data object ResumeTask : TaskMonitorUiEvent

    /**
     * 点击导出当前任务已解密/已还原的 DEX 产物至公共存储目录
     */
    public data object ExportArtifacts : TaskMonitorUiEvent

    /**
     * 推送一条 [UiMessage] Toast 消息
     */
    public data class ShowMessage(public val message: UiMessage) : TaskMonitorUiEvent

    /**
     * 移除已关闭的 [UiMessage] Toast 消息
     */
    public data class RemoveMessage(public val id: Long) : TaskMonitorUiEvent
}
