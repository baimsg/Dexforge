package com.baimsg.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.baimsg.ui.sharedelements.ProvideAnimatedTransitionScope
import com.baimsg.ui.sharedelements.SharedElementTransitionScope

/**
 * 记住用于共享元素导航转场的 NavEntry decorator
 *
 * 该 decorator 必须位于 `NavDisplay` 的 entry decorator 列表中，且应包在需要读取
 * [SharedElementTransitionScope.AnimatedScope.Navigation] 的业务内容外层
 */
@Composable
public fun <T : Any> rememberSharedElementTransitionNavEntryDecorator(): NavEntryDecorator<T> {
    return remember {
        SharedElementTransitionNavEntryDecorator()
    }
}

/**
 * 将 Nav3 entry 转场注册为共享元素系统里的 Navigation 动画作用域
 *
 * Nav3 UI 会通过 [LocalNavAnimatedContentScope] 暴露当前 entry 所属的
 * `AnimatedVisibilityScope`共享元素 API 需要这个 scope 才能知道页面是 entering、
 * visible 还是 exiting，因此这里把它注册到根 [SharedElementTransitionScope] 的
 * [SharedElementTransitionScope.AnimatedScope.Navigation] 槽位
 *
 * 该 decorator 只处理“页面导航动画作用域注入”Overlay host 由
 * [EntryOverlayNavEntryDecorator] 单独处理，避免把 overlay 边界和共享元素时序混在一起
 */
public class SharedElementTransitionNavEntryDecorator<T : Any> : NavEntryDecorator<T>(
    onPop = {},
    decorate = { entry ->
        ProvideAnimatedTransitionScope(
            animatedScope = SharedElementTransitionScope.AnimatedScope.Navigation,
            animatedVisibilityScope = LocalNavAnimatedContentScope.current,
            content = {
                entry.Content()
            },
        )
    }
)
