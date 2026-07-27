package com.baimsg.ui.sharedelements

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.baimsg.ui.sharedelements.SharedElementTransitionScope.AnimatedScope
import com.baimsg.ui.sharedelements.SharedElementTransitionScope.AnimatedScope.Navigation
import com.baimsg.ui.sharedelements.SharedElementTransitionScope.AnimatedScope.Overlay

/**
 * [SharedElementTransitionScope] 为标准的共享元素/共享边界动画提供 [SharedTransitionScope]
 * 这也提供了对 [AnimatedVisibilityScope] 的访问，可以使用 [findAnimatedScope] 或
 * [requireAnimatedScope] 来检索
 *
 * [AnimatedScope] 可以使用 [ProvideAnimatedTransitionScope] 提供给现有的 [SharedElementTransitionScope]
 * 在当前 Nav3 架构中，NavEntry decorator 提供 [Navigation] 作用域，entry-bounded
 * overlay host 提供 [Overlay] 作用域，persistent scaffold 可以提供自己的动画作用域
 *
 * 为什么需要这一层包装：
 *
 * - Compose 官方 [SharedTransitionScope] 只负责共享元素根和 lookahead，不知道“当前元素属于
 *   Navigation 还是 Overlay”
 * - 本项目的同一个共享元素可能在页面、entry overlay、持久 UI 之间迁移，需要按当前活跃层级
 *   选择合适的 [AnimatedVisibilityScope]
 * - Nav3 scene、pane scene 和 single scene 混合使用时，所有端点仍应位于同一个根
 *   [SharedTransitionScope] 下，但动画作用域可能来自不同 decorator
 */
public interface SharedElementTransitionScope : SharedTransitionScope {

    /** 当前共享元素根布局是否已经拿到有效的 lookahead 坐标 */
    public val hasLayoutCoordinates: Boolean

    /**
     * 获取此 [SharedElementTransitionScope] 当前已注册的 [AnimatedScope] 集合
     *
     * 返回值只表示当前 composition 中有哪些动画层级可用，不代表这些层级正在执行动画
     */
    public fun availableScopes(): Set<AnimatedScope>

    /**
     * 获取给定 [key] 的 [AnimatedVisibilityScope]（如果存在）
     *
     * 调用方需要能处理 null，因为 overlay、pane 和持久 scaffold 并不总是同时存在
     */
    public fun findAnimatedScope(key: AnimatedScope): AnimatedVisibilityScope?

    /** 要求给定 [key] 的 [AnimatedVisibilityScope]如果不存在则抛出异常 */
    public fun requireAnimatedScope(key: AnimatedScope): AnimatedVisibilityScope {
        return checkNotNull(findAnimatedScope(key)) { "No AnimatedVisibilityScope found for $key" }
    }

    /**
     * 共享元素动画作用域槽位
     *
     * 每个槽位代表一种 UI 层级调用方可以通过 [findAnimatedScope] 查找特定层级，
     * 也可以通过 [findActiveAnimatedScope] 在 Navigation 和 Overlay 之间自动选择
     */
    public interface AnimatedScope {
        /** 用于 overlay 共享元素过渡的 [AnimatedScope] */
        public object Overlay : AnimatedScope

        /** 用于页面导航转场共享元素过渡的 [AnimatedScope] */
        public object Navigation : AnimatedScope

        /** 用于持久 Scaffold 元素共享过渡的 [AnimatedScope] */
        public object PersistentScaffold : AnimatedScope
    }

    /**
     * 从组合树读取共享元素根状态的便捷入口
     *
     * 这些属性让业务组件可以在不知道具体 root scope 的情况下判断是否可启用共享元素能力
     */
    public companion object {

        /**
         * 当前组合树是否位于 [SharedElementTransitionLayout] 内
         *
         * 用于业务 API 做安全降级：可用时创建共享元素，不可用时直接绘制普通内容
         */
        public val isAvailable: Boolean
            @Composable
            get() = LocalSharedElementTransitionState.current == SharedElementTransitionState.Available

        /**
         * 当前共享元素根是否正在执行 shared transition
         *
         * 可用于业务 UI 在动画期间调整 zIndex、点击态或占位绘制，但不应作为是否注册
         * shared element 的条件；注册应保持稳定
         */
        public val isTransitionActive: Boolean
            @Composable
            get() = isAvailable && LocalSharedElementTransitionScope.current?.isTransitionActive == true
    }
}

/**
 * [SharedElementTransitionScope] 从组合中访问 [SharedElementTransitionScope]，
 * 并将其作为接收者提供给 [content]然后 [content] 可以使用
 * [SharedElementTransitionScope] 创建标准的共享元素或共享边界过渡
 *
 * 该函数适合在页面内部局部打开 receiver scope，避免到处显式传递
 * [LocalSharedElementTransitionScope.currentRequired]
 *
 * @param content 要附加 [SharedElementTransitionScope] 的可组合函数
 */
@Composable
public fun SharedElementTransitionScope(
    sharedElementTransitionScope: SharedElementTransitionScope =
        LocalSharedElementTransitionScope.currentRequired,
    content: @Composable SharedElementTransitionScope.() -> Unit,
) {
    sharedElementTransitionScope.content()
}

