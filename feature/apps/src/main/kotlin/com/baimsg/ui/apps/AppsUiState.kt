package com.baimsg.ui.apps

import androidx.compose.runtime.Stable
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.model.AppInfo
import com.baimsg.model.task.TaskConfig
import com.baimsg.type.SortBy
import com.baimsg.type.SortOrder
import com.baimsg.ui.UiMessage
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 应用来源范围快捷筛选枚举。
 */
public enum class AppScopeFilter {
    /**
     * 仅用户安装的第三方应用（默认选中）
     */
    USER,

    /**
     * 仅系统预装应用
     */
    SYSTEM,

    /**
     * 全部应用
     */
    ALL,
}

/**
 * 应用管理主界面的响应式 UI 状态契约（Apps UI State）。
 *
 * 聚合了已安装应用列表、搜索与分类筛选条件、排序规则、免编译白名单状态、初始化进度、Toast 消息队列与脱壳配置弹窗目标。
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
     * 应用来源分类过滤（默认用户应用）
     */
    public val scopeFilter: AppScopeFilter = AppScopeFilter.USER,
    /**
     * 是否仅展示含启动入口（HasActivities）的应用
     */
    public val onlyLaunchable: Boolean = false,
    /**
     * 是否仅展示已加入 `no-dexopt` 免编译名单的应用
     */
    public val onlyNoDexopt: Boolean = false,
    /**
     * 列表排序字段
     */
    public val sortBy: SortBy = SortBy.DateAdded,
    /**
     * 列表排序顺序（升序 / 降序）
     */
    public val sortOrder: SortOrder = SortOrder.Descending,
    /**
     * 当前系统中已配置 `no-dexopt` 免编译策略的包名集合
     */
    public val noDexoptPackages: Set<String> = emptySet(),
    /**
     * 是否正在后台异步增量同步应用列表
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
     * 界面内通过 [ com.baimsg.ui.UiMessageToaster ] 呈现的 Toast 消息列表
     */
    public val messages: List<UiMessage> = emptyList(),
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
     * 切换应用来源范围过滤（用户应用 / 系统应用 / 全部）
     */
    public data class ScopeFilterChanged(val scopeFilter: AppScopeFilter) : AppsUiEvent

    /**
     * 切换“仅展示可启动应用”过滤开关
     */
    public data object ToggleOnlyLaunchable : AppsUiEvent

    /**
     * 切换“仅展示已免编译 (no-dexopt) 应用”过滤开关
     */
    public data object ToggleOnlyNoDexopt : AppsUiEvent

    /**
     * 切换列表排序维度；若点击当前已激活的排序维度则翻转升/降序
     */
    public data class SortBySelected(val sortBy: SortBy) : AppsUiEvent

    /**
     * 直接翻转当前排序的升/降序
     */
    public data object ToggleSortOrder : AppsUiEvent

    /**
     * 触发应用列表同步（若首次初始化未完成则重试全量建档，若已建档则执行增量更新）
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
     * 推送一条 [UiMessage] Toast 消息
     */
    public data class ShowMessage(val message: UiMessage) : AppsUiEvent

    /**
     * 移除已关闭的 [UiMessage] Toast 消息
     */
    public data class RemoveMessage(val id: Long) : AppsUiEvent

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
