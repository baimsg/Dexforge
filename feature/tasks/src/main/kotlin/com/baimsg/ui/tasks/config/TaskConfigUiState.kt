package com.baimsg.ui.tasks.config

import androidx.compose.runtime.Stable
import com.baimsg.model.AppInfo
import com.baimsg.model.task.TaskConfig
import com.baimsg.ui.UiMessage
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 脱壳与代码还原任务配置界面的响应式 UI 状态契约（Task Config UI State）。
 */
@Stable
public data class TaskConfigUiState(
    /**
     * 目标应用包名
     */
    val packageName: String,
    /**
     * 从本地数据库查询到的应用详细元数据（加载中或未入库时为 null）
     */
    val app: AppInfo? = null,
    /**
     * 从目标应用沙箱目录读取到的当前已生效配置（若尚未注入过则为 null）
     */
    val loadedConfig: TaskConfig? = null,
    /**
     * 已加载配置的版本计数（用于驱动 UI 在读取到现有配置时刷新表单状态）
     */
    val configLoadVersion: Int = 0,
    /**
     * 初始沙箱配置探测是否已完成（避免首帧闪烁默认配置后再跳变为已保存配置）
     */
    val isConfigLoaded: Boolean = false,
    /**
     * 当前应用是否已处于系统 `no-dexopt` 免预编译白名单中
     */
    val isAlreadyNoDexopt: Boolean = false,
    /**
     * 是否正在仅保存配置到目标应用沙箱目录
     */
    val isSavingConfig: Boolean = false,
    /**
     * 是否正在清除目标应用沙箱中的已注入配置
     */
    val isCleaningConfig: Boolean = false,
    /**
     * 是否正在执行配置注入与冷启动拉起任务
     */
    val isStartingTask: Boolean = false,
    /**
     * 界面内通过 [com.baimsg.ui.UiMessageToaster] 呈现的 Toast 消息列表
     */
    val messages: List<UiMessage> = emptyList(),
    /**
     * 状态单向分发下游事件汇
     */
    val eventSink: (TaskConfigUiEvent) -> Unit,
) : CircuitUiState

/**
 * 脱壳任务配置界面的用户交互事件密封接口。
 */
public sealed interface TaskConfigUiEvent : CircuitUiEvent {
    /**
     * 点击顶部返回按钮退回上一级界面
     */
    public data object Back : TaskConfigUiEvent

    /**
     * 实时切换目标应用的 `no-dexopt` 免预编译白名单状态
     */
    public data class ToggleNoDexopt(val enabled: Boolean) : TaskConfigUiEvent

    /**
     * 仅将生成的 [TaskConfig] 保存并注入到目标应用私有目录（不启动目标进程）
     */
    public data class SaveConfig(val config: TaskConfig) : TaskConfigUiEvent

    /**
     * 清除目标应用私有目录与临时目录中已注入的 `config.json` / `task.json`
     */
    public data object CleanConfig : TaskConfigUiEvent

    /**
     * 将生成的 [TaskConfig] 保存注入到目标应用私有目录并立即冷启动目标进程
     */
    public data class StartTask(val config: TaskConfig) : TaskConfigUiEvent

    /**
     * 推送一条 [UiMessage] Toast 消息
     */
    public data class ShowMessage(val message: UiMessage) : TaskConfigUiEvent

    /**
     * 移除已关闭的 [UiMessage] Toast 消息
     */
    public data class RemoveMessage(val id: Long) : TaskConfigUiEvent
}
