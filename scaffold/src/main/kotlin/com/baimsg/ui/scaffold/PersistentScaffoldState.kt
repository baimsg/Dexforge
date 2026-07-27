package com.baimsg.scaffold

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import com.baimsg.ui.navigation.NavigationBarType

/**
 * 跨页面持久存在的 Scaffold 状态
 *
 * 这个状态面向底部栏、导航抽屉、TopBar、FAB 等不应该被单个 NavEntry 生命周期绑定的 UI
 * 共享元素能力由根部的 SharedElementTransitionLayout 和具体 persistent UI API 提供，
 * 这个 state 只保存 scaffold 级 UI 决策所需的数据
 */
@Stable
public class PersistentScaffoldState internal constructor(
    /** 当前窗口和导航策略下应使用的根导航组件形态 */
    public val navigationBarType: NavigationBarType,
)

/**
 * 创建 [PersistentScaffoldState]，供 App 根节点统一持有并通过 CompositionLocal 下发
 *
 * 该工厂隐藏构造函数，保证后续新增 scaffold 级状态时可以集中初始化，而不是让业务模块
 * 直接依赖构造参数列表
 */
public fun createPersistentScaffoldState(
    navigationBarType: NavigationBarType,
): PersistentScaffoldState = PersistentScaffoldState(
    navigationBarType = navigationBarType,
)

/**
 * 当前组合树中的持久 Scaffold 状态；没有根提供者时为 `null`
 *
 * pane 内容和普通单页内容都会读取该 Local 来判断导航栏形态、抽屉按钮和页面级 FAB 策略
 */
public val LocalPersistentScaffoldState: ProvidableCompositionLocal<PersistentScaffoldState?> =
    staticCompositionLocalOf { null }

/**
 * 向子组合提供 [PersistentScaffoldState]
 *
 * 该 Provider 通常放在根 Scaffold 附近，确保 NavEntry、pane scene 和持久 UI 读取到同一份
 * scaffold 决策
 */
@Composable
public fun ProvidePersistentScaffoldState(
    state: PersistentScaffoldState,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalPersistentScaffoldState provides state,
        content = content,
    )
}
