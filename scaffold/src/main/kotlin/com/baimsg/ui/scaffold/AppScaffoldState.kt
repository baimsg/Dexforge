package com.baimsg.scaffold

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.window.core.layout.WindowSizeClass
import com.baimsg.ui.animation.nonSpatialExpressiveSpring
import com.baimsg.ui.animation.spatialExpressiveSpring
import com.baimsg.ui.ktx.layout.isWidthAtLeastExpanded
import com.baimsg.ui.navigation.NavigationBarType
import com.baimsg.ui.navigation.NavigationKey
import com.baimsg.ui.sharedelements.ProvideAnimatedTransitionScope
import com.baimsg.ui.sharedelements.SharedElementTransitionScope.AnimatedScope

/**
 * 调试 App 的持久 Scaffold 状态
 *
 * 这个状态负责把窗口尺寸、导航栏形态、预测返回状态和共享元素作用域组合在一起
 * 页面内容仍然由 Nav3 管理，底部栏和抽屉这类跨页面存在的 UI 则通过此状态使用独立的
 * `PersistentScaffold` 动画作用域，避免误用页面导航的 `Navigation` 作用域
 */
@Stable
public class AppScaffoldState internal constructor(
    /**
     * 当前窗口尺寸下根导航应使用的持久导航形态
     *
     * 宽屏通常为 [NavigationBarType.NavigationDrawer]，窄屏通常为
     * [NavigationBarType.BottomNavigation]根 Scaffold 和 pane 内 Scaffold 都通过该值决定
     * 是否显示抽屉、底部栏或相关按钮
     */
    public val navigationBarType: NavigationBarType,
) {

    /**
     * 跨 NavEntry 生命周期持有的 Scaffold 状态
     *
     * 该状态会通过 [ProvidePersistentScaffoldState] 下发给页面内容，使页面可以知道当前导航栏
     * 形态，同时让持久底部栏/抽屉使用独立的共享元素动画作用域
     */
    public val persistentScaffoldState: PersistentScaffoldState = createPersistentScaffoldState(
        navigationBarType = navigationBarType,
    )

    /**
     * 当前是否应该显示宽屏持久导航抽屉
     *
     * 只有已经进入业务导航页面且窗口策略选择抽屉时返回 true；启动页或普通非顶级页面不会直接
     * 让抽屉显示，避免覆盖启动/教程等全屏流程
     */
    public fun canShowDrawer(currentNavigationKey: NavigationKey?): Boolean =
        currentNavigationKey != null && navigationBarType == NavigationBarType.NavigationDrawer

    /**
     * 当前是否应该显示窄屏底部导航栏
     *
     * 该判断只关心根导航形态和当前是否有顶级页面；具体底部栏内容由 shell 根据顶级 key 列表
     * 渲染
     */
    public fun canShowBottomNavigation(currentNavigationKey: NavigationKey?): Boolean =
        currentNavigationKey != null && navigationBarType == NavigationBarType.BottomNavigation
}

/**
 * 根据当前窗口尺寸和预测返回状态创建 [AppScaffoldState]
 *
 * 宽屏使用抽屉导航，窄屏使用底部导航；预测返回状态会继续传递给持久 Scaffold，
 * 用于禁用手势期间不应该参与的共享元素动画
 */
@Composable
public fun rememberAppScaffoldState(
    windowSizeClass: WindowSizeClass,
): AppScaffoldState {
    val navigationBarType = remember(windowSizeClass) {
        when {
            windowSizeClass.isWidthAtLeastExpanded -> NavigationBarType.NavigationDrawer
            else -> NavigationBarType.BottomNavigation
        }
    }
    return remember(
        navigationBarType,
    ) {
        AppScaffoldState(
            navigationBarType = navigationBarType,
        )
    }
}

/**
 * 渲染宽屏下的持久导航抽屉
 *
 * 抽屉不是页面内容的一部分，因此这里提供 [SharedElementTransitionScope.AnimatedScope.PersistentScaffold]
 * 作为动画作用域，和页面转场的 `Navigation` 作用域隔离
 */
@Composable
public fun AppScaffoldState.PersistentNavigationDrawer(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = nonSpatialExpressiveSpring()) + slideInHorizontally(
            animationSpec = spatialExpressiveSpring()
        ),
        exit = ExitTransition.None,
    ) {
        ProvideAnimatedTransitionScope(AnimatedScope.PersistentScaffold, this) {
            content()
        }
    }
}


/**
 * 渲染窄屏下的持久底部导航栏
 *
 * 底部栏在页面切换时保持自己的可见性动画和共享边界动画，不参与页面 NavEntry 的
 * `AnimatedVisibilityScope`，这样可以避免手势返回时底部栏被当成页面内容一起缩放
 */
@Composable
public fun AppScaffoldState.PersistentBottomNavigationBar(
    visible: Boolean,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it }
    ) {
        ProvideAnimatedTransitionScope(AnimatedScope.PersistentScaffold, this) {
            content()
        }
    }
}
