package com.baimsg.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import android.util.Log
import com.slack.circuit.runtime.CircuitUiEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive

/**
 * Create by Baimsg on 2024/12/16
 *
 */
@Composable
public inline fun <E : CircuitUiEvent> wrapEventSink(
    crossinline eventSink: CoroutineScope.(E) -> Unit,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
): (E) -> Unit = { event ->
    if (coroutineScope.isActive) {
        coroutineScope.eventSink(event)
    } else {
        Log.i("EventSink", "Received event, but CoroutineScope is no longer active.", IllegalStateException())
    }
}