package com.baimsg.ui.apps

import androidx.compose.runtime.Stable
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.model.AppInfo
import com.baimsg.model.task.TaskConfig
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 应用管理主界面的响应式 UI 状态契约（Apps UI State）。
 *
 * 聚合了已安装应用列表、当前查询关键字、初始化进度、下拉刷新状态以及待配置脱壳的目标应用。
 */
@Stable
public data class AppsUiState(
    /**
     * 系统已安装应用首次全量扫描与初始化的阶段状态
     */
    public val initialization: InitializedApps.Init,
    /**
     * 当前符合过滤条件的已安装应用数据列表
     */
    public val apps: List<AppInfo>,
    /**
     * 用户输入的搜索过滤关键字
     */
    public val query: String,
    /**
     * 是否正在后台异步刷新应用列表
     */
    public val isRefreshing: Boolean,
    /**
     * 本次刷新操作是否发生异常
     */
    public val refreshFailed: Boolean,
    /**
     * 当前选定准备进行脱壳配置的目标应用；为 null 时表示关闭配置底部面板
     */
    public val selectedAppForConfig: AppInfo? = null,
    /**
     * 启动脱壳任务失败时的错误信息；为 null 时表示无错误
     */
    public val taskStartError: String? = null,
    /**
     * 状态单向分发下游事件汇
     */
    public val eventSink: (AppsUiEvent) -> Unit,
) : CircuitUiState

/**
 * 应用管理主界面的用户交互事件密封接口。
 */
public sealed interface AppsUiEvent : CircuitUiEvent {
    /**
     * 点击顶部设置图标进入设置界面
     */
    public data object OpenSettings : AppsUiEvent

    /**
     * 搜索栏文本变动
     *
     * @property query 新的搜索词
     */
    public data class QueryChanged(val query: String) : AppsUiEvent

    /**
     * 触发全量应用列表数据刷新
     */
    public data object Refresh : AppsUiEvent

    /**
     * 错误提示已展示，重置失败状态标记
     */
    public data object RefreshErrorShown : AppsUiEvent

    /**
     * 脱壳任务启动错误提示已展示，重置错误状态
     */
    public data object TaskStartErrorShown : AppsUiEvent

    /**
     * 用户点击某个应用条目，请求打开脱壳任务配置底部弹窗
     *
     * @property app 选中的应用信息
     */
    public data class SelectApp(val app: AppInfo) : AppsUiEvent

    /**
     * 用户关闭脱壳任务配置底部弹窗
     */
    public data object DismissConfigSheet : AppsUiEvent

    /**
     * 用户在配置弹窗中确认启动脱壳任务
     *
     * @property app 目标应用
     * @property config 符合规范的不可变任务配置
     * @property autoNoDexopt 是否自动配置 `no-dexopt` 免编译策略
     */
    public data class StartTask(
        val app: AppInfo,
        val config: TaskConfig,
        val autoNoDexopt: Boolean,
    ) : AppsUiEvent
}
