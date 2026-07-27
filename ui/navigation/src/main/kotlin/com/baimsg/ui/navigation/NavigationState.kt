package com.baimsg.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.savedstate.serialization.SavedStateConfiguration

/**
 * 创建并记住应用级 [NavigationState]
 *
 * 该状态是本项目对 Nav3 back stack 的上层封装：Nav3 只关心一个线性的
 * `List<NavEntry>`，而应用需要同时满足顶级导航、多 Tab 子栈、启动页和进程恢复
 * 因此这里维护两类栈：
 *
 * - `topLevelStack`：记录用户访问过的顶级页面顺序，用于从一个 Tab 根部返回到上一个 Tab
 * - `subStacks`：为每个顶级页面维护自己的内部栈，用于保留各 Tab 下的详情页历史
 *
 * [SavedStateConfiguration] 会传给每个 `rememberNavBackStack`，因此只要对应 NavKey
 * 已注册序列化器，栈内容就可以跨配置变更和进程重建恢复
 *
 * @param launcherKey 应用启动时首先展示的路由，通常是启动页或初始化页
 * @param startKey 业务起始路由，也是应用正常返回链路的最终页面
 * @param topLevelKeys 所有顶级导航路由，通常对应底部栏或抽屉中的一级入口
 * @param configuration NavKey 保存和恢复时使用的序列化配置
 * @return 当前 composition 中稳定持有的 [NavigationState]
 */
@Composable
public fun rememberNavigationState(

    launcherKey: NavKey,
    startKey: NavKey,
    topLevelKeys: Set<NavKey>,
    configuration: SavedStateConfiguration,
): NavigationState {
    /** 顶级栈记录 Tab 级访问顺序，而不是记录每个 Tab 内部页面 */
    val topLevelStack = rememberNavBackStack(launcherKey)

    /** 每个顶级页面都有独立子栈；切 Tab 时只切换当前子栈，不丢失原 Tab 的内部历史 */
    val subStacks: Map<NavKey, NavBackStack<NavKey>> =
        (topLevelKeys + launcherKey).associateWith { key -> rememberNavBackStack(configuration, key) }

    return remember(startKey, topLevelKeys) {
        NavigationState(
            launcherKey = launcherKey,
            startKey = startKey,
            topLevelStack = topLevelStack,
            subStacks = subStacks,
        )
    }
}

/**
 * 应用导航状态的不可变外壳
 *
 * [NavigationState] 本身不直接执行跳转，它只暴露当前栈结构和派生状态；真正的 push、
 * pop、Tab 切换由 [Navigator] 修改 [topLevelStack] 和 [subStacks] 完成
 * 这种拆分让 UI 层可以只订阅状态，而业务事件只依赖 [Navigator]
 *
 * 栈结构示例：
 *
 * ```text
 * topLevelStack = [Launcher, Apps, Settings]
 * subStacks[Apps] = [AppsList, AppDetails]
 * subStacks[Settings] = [SettingsRoot]
 * currentKey = SettingsRoot
 * ```
 *
 * @param launcherKey 启动页路由
 * @param startKey 业务起始路由
 * @param topLevelStack 顶级路由访问栈
 * @param subStacks 每个顶级路由对应的内部页面栈
 */
public class NavigationState(
    public val launcherKey: NavKey,
    public val startKey: NavKey,
    public val topLevelStack: NavBackStack<NavKey>,
    public val subStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    /** 当前处于激活状态的顶级路由，也就是 [topLevelStack] 的栈顶 */
    public val currentTopLevelKey: NavKey by derivedStateOf { topLevelStack.last() }

    /** 所有已创建子栈的顶级路由集合 */
    public val topLevelKeys: Set<NavKey>
        get() = subStacks.keys

    /** 当前顶级路由对应的子栈；普通页面 push/pop 都发生在这个栈里 */
    public val currentSubStack: NavBackStack<NavKey>
        get() = subStacks[currentTopLevelKey]
            ?: error("Sub stack for $currentTopLevelKey does not exist")

    /** 当前真正显示的业务路由，也就是当前子栈的栈顶 */
    public val currentKey: NavKey by derivedStateOf { currentSubStack.last() }

    /**
     * 当前应该交给 Nav3 渲染的顶级栈集合
     *
     * 这里不会简单返回全部子栈，而是只保留与当前场景有关的栈：
     * - 启动阶段只渲染 [launcherKey]
     * - 当前在 [startKey] 时只渲染起始栈
     * - 当前在其它顶级页时，保留 [startKey] 和当前顶级页，使底部导航/根页面仍能参与返回
     */
    public val stacksInUse: List<NavKey>
        get() = when (currentTopLevelKey) {
            launcherKey -> {
                listOf(launcherKey)
            }

            startKey -> {
                listOf(startKey)
            }

            else -> {
                listOf(startKey, currentTopLevelKey)
            }
        }
}

/**
 * 将平面的 [NavigationState] 映射为 [NavEntry] 渲染列表
 *
 * Nav3 的 [androidx.navigation3.ui.NavDisplay] 接收的是一个线性的 entry 列表
 * 本函数会先为每个子栈执行 [rememberDecoratedNavEntries]，再按照 [stacksInUse]
 * 合并当前需要展示的栈这样每个 NavEntry 都能统一经过保存状态、结果回传、
 * 共享元素、overlay 和 retained value 等 decorator
 *
 * @param entryDecorators 应用于每个 entry 的 decorator，顺序会影响 CompositionLocal 覆盖关系
 * @param entryProvider 根据 NavKey 创建 NavEntry 的工厂
 * @return 当前应该交给 NavDisplay 的 entry 快照列表
 */
@Composable
public fun NavigationState.toEntries(

    entryDecorators: List<NavEntryDecorator<NavKey>> = listOf(),
    entryProvider: (NavKey) -> NavEntry<NavKey>,
): SnapshotStateList<NavEntry<NavKey>> {
    val decoratedEntries: Map<NavKey, List<NavEntry<NavKey>>> = subStacks.mapValues { (_, stack) ->
        rememberDecoratedNavEntries(
            backStack = stack,
            entryDecorators = entryDecorators,
            entryProvider = entryProvider,
        )
    }

    return stacksInUse
        .flatMap { decoratedEntries[it].orEmpty() }
        .toMutableStateList()
}
