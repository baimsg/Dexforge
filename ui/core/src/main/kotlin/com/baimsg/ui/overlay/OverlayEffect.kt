package com.baimsg.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.CoroutineScope
import kotlin.coroutines.CoroutineContext

/**
 * 使用当前的 [OverlayHost] 调用给定的 [block]（如果覆盖层可用）
 * 如果覆盖层 [不可用][OverlayState.UNAVAILABLE]，则调用 [fallback] 可组合函数代替
 *
 * [block] 在给定的 [keys] 的 [LaunchedEffect] 内执行，并将当前的 [OverlayHost]作为唯一参数传递
 * 调用者应在此 block 内调用 [OverlayHost.show]
 *
 * @see [OverlayHost.show]
 */
@Composable
public fun OverlayEffect(
    vararg keys: Any?,
    fallback: (@Composable () -> Unit)? = null,
    block: suspend OverlayScope.() -> Unit,
) {
    if (LocalOverlayState.current == OverlayState.UNAVAILABLE) {
        fallback?.invoke()
    } else {
        val host = LocalOverlayHost.current
        LaunchedEffect(host, *keys) {
            val scope = OverlayScopeImpl(host, coroutineContext)
            scope.block()
        }
    }
}

/**
 * 一个专用的作用域接口，结合了 [OverlayHost] 和 [CoroutineScope]
 * 这允许在 [OverlayEffect] 的 block 中直接调用 [show] 并启动协程
 */
@OptIn(ReadOnlyOverlayApi::class)
public interface OverlayScope : OverlayHost, CoroutineScope

/**
 * [OverlayScope] 的私有实现，通过委托模式包装 [OverlayHost]
 * 
 * @property host 被委托的 [OverlayHost] 实例
 * @property coroutineContext 该作用域使用的协程上下文
 */
@OptIn(ReadOnlyOverlayApi::class)
private class OverlayScopeImpl(host: OverlayHost, override val coroutineContext: CoroutineContext) :
    OverlayScope, OverlayHost by host