package com.baimsg.common.ktx.coroutines

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Create by Baimsg on 2023/4/25
 * 计时器
 **/
public interface TimerJob {
    public val millisLeft: StateFlow<Long?>
    public fun cancel()
}

public fun CoroutineScope.timer(
    delayMillis: Long,
    onSchedule: (Long?) -> Unit = {},
    onCompletion: (Throwable?) -> Unit,
): TimerJob {
    val millisLeft = MutableStateFlow<Long?>(delayMillis)
    val job = launch {
        while (isActive && millisLeft.value != null) {
            delay(1000)
            millisLeft.emit(millisLeft.value?.minus(1000)?.takeIf { it > 0 }.also(onSchedule))
        }
    }
    val disposableHandle = job.invokeOnCompletion {
        onCompletion(it)
    }

    return object : TimerJob {
        override val millisLeft: StateFlow<Long?>
            get() = millisLeft.asStateFlow()

        override fun cancel() {
            millisLeft.value = null
            disposableHandle.dispose()
            job.cancel()
        }
    }

}