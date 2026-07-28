package com.baimsg.ui.ktx.modifier

import androidx.compose.foundation.Indication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.debugInspectorInfo
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * Create by Baimsg on 2024/11/13
 *
 */

public fun Modifier.pressable(
    onPress: () -> Unit = {},
    onCancel: () -> Unit = {},
    onRelease: () -> Unit = {},
    indication: Indication? = null
): Modifier = this.composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        if (isPressed) onPress() else onCancel()
    }

    this.clickable(
        interactionSource = interactionSource,
        indication = indication,
        onClick = onRelease
    )
}

public fun Modifier.noIndicationClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = composed {
    clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        onClick = onClick,
        role = role,
        indication = null,
        interactionSource = remember { MutableInteractionSource() },
    )
}

public fun Modifier.throttleClick(
    timeout: Int = 250,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = this.composed(
    inspectorInfo = debugInspectorInfo {
        name = "throttleClick"
        properties["timeout"] = timeout
        properties["enabled"] = enabled
        properties["onClickLabel"] = onClickLabel
        properties["role"] = role
        properties["onClick"] = onClick
    }
) {
    val throttleHandler = remember(timeout) { ThrottleHandler(timeout) }
    Modifier.clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = { throttleHandler.process(onClick) }
    )
}

public fun Modifier.throttleClick(
    interactionSource: MutableInteractionSource,
    indication: Indication?,
    timeout: Int = 250,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = this.composed(
    inspectorInfo = debugInspectorInfo {
        name = "throttleClick"
        properties["timeout"] = timeout
        properties["enabled"] = enabled
        properties["onClickLabel"] = onClickLabel
        properties["role"] = role
        properties["onClick"] = onClick
        properties["indication"] = indication
        properties["interactionSource"] = interactionSource
    }
) {
    val throttleHandler = remember(timeout) { ThrottleHandler(timeout) }
    Modifier.clickable(
        interactionSource = interactionSource,
        indication = indication,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = { throttleHandler.process(onClick) }
    )
}

public fun Modifier.throttleNoIndicationClick(
    timeout: Int = 250,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = this.composed {
    throttleClick(
        interactionSource = remember {
            MutableInteractionSource()
        },
        indication = null,
        timeout = timeout,
        enabled = enabled,
        onClick = onClick
    )
}

public fun Modifier.debounceClick(
    timeout: Int = 250,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = this.composed(
    inspectorInfo = debugInspectorInfo {
        name = "debounceClick"
        properties["timeout"] = timeout
        properties["enabled"] = enabled
        properties["onClickLabel"] = onClickLabel
        properties["role"] = role
        properties["onClick"] = onClick
    }
) {
    val coroutineScope = rememberCoroutineScope()
    val debounceHandler = remember(timeout) { DebounceHandler(coroutineScope, timeout) }
    Modifier.clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = { debounceHandler.process(onClick) }
    )
}

public fun Modifier.debounceClick(
    interactionSource: MutableInteractionSource,
    indication: Indication?,
    timeout: Int = 250,
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    onClick: () -> Unit,
): Modifier = this.composed(
    inspectorInfo = debugInspectorInfo {
        name = "debounceClick"
        properties["timeout"] = timeout
        properties["enabled"] = enabled
        properties["onClickLabel"] = onClickLabel
        properties["role"] = role
        properties["onClick"] = onClick
        properties["indication"] = indication
        properties["interactionSource"] = interactionSource
    }
) {
    val coroutineScope = rememberCoroutineScope()
    val debounceHandler = remember(timeout) { DebounceHandler(coroutineScope, timeout) }
    Modifier.clickable(
        interactionSource = interactionSource,
        indication = indication,
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        onClick = { debounceHandler.process(onClick) }
    )
}

public fun Modifier.debounceNoIndicationClick(
    timeout: Int = 250,
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = this.composed {
    debounceClick(
        interactionSource = remember {
            MutableInteractionSource()
        },
        indication = null,
        timeout = timeout,
        enabled = enabled,
        onClick = onClick
    )
}

internal class ThrottleHandler(private val timeout: Int = 200) {

    private var last: Long = 0

    fun process(event: () -> Unit) {
        val now = System.nanoTime()
        if (now - last > timeout) {
            event.invoke()
            last = now
        }
    }
}

internal class DebounceHandler(
    private val coroutineScope: CoroutineScope,
    private val timeout: Int = 200,
) {
    private var job: Job? = null

    fun process(event: () -> Unit) {
        job?.cancel()
        job = coroutineScope.launch {
            delay(timeout.toLong().milliseconds)
            event.invoke()
        }
    }
}
