package com.baimsg.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation3.runtime.NavKey
import androidx.savedstate.serialization.SavedStateConfiguration

/**
 * 提供当前作用域内活跃导航器的 CompositionLocal
 *
 * Shell 层会在应用根部提供该值，feature 页面通过它触发跨页面跳转或返回这里使用
 * `staticCompositionLocalOf`，因为 Navigator 本身是稳定对象，业务页面只需要在根切换时重新读取
 * 如果在未提供 [Navigator] 的情况下访问，说明页面脱离了应用导航树，会立即抛出错误
 */
public val LocalNavigator: ProvidableCompositionLocal<Navigator> = staticCompositionLocalOf {
    error("No LocalNavigator provided")
}

/**
 * 在组合中创建并记住 (remember) 一个 [Navigator] 实例
 *
 * 该导航器具备跨配置更改和进程死亡恢复的能力
 *
 * @param launcherKey 引导路由键（闪屏页）
 * @param startKey 初始业务路由键（首页）
 * @param topLevelRoutes 标记为“顶级路由”的集合（通常对应底部导航栏的各 Tab）
 * @param configuration 状态保存配置
 * @param finishApp 退出应用程序的回调
 */
@Composable
public fun rememberNavigator(
    launcherKey: NavKey,
    startKey: NavKey = launcherKey,
    topLevelRoutes: Set<NavKey>,
    configuration: SavedStateConfiguration,
    finishApp: () -> Unit
): Navigator {
    val state = rememberNavigationState(
        launcherKey = launcherKey,
        startKey = startKey,
        topLevelKeys = topLevelRoutes,
        configuration = configuration,
    )
    return remember(state, finishApp) { Navigator(state, finishApp = finishApp) }
}

/**
 * 导航器类：基于 [NavigationState] 实现声明式导航
 *
 * 核心设计哲学：
 * 1. **多栈模型**：它将导航抽象为顶级栈（Tab 切换）和子栈（Tab 内部跳转）
 * 2. **智能跳转**：`navigate` 方法会自动判断目标 Key 是否属于顶级路由，并自动执行栈切换
 * 3. **统一回退**：`goBack` 支持线性回退、多级回退以及跨栈回退
 *
 * @param state 当前应用导航状态Navigator 只修改其中的 back stack，不额外持有 UI 状态
 * @param finishApp 当返回链路已经无法继续消费时由宿主提供的退出应用能力；当前实现保留该回调，
 * 后续可以在起始页返回时接入
 */
public class Navigator(
    /** 应用级多栈导航状态，包含顶级访问栈和每个顶级页面的子栈 */
    public val state: NavigationState,
    /** 宿主 Activity 提供的退出回调，用于应用根无法继续返回时结束进程入口 */
    public val finishApp: () -> Unit
) {

    /**
     * 跳转到指定的导航键
     *
     * 如果 [key] 是顶级路由，则切换顶级栈并保留目标 tab 的内部历史；如果 [key] 是普通页面，
     * 则压入当前顶级路由的子栈再次点击当前顶级路由会清空其子栈，只保留根页面
     *
     * @param key 要跳转的目标导航键
     */
    public fun navigate(key: NavKey) {
        when (key) {
            /** 再次进入当前顶级路由时，清空该 Tab 内部历史 */
            state.currentTopLevelKey -> clearSubStack()

            /** 进入其它顶级路由时只切换 Tab，不清空目标 Tab 的子栈 */
            in state.topLevelKeys -> goToTopLevel(key)

            /** 普通页面压入当前顶级路由的子栈 */
            else -> goToKey(key)
        }
    }

    /**
     * 回退到上一个导航键
     *
     * 不传 [popToKey] 时执行普通返回：优先弹出当前子栈，当前顶级根页则返回上一个顶级栈
     * 传入 [popToKey] 时会尝试在当前子栈中定位目标 key，并根据 [inclusive] 决定是否连目标
     * 页面一起移除找不到目标 key 时退化为普通弹出一层
     *
     * @param popToKey 可选的返回目标 key
     * @param inclusive 为 true 时移除目标 key 及其之后的页面；为 false 时保留目标 key
     */
    public fun goBack(
        popToKey: NavKey? = null,
        inclusive: Boolean = true
    ) {
        val currentSubStack = state.currentSubStack

        when {
            /** 起始路由已经是应用返回链路的终点，继续返回由宿主决定 */
            state.currentKey == state.startKey -> {
                error("你不能从初始路由执行回退操作")
            }

            /** 指定目标时，优先在当前子栈内批量弹出 */
            popToKey != null -> {
                val index = currentSubStack.indexOfLast { it == popToKey }
                if (index != -1) {
                    /** dropUntil 表示本次返回后子栈应保留的元素数量 */
                    val dropUntil = if (inclusive) index else index + 1

                    while (currentSubStack.size > dropUntil) {
                        currentSubStack.removeLastOrNull()
                    }
                } else {
                    currentSubStack.removeLastOrNull()
                }
            }

            /** 当前位于 Tab 根页面时，从顶级访问栈回到上一个 Tab */
            state.currentKey == state.currentTopLevelKey -> {
                state.topLevelStack.removeLastOrNull()
            }

            /** 普通页面返回只弹出当前子栈的栈顶 */
            else -> {
                currentSubStack.removeLastOrNull()
            }
        }
    }

    /**
     * 直接回退到上一个顶级路由
     *
     * 该操作会先清空当前子栈的所有深层页面，只保留当前 tab 根页面，然后再从
     * [NavigationState.topLevelStack] 中移除当前顶级路由适合“关闭整个设置流/详情流”这类
     * 不希望逐层返回的场景
     */
    public fun goBackToTopLevel() {
        /**
         * 先清空当前子栈的所有非根页面，再弹出顶级访问栈，避免跨 Tab 返回时逐层展示
         * 已经离开的详情流
         */
        state.currentSubStack.run {
            if (size > 1) {
                subList(1, size).clear()
            }
        }
        state.topLevelStack.removeLastOrNull()
    }


    /**
     * 转到非顶级路由
     *
     * 如果目标已经存在于当前子栈，先移除旧位置再追加到栈顶，保证返回链路不会出现同一个
     * 普通页面的重复实例
     */
    private fun goToKey(key: NavKey) {
        state.currentSubStack.apply {
            remove(key)
            add(key)
        }
    }

    /**
     * 进入顶级路由
     *
     * 起始路由作为顶级访问链路的根节点，重新进入时会清空顶级栈；其它顶级路由则移动到栈顶，
     * 用于记录 Tab 访问顺序
     */
    private fun goToTopLevel(key: NavKey) {
        state.topLevelStack.apply {
            if (key == state.startKey) {
                clear()
            } else {
                remove(key)
            }
            add(key)
        }
    }

    /**
     * 清除当前子栈中除根路由之外的所有页面
     */
    private fun clearSubStack() {
        state.currentSubStack.run {
            if (size > 1) subList(1, size).clear()
        }
    }
}