/**
 * [ProvideAnimatedTransitionScope] 将 [animatedVisibilityScope] 设置为给定的 [animatedScope]，
 * 以便 [content] 中的布局可以从 [SharedElementTransitionScope] 访问
 * 如果没有父级 [SharedElementTransitionScope] 是 [SharedElementTransitionState.Available]，
 * 则内容正常显示
 *
 * 这不是共享元素根；它只是在已有根 scope 上追加一个动画层级典型调用方：
 *
 * - NavEntry decorator 注册 [AnimatedScope.Navigation]
 * - Overlay host 注册 [AnimatedScope.Overlay]
 * - Persistent scaffold 注册 [AnimatedScope.PersistentScaffold]
 *
 * @param animatedScope 要注册的层级键
 * @param animatedVisibilityScope 当前层级对应的 Compose 动画作用域
 * @param content 读取增强后 [SharedElementTransitionScope] 的内容
 */
@Composable
public fun ProvideAnimatedTransitionScope(
    animatedScope: AnimatedScope,
    animatedVisibilityScope: AnimatedVisibilityScope,
    content: @Composable (SharedElementTransitionScope?) -> Unit,
) {
    if (SharedElementTransitionScope.isAvailable) {
        val parent = LocalSharedElementTransitionScope.currentRequired
        val scope =
            remember(parent) { SharedElementTransitionScopeImpl(parent) }
                .apply { setScope(animatedScope, animatedVisibilityScope) }
        CompositionLocalProvider(LocalSharedElementTransitionScope provides scope) { content(scope) }
    } else {
        content(null)
    }
}

/**
 * [SharedElementTransitionScope] 的 [SharedTransitionScope] 提供器
 * 这应该由 [SharedElementTransitionLayout] 设置
 */
public val LocalSharedElementTransitionScope:
        ProvidableCompositionLocal<SharedElementTransitionScope?> =
    compositionLocalOf {
        null
    }

/**
 * 从当前 CompositionLocal 中获取非空 [SharedElementTransitionScope]
 *
 * 适用于调用方明确要求处于 [SharedElementTransitionLayout] 内部的场景
 */
public val ProvidableCompositionLocal<SharedElementTransitionScope?>.currentRequired:
        SharedElementTransitionScope
    @Composable
    get() = checkNotNull(current) { "No SharedElementTransitionScope provided" }

/**
 * 在 [AnimatedScope.Overlay] 和 [AnimatedScope.Navigation] 之间选择当前更合适的动画作用域
 *
 * Overlay 可见性变化时，overlay 内的元素应优先使用 overlay scope；否则页面内元素应使用
 * navigation scope这里根据 overlay scope 的 [EnterExitState] 判断是否应该把共享元素
 * 绑定到 overlay 动画，避免同一个元素在 overlay 退场/入场时突然切换到页面 scope
 */
public fun SharedElementTransitionScope.findActiveAnimatedScope(): AnimatedVisibilityScope? {
    val scope = findAnimatedScope(Overlay) ?: return findAnimatedScope(Navigation)

    val current = scope.transition.currentState
    val target = scope.transition.targetState
    /**
     * overlay 正在退场、入场或保持退出态时都继续使用 overlay scope，避免共享元素在过渡中途
     * 切到页面导航 scope
     */
    return when {
        current == EnterExitState.Visible && target == EnterExitState.PostExit ||
                target == EnterExitState.PostExit && current == EnterExitState.PostExit ||
                current == EnterExitState.PostExit && target == EnterExitState.Visible -> scope

        else -> findAnimatedScope(Navigation)
    }
}

/**
 * 获取当前活跃共享元素动画作用域，找不到时抛出异常
 *
 * 适用于调用方明确要求必须处于 Navigation 或 Overlay 动画环境中的场景
 */
public fun SharedElementTransitionScope.requireActiveAnimatedScope(): AnimatedVisibilityScope =
    checkNotNull(findActiveAnimatedScope()) {
        "No AnimatedVisibilityScope found for active shared element"
    }

/**
 * [SharedElementTransitionScope] 实现，委托给提供的 [SharedTransitionScope]
 * 此实现允许设置 [AnimatedScope]
 *
 * 该实现可以包裹另一个 [SharedElementTransitionScope]，形成“父 scope + 当前层级覆盖”的
 * 链式结构查找动画作用域时先查当前对象，再回退到 parent，因此多个 decorator 可以逐层
 * 增强同一个共享元素根
 */
internal data class SharedElementTransitionScopeImpl(
    private val sharedTransitionScope: SharedTransitionScope
) : SharedElementTransitionScope, SharedTransitionScope by sharedTransitionScope {

    private val parentScope = sharedTransitionScope as? SharedElementTransitionScope
    private val animatedVisibilityScopes = mutableStateMapOf<AnimatedScope, AnimatedVisibilityScope>()

    private val hasLayoutCoordinatesState = mutableStateOf(false)

    override var hasLayoutCoordinates: Boolean
        get() = parentScope?.hasLayoutCoordinates ?: hasLayoutCoordinatesState.value
        internal set(value) {
            hasLayoutCoordinatesState.value = value
        }

    /** 注册某个动画层级对应的 [AnimatedVisibilityScope] */
    fun setScope(key: AnimatedScope, value: AnimatedVisibilityScope) {
        animatedVisibilityScopes[key] = value
    }

    override fun availableScopes(): Set<AnimatedScope> {
        return animatedVisibilityScopes.keys + (parentScope?.availableScopes() ?: emptySet())
    }

    override fun findAnimatedScope(key: AnimatedScope): AnimatedVisibilityScope? {
        return animatedVisibilityScopes[key] ?: parentScope?.findAnimatedScope(key)
    }
}
