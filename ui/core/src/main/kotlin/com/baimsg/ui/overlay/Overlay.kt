package com.baimsg.ui.overlay

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

/**
 * OverlayHost 可用于在其他内容之上 [show] 显示 [overlays][Overlay]（覆盖层）
 * 这对于一次性请求/结果流程非常有用，例如：
 * - 底部工作表（Bottom sheets）
 * - 模态框/对话框（Modals/dialogs）
 * - 工具提示（Tooltips）
 * - 全屏接管提示（Full-screen takeover prompts）
 * - 等等
 *
 * 挂起函数 [show] 是泛型类型化的，可以挂起以等待启动的覆盖层的结果
 *
 * [currentOverlayData] 是只读的，可用于观察当前覆盖层数据这通常用于
 * 通过 [LocalOverlayHost] 提供 [OverlayHost] 的地方
 *
 * 在 Android 中，这可以通过 `ContentWithOverlays` 可组合函数管理
 *
 * 为避免意外捕获不必要的状态，建议在 `OverlayHost` 上创建扩展函数，
 * 使用适当的覆盖层和结果类型调用 [show]
 *
 * ```
 * private suspend fun OverlayHost.confirm(message: String): ConfirmationResult {
 *   return show(ConfirmationOverlay(message))
 * }
 * ```
 */
@Stable
@OptIn(ExperimentalSubclassOptIn::class)
@SubclassOptInRequired(ReadOnlyOverlayApi::class)
public interface OverlayHost {
    /**
     * 当前的 [OverlayHostData]，如果没有正在显示的覆盖层则为 null
     *
     * ```
     * val overlayHostData by rememberUpdatedState(overlayHost.currentOverlayData)
     * Box(modifier) {
     *   content() // 常规内容
     *   key(overlayHostData) { overlayHostData?.let { data -> data.overlay.Content(data::finish) } }
     * }
     * ```
     */
    public val currentOverlayData: OverlayHostData<Any>?

    /**
     * 显示给定的 [overlay] 并挂起，直到覆盖层以 [Result] 完成
     * 覆盖层应该_始终_发出结果（即使只是类似 `Result.Dismissed` 的结果），
     * 以便 [OverlayHost] 可以正确清理其 [currentOverlayData]
     *
     * 如果结果中不需要数据，请使用 [Unit] 作为结果类型
     *
     * 此函数应仅从 UI 上下文调用，而不是 presenter，因为覆盖层是 UI 关注点
     */
    public suspend fun <Result : Any> show(overlay: Overlay<Result>): Result
}

/** 返回一个已记忆的 [OverlayHost]，可用于显示覆盖层 */
@Composable
public fun rememberOverlayHost(): OverlayHost = remember { OverlayHostImpl() }

/**
 * [OverlayHost] 的默认实现
 * 使用 [Mutex] 保证同一时间只有一个覆盖层在显示，并实现公平排队
 */
@OptIn(ReadOnlyOverlayApi::class)
private class OverlayHostImpl : OverlayHost {
    /**
     * 一次只能显示一个 [Overlay]由于挂起的 Mutex 是公平队列，
     * 这管理了我们的消息队列，我们不需要手动维护队列
     */
    private val mutex = Mutex()

    /** 观察当前显示的覆盖层数据 */
    override var currentOverlayData: OverlayHostData<Any>? by mutableStateOf(null)
        private set

    /**
     * 显示给定的覆盖层
     * 使用 [withLock] 确保排队逻辑，并使用 [suspendCancellableCoroutine] 挂起直到完成
     */
    override suspend fun <T : Any> show(overlay: Overlay<T>): T =
        mutex.withLock {
            try {
                return suspendCancellableCoroutine { continuation ->
                    @Suppress("UNCHECKED_CAST")
                    currentOverlayData =
                        OverlayHostDataImpl(
                            overlay as Overlay<Any>,
                            continuation as CancellableContinuation<Any>,
                        )
                }
            } finally {
                // 完成或取消后清理数据
                currentOverlayData = null
            }
        }
}

/**
 * 由 [OverlayHost] 管理的数据，用于跟踪当前覆盖层状态
 * 消费者很少需要实现这个！
 */
