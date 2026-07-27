package com.baimsg.ui.sharedelements

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import com.baimsg.ui.sharedelements.SharedElementTransitionScope.AnimatedScope

/**
 * [SharedElementTransitionLayout] 创建带有 [SharedElementTransitionScope] 的布局
 * [SharedElementTransitionLayout] 的任何子布局都可以使用 [SharedElementTransitionScope]
 * 可组合函数来创建标准的共享元素或共享边界过渡
 *
 * 这是整个共享元素系统的唯一根它承担两个职责：
 *
 * - 创建 Compose 官方 [SharedTransitionScope]，让子树可以调用 `sharedElement` /
 *   `sharedBounds`
 * - 提供项目自定义的 [SharedElementTransitionScope]，让 Nav3、overlay、persistent scaffold
 *   等不同动画层级可以注册自己的 `AnimatedVisibilityScope`
 *
 * 通常它应该设置在应用内容的共享根上方，也就是 `AppScaffold` 和 `NavDisplay` 外部
 * 这样 pane scene、single scene、entry overlay 和持久 UI 都能位于同一个 lookahead 根里
 *
 * ```kotlin
 * setContent {
 *   SharedElementTransitionLayout {
 *     AppScaffold {
 *       NavDisplay(...)
 *     }
 *   }
 * }
 * ```
 *
 * [SharedElementTransitionLayout] 的任何间接子布局都可以使用
 * [SharedElementTransitionScope] 可组合函数来访问此布局创建的 [SharedTransitionScope]
 * 这允许正常使用 `sharedElement` 和 `sharedBounds`，同时提供对 Navigation、Overlay
 * 和 persistent scaffold 等动画作用域的访问
 *
 * ```kotlin
 * @Composable
 * fun HomeContent(modifier: Modifier = Modifier) =
 *   SharedElementTransitionScope {
 *     Box(
 *       modifier =
 *         Modifier.sharedElement(
 *           sharedContentState = rememberSharedContentState(key = ImageElementKey(id)),
 *           animatedVisibilityScope = requireAnimatedScope(AnimatedScope.Navigation),
 *         )
 *     )
 *   }
 * ```
 *
 * @param modifier 应用于布局的修饰符
 * @param content 要布局的子可组合函数
 */
@Composable
public fun SharedElementTransitionLayout(
    modifier: Modifier = Modifier,
    content: @Composable SharedElementTransitionScope.() -> Unit,
) {
    SharedTransitionScope { sharedTransitionModifier ->
        val scope = remember { SharedElementTransitionScopeImpl(this) }
        Box(
            modifier
                .then(sharedTransitionModifier)
                /**
                 * Compose shared transition 在部分版本中可能晚于布局阶段拿到 lookahead 坐标
                 * 这里通过自定义 layout 记录坐标可用状态，给需要等待根坐标的动画逻辑做兜底
                 */
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        if (coordinates != null && isLookingAhead) {
                            scope.hasLayoutCoordinates = true
                        }
                        placeable.place(0, 0)
                    }
                }
        ) {
            CompositionLocalProvider(
                LocalSharedElementTransitionScope provides scope,
                LocalSharedElementTransitionState provides SharedElementTransitionState.Available,
            ) {
                scope.content()
            }
        }
    }
}

/**
 * 当前组合树中共享元素根是否可用
 *
 * 该状态用于让业务 API 在预览、测试或未接入 [SharedElementTransitionLayout] 的场景下
 * 安全降级为普通 UI，而不是直接读取空的 [LocalSharedElementTransitionScope]
 */
public enum class SharedElementTransitionState {
    /** 当前子树不在共享元素根内，不能调用需要 [SharedElementTransitionScope] 的 API */
    Unavailable,

    /** 当前子树已经位于共享元素根内，可以创建共享元素/共享边界动画 */
    Available,
}

/**
 * 暴露当前共享元素根状态的 CompositionLocal
 *
 * 它和 [LocalSharedElementTransitionScope] 分开存在，是为了让调用方可以先判断能力是否
 * 可用，再决定是否读取必需 scope
 */
public val LocalSharedElementTransitionState:
        ProvidableCompositionLocal<SharedElementTransitionState> =
    compositionLocalOf {
        SharedElementTransitionState.Unavailable
    }

/**
 * 用于预览 [SharedElementTransitionLayout] 同时提供 [AnimatedScope] 的辅助函数
 *
 * 普通 preview 通常没有 NavDisplay，因此也没有真实的 Navigation `AnimatedVisibilityScope`
 * 该函数用一个始终 visible 的 [AnimatedVisibility] 模拟动画作用域，使共享元素修饰符在
 * preview 中不会因为缺少 scope 而退化
 *
 * @param modifier 应用于布局的修饰符
 * @param animatedScope 要提供的 [AnimatedScope]
 * @param content 要布局的子可组合函数
 */
@Composable
public fun PreviewSharedElementTransitionLayout(
    modifier: Modifier = Modifier,
    animatedScope: AnimatedScope = AnimatedScope.Navigation,
    content: @Composable () -> Unit,
) {
    SharedElementTransitionLayout(modifier = modifier) {
        AnimatedVisibility(visible = true, enter = EnterTransition.None, exit = ExitTransition.None) {
            ProvideAnimatedTransitionScope(
                animatedScope = animatedScope,
                animatedVisibilityScope = this,
                content = { content() },
            )
        }
    }
}
