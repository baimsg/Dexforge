package com.baimsg.scaffold

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import com.baimsg.ui.navigation.NavigationBarType
import com.baimsg.ui.pane.layout.AppPane
import com.baimsg.ui.pane.navigation3.AppPaneAdaptation
import com.baimsg.ui.pane.navigation3.AppPaneScope
import com.baimsg.ui.pane.navigation3.LocalAppPaneScope
import com.baimsg.ui.pane.shared.LocalAppPaneSharedTransitionScope

/**
 * pane 内容使用的 scaffold 状态
 *
 * 这个状态把当前 pane 语义、持久 scaffold 配置和 pane 内 snackbar host 合并到一个对象中，
 * 业务页面优先依赖它，而不是直接读取多个 pane/scaffold CompositionLocal
 */
@Stable
public class AppPaneScaffoldState internal constructor(
    /** 当前内容所在的 pane 角色普通单页场景没有 pane scope 时默认视为 [AppPane.Primary] */
    public val pane: AppPane,
    /** 当前 pane scene 中最后导航到的活跃 pane；普通单页场景中通常为 null */
    public val activePane: AppPane?,
    /** 当前 pane 是否为活跃 pane普通单页场景默认 active，方便复用 pane UI 组件 */
    public val isActive: Boolean,
    /** 当前 pane 是否和其它 pane 同屏显示，用于决定边距、圆角、关闭按钮等视觉策略 */
    public val hasSiblings: Boolean,
    /** 当前稳定布局中可见的 pane 集合 */
    public val visiblePanes: Set<AppPane>,
    /** predictive back 或上一个 scene 状态中可见的 pane 集合，供转场和共享元素策略参考 */
    public val previousVisiblePanes: Set<AppPane>,
    /** 当前可见 pane 数量普通单页场景通常为 1 */
    public val paneCount: Int,
    /** 当前 pane 相对上一状态的适配语义，例如 Same、Change、Pop 或跨 pane Swap */
    public val adaptations: Set<AppPaneAdaptation>,
    /** 当前 scene 是否正在响应 predictive back 手势 */
    public val isInPredictiveBack: Boolean,
    /** 当前内容是否位于自定义 pane scene 内；普通 Nav3 single scene 中为 false */
    public val isInPaneScene: Boolean,
    /** 根部持久 Scaffold 状态；没有根提供者时为 null，页面应按单页兜底 */
    public val persistentScaffoldState: PersistentScaffoldState?,
    /** 当前 pane 独立持有的 snackbar host，避免多个 pane 共用同一个提示队列 */
    public val snackbarHostState: SnackbarHostState,
)

/** 当前 pane 可感知到的根导航栏形态 */
public val AppPaneScaffoldState.navigationBarType: NavigationBarType?
    get() = persistentScaffoldState?.navigationBarType

/** 当前窗口是否至少达到使用抽屉导航的宽度 */
public val AppPaneScaffoldState.isMediumScreenWidthOrWider: Boolean
    get() = navigationBarType == NavigationBarType.NavigationDrawer

/** 当前 pane 是否应该显示底部导航栏 */
public val AppPaneScaffoldState.canShowNavigationBar: Boolean
    get() = !isMediumScreenWidthOrWider

/** 当前 pane 是否应该显示导航 rail；当前设计未启用 rail，统一返回 false */
public val AppPaneScaffoldState.canShowNavigationRail: Boolean
    get() = false

/** 当前 pane 是否应该显示抽屉按钮只有活跃 Primary pane 可以打开根抽屉 */
public val AppPaneScaffoldState.canShowNavigationDrawer: Boolean
    get() = navigationBarType == NavigationBarType.NavigationDrawer &&
        pane == AppPane.Primary &&
        isActive

/** 当前 pane 是否适合显示页面级 FAB默认只允许 Primary pane 显示，避免详情 pane 重复浮动操作 */
public val AppPaneScaffoldState.canShowFab: Boolean
    get() = pane == AppPane.Primary

/** 当前 pane 是否应该显示关闭按钮多 pane 并存时详情 pane 可以用关闭代替普通返回 */
public val AppPaneScaffoldState.shouldShowCloseButton: Boolean
    get() = hasSiblings

/** 当前 pane 是否应该显示抽屉导航按钮 */
public val AppPaneScaffoldState.shouldShowDrawerButton: Boolean
    get() = pane == AppPane.Primary && isActive

/**
 * 创建 pane 内容使用的 [AppPaneScaffoldState]
 *
 * 在 pane scene 中优先读取 [LocalAppPaneSharedTransitionScope]，这样 scaffold state 和共享元素
 * 使用同一份 pane 语义；普通场景则退回 [LocalAppPaneScope] 或单 pane 默认值
 */
@Composable
public fun rememberAppPaneScaffoldState(
    paneScope: AppPaneScope? = LocalAppPaneSharedTransitionScope.current ?: LocalAppPaneScope.current,
    persistentScaffoldState: PersistentScaffoldState? = LocalPersistentScaffoldState.current,
): AppPaneScaffoldState {
    val snackbarHostState = remember { SnackbarHostState() }
    return remember(paneScope, persistentScaffoldState, snackbarHostState) {
        val resolvedPane = paneScope?.pane ?: AppPane.Primary
        val resolvedVisiblePanes = paneScope?.visiblePanes ?: setOf(resolvedPane)
        AppPaneScaffoldState(
            pane = resolvedPane,
            activePane = paneScope?.activePane,
            isActive = paneScope?.isActive ?: true,
            hasSiblings = paneScope?.hasSiblings ?: false,
            visiblePanes = resolvedVisiblePanes,
            previousVisiblePanes = paneScope?.previousVisiblePanes ?: emptySet(),
            paneCount = paneScope?.paneCount ?: resolvedVisiblePanes.size,
            adaptations =
                paneScope?.adaptations ?: setOf(AppPaneAdaptation.Same),
            isInPredictiveBack = paneScope?.isInPredictiveBack ?: false,
            isInPaneScene = paneScope != null,
            persistentScaffoldState = persistentScaffoldState,
            snackbarHostState = snackbarHostState,
        )
    }
}