@Stable
public interface OverlayHostData<Result : Any> {
    /** 当前正在显示的 [Overlay]只读 */
    public val overlay: Overlay<Result>

    /**
     * 调用以使用给定的 [result] 完成当前覆盖层
     * 这应该由管理 [OverlayHost] 的地方调用
     */
    public fun finish(result: Result)
}

/**
 * [OverlayHostData] 的内部实现
 * 
 * @property overlay 正在显示的覆盖层
 * @property continuation 用于在完成时恢复挂起协程的续体
 */
private class OverlayHostDataImpl<T : Any>(
    override val overlay: Overlay<T>,
    private val continuation: CancellableContinuation<T>,
) : OverlayHostData<T> {
    
    /** 恢复挂起的协程并传递结果 */
    override fun finish(result: T) {
        if (continuation.isActive) continuation.resume(result)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as OverlayHostDataImpl<*>

        if (overlay != other.overlay) return false
        if (continuation != other.continuation) return false

        return true
    }

    override fun hashCode(): Int {
        var result = overlay.hashCode()
        result = 31 * result + continuation.hashCode()
        return result
    }
}

/**
 * [OverlayNavigator] 是提供给 [overlays][Overlay] 的简单 API，用于在完成时调用 [finish] 传递结果
 */
@Stable
public fun interface OverlayNavigator<Result : Any> {
    /** 当 [Overlay] 完成时使用 [result] 调用 */
    public fun finish(result: Result)
}

/**
 * [Overlay] 是可通过 [OverlayHost] 在其他内容之上显示的可组合内容
 * 覆盖层通常用于一次性请求/结果流程，通常不应尝试进行任何类型的外部导航
 * 或对应用状态做出任何假设它们应该只在完成时向给定的 `OverlayNavigator` 发出 [Result]
 *
 * 对于常见的覆盖层，创建可重用的通用 `Overlay` 子类型很有用
 * 例如：`BottomSheetOverlay`、`ModalOverlay`、`TooltipOverlay` 等
 */
@Stable
public fun interface Overlay<Result : Any> {
    @Composable
    public fun Content(navigator: OverlayNavigator<Result>)
}

/**
 * 可以动画进入的 [Overlay]，更有趣的是，可以在返回 [Result] _之后_ 动画退出
 * 覆盖层通过其 [enterTransition] 和 [exitTransition] 进行动画，
 * [AnimatedContent] 在 [AnimatedVisibilityScope] 中执行，以便子动画可以与覆盖层动画协调
 */
public abstract class AnimatedOverlay<Result : Any>(
    public val enterTransition: EnterTransition,
    public val exitTransition: ExitTransition,
) : Overlay<Result> {

    @Composable
    @SuppressLint("UnusedContentLambdaTargetStateParameter")
    final override fun Content(navigator: OverlayNavigator<Result>) {
        AnimatedContent(
            targetState = Unit,
            transitionSpec = { EnterTransition.None togetherWith ExitTransition.None },
        ) { _ ->
            AnimatedContent(
                navigator = navigator,
                transitionController = OverlayTransitionController.NoOp
            )
        }
    }

    @Composable
    public abstract fun AnimatedVisibilityScope.AnimatedContent(
        navigator: OverlayNavigator<Result>,
        transitionController: OverlayTransitionController,
    )
}

/**
 * 用于控制覆盖层过渡进度的接口
 *
 * 这允许 [AnimatedOverlay] 对预测性返回手势的进度做出反应
 */
public interface OverlayTransitionController {
    /**
     * 使用过渡的当前进度调用
     *
     * @param progress 0.0 到 1.0 之间的浮点值，其中 1.0 表示过渡已完全进行
     */
    public suspend fun seek(progress: Float)

    /** 当过渡被取消时调用 */
    public suspend fun cancel()

    public companion object {
        /** [OverlayTransitionController] 的空实现 */
        public val NoOp: OverlayTransitionController =
            object : OverlayTransitionController {
                override suspend fun seek(progress: Float) {}

                override suspend fun cancel() {}
            }
    }
}

/** [ProvidableCompositionLocal] 用于在组合树中暴露当前的 [OverlayHost] */
public val LocalOverlayHost: ProvidableCompositionLocal<OverlayHost> = compositionLocalOf {
    error("No OverlayHost provided")
}