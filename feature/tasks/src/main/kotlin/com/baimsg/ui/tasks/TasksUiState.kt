package com.baimsg.ui.tasks

import androidx.compose.runtime.Stable
import com.baimsg.data.task.InjectedConfigRecord
import com.baimsg.data.task.TaskRecordSummary
import com.baimsg.model.AppInfo
import com.baimsg.ui.UiMessage
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 任务中心分类筛选枚举。
 */
public enum class TaskListFilter {
    ALL,
    ACTIVE,
    COMPLETED,
    FAILED,
}

/**
 * 任务中心 Tab 响应式 UI 状态契约（Task Center UI State）。
 */
@Stable
public data class TasksUiState(
    /**
     * 是否已完成首次磁盘任务扫描（用于消除首帧空状态闪烁）
     */
    public val isInitialLoaded: Boolean = false,
    /**
     * 是否正在执行后台刷新或批量操作
     */
    public val isRefreshing: Boolean = false,
    /**
     * 当前正在执行单条卡片操作的标识（如 packageName 或 taskId），为 null 表示无单卡忙碌
     */
    public val busyItemKey: String? = null,
    /**
     * 搜索关键词（支持按应用名、包名、task_id 过滤）
     */
    public val searchQuery: String = "",
    /**
     * 当前选中的分类筛选标签
     */
    public val selectedFilter: TaskListFilter = TaskListFilter.ALL,
    /**
     * 全量已注入的沙箱配置列表
     */
    public val injectedConfigs: List<InjectedConfigRecord> = emptyList(),
    /**
     * 全量任务输出目录记录列表（已按活跃度与更新时间降序排列）
     */
    public val taskRecords: List<TaskRecordSummary> = emptyList(),
    /**
     * 本地数据库已缓存的应用元数据映射表（packageName -> AppInfo），用于渲染应用图标与真实名称
     */
    public val appsByPackage: Map<String, AppInfo> = emptyMap(),
    /**
     * 界面内通过 [com.baimsg.ui.UiMessageToaster] 呈现的 Toast 消息列表
     */
    public val messages: List<UiMessage> = emptyList(),
    /**
     * 状态单向分发下游事件汇
     */
    public val eventSink: (TasksUiEvent) -> Unit,
) : CircuitUiState

/**
 * 任务中心用户交互事件密封接口。
 */
public sealed interface TasksUiEvent : CircuitUiEvent {
    /**
     * 手动触发全量刷新
     */
    public data object Refresh : TasksUiEvent

    /**
     * 更新搜索关键词
     */
    public data class UpdateSearchQuery(public val query: String) : TasksUiEvent

    /**
     * 切换状态筛选分类
     */
    public data class SelectFilter(public val filter: TaskListFilter) : TasksUiEvent

    /**
     * 点击某条已注入待命配置卡片的「立即启动」按钮，冷启动目标进程并跳转监控页
     */
    public data class StartArmedConfig(public val record: InjectedConfigRecord) : TasksUiEvent

    /**
     * 清除指定包名的已注入沙箱配置
     */
    public data class CleanConfig(public val packageName: String) : TasksUiEvent

    /**
     * 一键清理全设备所有应用的残留注入配置
     */
    public data object CleanAllConfigs : TasksUiEvent

    /**
     * 点击任务卡片进入实时监控页
     */
    public data class OpenMonitor(public val record: TaskRecordSummary) : TasksUiEvent

    /**
     * 点击「配置」按钮进入指定包名的任务参数配置页
     */
    public data class OpenConfig(public val packageName: String) : TasksUiEvent

    /**
     * 强制停止指定包名正在运行的任务并清理其注入配置
     */
    public data class StopTask(public val record: TaskRecordSummary) : TasksUiEvent

    /**
     * 重新拉起指定包名进程，从现有配置与 checkpoint.json 断点续跑
     */
    public data class ResumeTask(public val record: TaskRecordSummary) : TasksUiEvent

    /**
     * 导出指定任务目录下的 DEX 产物至 `/sdcard/Download/Dexforge/<task_id>`
     */
    public data class ExportTaskArtifacts(public val record: TaskRecordSummary) : TasksUiEvent

    /**
     * 删除单条任务输出目录记录
     */
    public data class DeleteTaskRecord(public val record: TaskRecordSummary) : TasksUiEvent

    /**
     * 批量清理所有已结束（已完成或已失败且非运行中）的历史任务目录
     */
    public data object CleanFinishedHistory : TasksUiEvent

    /**
     * 推送一条 [UiMessage] Toast 消息
     */
    public data class ShowMessage(public val message: UiMessage) : TasksUiEvent

    /**
     * 移除已关闭的 [UiMessage] Toast 消息
     */
    public data class RemoveMessage(public val id: Long) : TasksUiEvent
}
