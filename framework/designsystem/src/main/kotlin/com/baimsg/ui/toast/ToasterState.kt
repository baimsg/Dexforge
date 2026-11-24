package com.baimsg.ui.toast

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapMerge
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * 创建一个[ToasterState]并记住它.
 *
 * @param onToastDismissed 当任何 Toast 被关闭时，将调用回调.
 */

@Composable
public fun rememberToasterState(
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    onToastDismissed: ((toast: Toast) -> Unit)? = null,
): ToasterState {
    return remember(coroutineScope) {
        ToasterState(
            coroutineScope = coroutineScope,
            onDismissed = onToastDismissed,
        )
    }.also {
        it.onDismissed = onToastDismissed
    }
}

/**
 * Toaster 状态，用于显示和关闭 Toaster.
 *
 * ### Examples:
 *
 * ```kotlin
 * // Show a simple toast
 * val toast = toaster.show("Message")
 *
 * // Show a toast with some parameters
 * toaster.show(
 *     message = "Message",
 *     type = ToastType.Error,
 *     duration = ToasterDefaults.DurationLong,
 * )
 *
 * // Dismiss a toast
 * toaster.dismiss(toast)
 *
 * // Dismiss a toast by id
 * toaster.dismiss(id)
 *
 * // Dismiss all toasts
 * toaster.dismissAll()
 * ```
 */
