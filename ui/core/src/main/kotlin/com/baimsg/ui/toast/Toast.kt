package com.baimsg.ui.toast

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.time.Duration

/**
 * Create by Baimsg on 2024/11/5
 *
 * 表示 Toaster 显示的吐司的类.
 *
 * @param message toast 的消息内容.会调用[toString]来显示.
 * @param id toast 的 ID.
 * @param icon 可选的吐司图标.可以是任意类型，若要显示它，必须为 [Toaster] 设置自定义图标槽.
 * @param action 与 toast 关联的可选操作.如果设置了 [TextToastAction] 的任何操作，则必须为 [Toaster] 设置自定义操作槽.
 * @param type Toast 的类型，由 [ToastType] 指定.
 * @param duration 显示 Toast 的时长.
 */
@Immutable
public class Toast(
    public val message: Any,
    public val id: Any = System.nanoTime(),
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
 * 每个 Toast 的宽度策略.
 */
@Immutable
public class ToastWidthPolicy(
    public val min: Dp = Dp.Unspecified,
    public val max: Dp = 380.dp,
    public val fillMaxWidth: Boolean = true,
)

/**
 * 包含 [text] 字段和 [onClick] 回调的操作.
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
 * Toast 类型.
 */
public enum class ToastType {
    Normal, Success, Info, Warning, Error,
}