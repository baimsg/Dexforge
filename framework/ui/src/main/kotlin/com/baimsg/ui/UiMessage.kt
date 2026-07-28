package com.baimsg.ui

import com.baimsg.ui.toast.TextToastAction
import com.baimsg.ui.toast.Toast
import com.baimsg.ui.toast.ToastType
import kotlin.time.Duration

/**
 * Create by Baimsg on 2024/11/5
 *
 */


public sealed interface UiMessage {
    public val id: Long

    public data class Normal(
        val message: String,
        override val id: Long = System.nanoTime(),
    ) : UiMessage

    public data class Success(
        val message: String,
        override val id: Long = System.nanoTime(),
    ) : UiMessage

    public data class Info(
        val message: String,
        override val id: Long = System.currentTimeMillis(),
    ) : UiMessage

    public data class Warning(
        val message: String,
        override val id: Long = System.currentTimeMillis(),
    ) : UiMessage

    public data class Error(
        val message: String,
        override val id: Long = System.currentTimeMillis(),
        val error: Throwable? = null,
    ) : UiMessage
}

public fun UiMessage.toToast(onDismiss: (toast: Toast) -> Unit): Toast = when (this) {

    is UiMessage.Normal -> Toast(
        id = id,
        message = message,
        type = ToastType.Normal,
        action = TextToastAction(text = "Dismiss", onClick = onDismiss),
    )

    is UiMessage.Info -> Toast(
        id = id,
        message = message,
        type = ToastType.Info,
        action = TextToastAction(text = "Dismiss", onClick = onDismiss),
    )

    is UiMessage.Success -> Toast(
        id = id,
        message = message,
        type = ToastType.Success,
        action = TextToastAction(text = "Dismiss", onClick = onDismiss),
    )

    is UiMessage.Warning -> Toast(
        id = id,
        message = message,
        type = ToastType.Warning,
        action = TextToastAction(text = "Dismiss", onClick = onDismiss),
    )

    is UiMessage.Error -> Toast(
        id = id,
        message = message,
        type = ToastType.Error,
        duration = Duration.INFINITE,
        action = TextToastAction(text = "Dismiss", onClick = onDismiss),
    )


}