@Stable
public class ToasterState(
    private val coroutineScope: CoroutineScope,
    internal var onDismissed: ((toast: Toast) -> Unit)? = null,
) {
    private val _toasts = mutableStateListOf<StatefulToast>()
    internal val toasts: List<StatefulToast> = _toasts

    private val jobs = mutableMapOf<Any, Job>()

    /**
     * 从 [Toast] 的参数中显示一个 Toast.
     */
    public fun show(
        message: Any,
        id: Any = System.nanoTime(),
        icon: Any? = null,
        action: Any? = null,
        type: ToastType = ToastType.Normal,
        duration: Duration = ToasterDefaults.DurationDefault,
    ): Toast {
        val toast = Toast(
            id = id,
            icon = icon,
            message = message,
            action = action,
            type = type,
            duration = duration,
        )
        updateOrShow(toast)
        return toast
    }

    /**
     * 显示一个 toast.
     */
    public fun show(toast: Toast) {
        updateOrShow(toast)
    }

    /**
     * 取消一个 toast.
     */
    public fun dismiss(toast: Toast) {
        dismiss(toast.id)
    }

    /**
     * 通过 id 取消 Toast.
     */
    public fun dismiss(id: Any) {
        updateToast(id) {
            if (it.isVisible) it.copy(state = VisibleState.Dismissing) else it
        }
        for ((toastId, job) in jobs) {
            if (toastId == id) {
                job.cancel()
                break
            }
        }
    }

    /**
     * 取消全部 Toast.
     */
    public fun dismissAll() {
        for (i in 0..toasts.lastIndex) {
            updateToast(toasts[i].toast.id) {
                if (it.isVisible) it.copy(state = VisibleState.Dismissing) else it
            }
        }
        jobs.forEach { (_, job) -> job.cancel() }
    }

    /**
     * 更新或者显示一个 Toast
     * @param toast
     */
    private fun updateOrShow(toast: Toast) {
        val index = toasts.indexOfFirst { it.toast.id == toast.id }
        if (index != -1) {
            val updated = toasts[index].copy(toast = toast, state = VisibleState.Visible)
            _toasts[index] = updated
            startToastJob(toast = toast, displayedTime = updated.displayedTime)
        } else {
            _toasts.add(StatefulToast(toast))
            startToastJob(toast = toast, displayedTime = Duration.ZERO)
        }
    }

    /**
     * 开始 Toast 任务
     * @param toast
     * @param displayedTime 显示时间
     */
    private fun startToastJob(toast: Toast, displayedTime: Duration) {
        val id = toast.id
        jobs[id]?.cancel()
        var delayed = displayedTime
        jobs[id] = coroutineScope.launch {
            var delayDuration = toast.duration
            while (isActive) {
                delay(delayDuration)
                delayed += delayDuration
                //始终获取最新时长
                val expectedDuration = toasts.find { it.toast.id == id }
                    ?.toast?.duration
                    ?: toast.duration
                if (delayed >= expectedDuration) {
                    break
                }
                delayDuration = expectedDuration - delayed
            }
            updateToast(id) { it.copy(state = VisibleState.Dismissing) }
        }.also { job ->
            job.invokeOnCompletion {
                updateToast(id) { it.copy(displayedTime = delayed) }
                // 确保从 map 上删除该 job
                if (jobs[id] == job) {
                    jobs.remove(id)
                }
            }
        }
    }

    /**
     * 标记为已关闭
     * @param id
     */
    internal fun markDismissed(id: Any) {
        val index = toasts.indexOfFirst { it.toast.id == id }
        if (index != -1) {
            // 不要直接删除 toast，这会破坏我们的动画！！！
            updateToast(id) { it.copy(state = VisibleState.Dismissed) }
            onDismissed?.invoke(toasts[index].toast)
            if (jobs[id]?.isActive == true) {
                jobs[id]?.cancel()
            }
            clearToastsIfAllDismissed()
        }
    }

    /**
     * 暂停解除计时器
     * @param id
     */
    internal fun pauseDismissTimer(id: Any) {
        val job = jobs[id] ?: return
        job.cancel()
    }

    /**
     * 恢复解除计时器
     * @param id
     */
    internal fun resumeDismissTimer(id: Any) {
        if (jobs[id]?.isActive == true) return
        val statefulToast = toasts.firstOrNull { it.toast.id == id } ?: return
        if (statefulToast.displayedTime >= statefulToast.toast.duration) return
        startToastJob(statefulToast.toast, displayedTime = statefulToast.displayedTime)
    }

    /**
     * 范围内不可见项目
     * @param start 开始索引
     * @param end 结束索引
     */
    internal fun invisibleItemsInRangeFlow(start: Int, end: Int): Flow<Int> {
        fun isOutOfBounds(list: List<*>, start: Int, end: Int): Boolean {
            val indices = list.indices
            return start !in indices || end !in indices
        }

        return snapshotFlow { toasts.map { it.isDismissing || it.isDismissed } }
            .map { list ->
                var count = 0
                if (isOutOfBounds(list, start, end)) {
                    return@map 0
                }
                for (i in start..end) {
                    if (list[i]) {
                        count++
                    }
                }
                count
            }
    }

    /**
     * 更新 Toast
     * @param id 唯一标识
     * @param block
     */
    private inline fun updateToast(id: Any, block: (current: StatefulToast) -> StatefulToast) {
        val index = toasts.indexOfFirst { it.toast.id == id }
        if (index == -1) return
        val current = toasts[index]
        val updated = block(current)
        if (updated != current) {
            _toasts[index] = updated
        }
    }

    /**
     * 解除的 Toast
     */
    internal fun dismissingToastsFlow(): Flow<StatefulToast> {
        return snapshotFlow { toasts.map { it to it.isDismissing } }
            .flatMapMerge { flowOf(*it.toTypedArray()) }
            .filter { it.second }
            .map { it.first }
    }

    /**
     * 如果已经全部解除显示全部清空
     */
    private fun clearToastsIfAllDismissed() {
        if (toasts.all { it.isDismissed }) {
            _toasts.clear()
        }
    }
}

/**
 * 显示的 Toast 封装类
 * @param toast 显示的 Toast
 * @param state 显示状态
 * @param displayedTime 显示时间
 */
internal data class StatefulToast(
    val toast: Toast,
    val state: VisibleState = VisibleState.Visible,
    val displayedTime: Duration = Duration.ZERO,
    var hasEntered: Boolean = false,
) {
    val isVisible get() = state == VisibleState.Visible
    val isDismissing get() = state == VisibleState.Dismissing
    val isDismissed get() = state == VisibleState.Dismissed
}

/**
 * 显示状态
 */
internal enum class VisibleState {
    Visible,
    Dismissing,
    Dismissed,
}
