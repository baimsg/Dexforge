package com.dokar.sonner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.dp
import com.dokar.sonner.theme.colorsOf
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Provides default values used by the toaster and toasts.
 */
public object ToasterDefaults {
    /**
     * Short toast duration, which is 2000ms.
     */
    public val DurationShort: Duration = 2000.milliseconds

    /**
     * Short toast duration, which is 4000ms.
     */
    public val DurationDefault: Duration = 4000.milliseconds

    /**
     * Long toast duration, which is 8000ms.
     */
    public val DurationLong: Duration = 8000.milliseconds

    /**
     * The default toast shape.
     */
    public val Shape: Shape = RoundedCornerShape(8.dp)

    internal val Elevation = 12.dp
    internal val ShadowAmbientColor = Color.Gray
    internal val DarkShadowAmbientColor = Color.Black
    internal val ShadowSpotColor = Color.Gray
    internal val DarkShadowSpotColor = Color.Black

    internal const val ENTER_TRANSITION_DURATION = 300
    internal const val EXIT_TRANSITION_DURATION = 255

    private val IconSize = 20.dp

    private val ActionButtonShape = RoundedCornerShape(4.dp)

    /**
     * The icon slot that displays an icon for toasts that have a different type than [ToastType.Normal].
     */
    @Composable
    public fun iconSlot(toast: Toast) {
        val contentColor = LocalToastContentColor.current
        when (toast.type) {
            ToastType.Normal -> {}
            ToastType.Success -> {
                Box(modifier = Modifier.padding(end = 16.dp)) {
                    Image(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Success",
                        modifier = Modifier.size(IconSize),
                        colorFilter = ColorFilter.tint(contentColor),
                    )
                }
            }

            ToastType.Info -> {
                Box(modifier = Modifier.padding(end = 16.dp)) {
                    Image(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Info",
                        modifier = Modifier.size(IconSize),
                        colorFilter = ColorFilter.tint(contentColor),
                    )
                }
            }

            ToastType.Warning -> {
                Box(modifier = Modifier.padding(end = 16.dp)) {
                    Image(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning",
                        modifier = Modifier.size(IconSize),
                        colorFilter = ColorFilter.tint(contentColor),
                    )
                }
            }

            ToastType.Error -> {
                Box(modifier = Modifier.padding(end = 16.dp)) {
                    Image(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Error",
                        modifier = Modifier.size(IconSize),
                        colorFilter = ColorFilter.tint(contentColor),
                    )
                }
            }
        }
    }

    /**
     * The message slot that calls [toString] on the toast message and displays the result.
     */
    @Composable
    public fun messageSlot(toast: Toast) {
        val contentColor = LocalToastContentColor.current
        BasicText(toast.message.toString(), color = { contentColor })
    }

    /**
     * The action slot that supports [TextToastAction].
     */
    @Composable
    public fun actionSlot(toast: Toast) {
        when (val action = toast.action) {
            null -> {}

            is TextToastAction -> {
                ActionButton(
                    onClick = { action.onClick(toast) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    BasicText(action.text, color = { Color.White })
                }
            }

            else -> throw IllegalStateException(
                "Please provide a custom action slot to " +
                        "display this type: ${action::class.simpleName}"
            )
        }
    }

    @Composable
    internal fun contentColor(toast: Toast, richColors: Boolean, darkTheme: Boolean): Color {
        val type = if (richColors) toast.type else ToastType.Normal
        return colorsOf(type, darkTheme).content
    }

    @Composable
    internal fun border(toast: Toast, richColors: Boolean, darkTheme: Boolean): BorderStroke {
        val type = if (richColors) toast.type else ToastType.Normal
        val color = colorsOf(type, darkTheme).border
        return BorderStroke(
            width = 0.8.dp,
            brush = SolidColor(color),
        )
    }

    @Composable
    internal fun background(toast: Toast, richColors: Boolean, darkTheme: Boolean): Brush {
        val type = if (richColors) toast.type else ToastType.Normal
        return SolidColor(colorsOf(type, darkTheme).background)
    }

    @Composable
    private fun ActionButton(
        onClick: () -> Unit,
        modifier: Modifier = Modifier,
        contentPadding: PaddingValues = PaddingValues(0.dp),
        content: @Composable RowScope.() -> Unit,
    ) {
        Row(
            modifier
                .defaultMinSize(
                    minWidth = 64.dp,
                )
                .background(color = Color.Black, shape = ActionButtonShape)
                .clickable { onClick() }
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
