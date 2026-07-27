package com.baimsg.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope

public typealias EventFlow<T> = MutableSharedFlow<T>

@Composable
public fun <T> retainEventFlow(): EventFlow<T> {
    return retain {
        MutableSharedFlow(extraBufferCapacity = 20)
    }
}

@Composable
public fun <EVENT> EventEffect(
    eventFlow: EventFlow<EVENT>,
    block: suspend CoroutineScope.(EVENT) -> Unit,
) {
    SafeLaunchedEffect(eventFlow) {
        supervisorScope {
            eventFlow.collect { event ->
                launch {
                    block(event)
                }
            }
        }
    }
}

@Composable
internal fun SafeLaunchedEffect(key: Any?, block: suspend CoroutineScope.() -> Unit) {
    val composeEffectErrorHandler = LocalComposeEffectErrorHandler.current
    val currentBlock by rememberUpdatedState(block)
    LaunchedEffect(key) {
        runCatching {
            currentBlock()
        }.onFailure {
            ensureActive()
            composeEffectErrorHandler.emit(it)
        }
    }
}

internal interface ComposeEffectErrorHandler {
    suspend fun emit(throwable: Throwable)
}

internal val LocalComposeEffectErrorHandler = staticCompositionLocalOf<ComposeEffectErrorHandler> {
    object : ComposeEffectErrorHandler {
        override suspend fun emit(throwable: Throwable) {
            throwable.printStackTrace()
        }
    }
}
