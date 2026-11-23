package com.dokar.sonner

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration

/**
 * Class representing a toast to be displayed by the Toaster.
 *
 * @param message The message content of the toast. [toString] will be called for displaying.
 * @param id Id for the toast.
 * @param icon Optional icon for the toast. It can be any type, to display it, a custom
 * icon slot must be set for the [Toaster].
 * @param action Optional action associated with the toast. If any action than [TextToastAction]
 * is set, a custom action slot must be set for the [Toaster].
 * @param type Type of the toast, specified by [ToastType].
 * @param duration Duration for which the toast should be displayed.
 */
@Immutable
public class Toast(
    public val message: Any,
    public val id: Any = currentNanoTime(),
    public val icon: Any? = null,
    public val action: Any? = null,
    public val type: ToastType = ToastType.Normal,
    public val duration: Duration = ToasterDefaults.DurationDefault,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is Toast) return false

        if (id != other.id) return false
        if (icon != other.icon) return false
        if (message != other.message) return false
        if (action != other.action) return false
        if (type != other.type) return false
        if (duration != other.duration) return false

        return true
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + (icon?.hashCode() ?: 0)
        result = 31 * result + message.hashCode()
        result = 31 * result + (action?.hashCode() ?: 0)
        result = 31 * result + type.hashCode()
        result = 31 * result + duration.hashCode()
        return result
    }
}

/**
 * The width policy for each toast.
 */
@Immutable
public class ToastWidthPolicy(
    public val min: Dp = Dp.Unspecified,
    public val max: Dp = 380.dp,
    public val fillMaxWidth: Boolean = true,
)

/**
 * The action that contains a [text] field and a [onClick] callback.
 */
@Immutable
public class TextToastAction(
    public val text: String,
    public val onClick: (toast: Toast) -> Unit,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is TextToastAction) return false

        if (text != other.text) return false
        if (onClick != other.onClick) return false

        return true
    }

    override fun hashCode(): Int {
        var result = text.hashCode()
        result = 31 * result + onClick.hashCode()
        return result
    }
}

/**
 * Toast types.
 */
public enum class ToastType {
    Normal,
    Success,
    Info,
    Warning,
    Error,
}