package com.baimsg.ui.apps

import androidx.compose.runtime.Stable
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.model.AppInfo
import com.baimsg.model.apps.AppFilter
import com.baimsg.model.task.TaskConfig
import com.baimsg.type.AppType
import com.baimsg.type.SortBy
import com.baimsg.ui.UiMessage
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 应用管理主界面的响应式 UI 状态契约（Apps UI State）。
 *
 * 聚合了已安装应用列表、搜索词、持久化的过滤与排序配置 [AppFilter]、免编译白名单集合、
 * 初始化阶段状态、Toast 消息队列与待配置脱壳的目标应用。
 */
@Stable
internal data class AppsUiState(
    /**
     * 系统已安装应用首次全量扫描与初始化的阶段状态
     */
    val initialization: InitializedApps.Init,
    /**
     * 当前符合过滤条件的已安装应用数据列表
     */
    val apps: List<AppInfo>,
    /**
     * 本地应用数据流是否已完成首次查询与过滤输出（用于区分「尚未产出首帧数据」与「过滤结果真实为空」）
     */
    val isAppsLoaded: Boolean = false,
    /**
     * 用户输入的搜索过滤关键字
     */
    val query: String,
    /**
     * 持久化的应用筛选与排序模型（包含 sortBy、sortOrder 与 appTypes）
     */
    val appFilter: AppFilter = AppFilter.DEFAULT,
    /**
     * 当前系统中已配置 `no-dexopt` 免编译策略的包名集合
     */
    val noDexoptPackages: Set<String> = emptySet(),
    /**
     * 是否正在后台异步增量同步应用列表
     */
    val isRefreshing: Boolean = false,
    /**
     * 当前选定准备进行脱壳配置的目标应用；为 null 时表示关闭配置底部面板
     */
    val selectedAppForConfig: AppInfo? = null,
    /**
     * 界面内通过 [com.baimsg.ui.UiMessageToaster] 呈现的 Toast 消息列表
     */
    val messages: List<UiMessage> = emptyList(),
    /**
     * 状态单向分发下游事件汇
     */
    val eventSink: (AppsUiEvent) -> Unit,
) : CircuitUiState

/**
 * 应用管理主界面的用户交互事件密封接口。
 */
internal sealed interface AppsUiEvent : CircuitUiEvent {
    /**
     * 点击顶部设置图标进入设置界面
     */
    data object OpenSettings : AppsUiEvent

    /**
     * 搜索栏文本变动
     *
     * @property query 新的搜索词
     */
    data class QueryChanged(val query: String) : AppsUiEvent

    /**
     * 切换某个 [AppType] 过滤标签（如 [AppType.User]、[AppType.System]、[AppType.HasActivities]、[AppType.NoDexopt]）
     */
    data class ToggleAppType(val appType: AppType) : AppsUiEvent

    /**
     * 清除用户/系统来源限制（即展示全部应用）
     */
    data object ClearScopeFilter : AppsUiEvent

    /**
     * 切换列表排序维度；若点击当前已激活的排序维度则翻转升/降序
     */
    data class SortBySelected(val sortBy: SortBy) : AppsUiEvent

    /**
     * 直接翻转当前排序的升/降序
     */
    data object ToggleSortOrder : AppsUiEvent

    /**
     * 触发应用列表同步（若首次初始化未完成则重试全量建档，若已建档则执行增量更新）
     */
    data object Refresh : AppsUiEvent

    /**
     * 推送一条 [UiMessage] Toast 消息
     */
    data class ShowMessage(val message: UiMessage) : AppsUiEvent

    /**
     * 移除已关闭的 [UiMessage] Toast 消息
     */
    data class RemoveMessage(val id: Long) : AppsUiEvent

    /**
     * 用户点击某个应用条目，请求打开脱壳任务配置底部弹窗
     *
     * @property app 选中的应用信息
     */
    data class SelectApp(val app: AppInfo) : AppsUiEvent

    /**
     * 用户关闭脱壳任务配置底部弹窗
     */
    data object DismissConfigSheet : AppsUiEvent

    /**
     * 用户在配置弹窗中确认启动脱壳任务
     *
     * @property app 目标应用
     * @property config 符合规范的不可变任务配置
     * @property autoNoDexopt 是否自动配置 `no-dexopt` 免编译策略
     */
    data class StartTask(
        val app: AppInfo,
        val config: TaskConfig,
        val autoNoDexopt: Boolean,
    ) : AppsUiEvent
}
