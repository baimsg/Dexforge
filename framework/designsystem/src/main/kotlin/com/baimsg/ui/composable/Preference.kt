package com.baimsg.ui.composable

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuItemColors
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme

@Composable
public inline fun <reified T : Enum<T>> EnumOption(
    name: String,
    currentValue: T,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    noinline formatter: (T) -> String = { it.toString() },
    titleStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    subtitleStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    noinline onValueChanged: (T) -> Unit,
): Unit = Option(
    name = name,
    values = enumValues<T>().toList(),
    currentValue = currentValue,
    modifier = modifier,
    enabled = enabled,
    formatter = formatter,
    titleStyle = titleStyle,
    subtitleStyle = subtitleStyle,
    onValueChanged = onValueChanged
)

@Composable
public fun <T> Option(
    name: String,
    values: List<T>,
    currentValue: T,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    formatter: (T) -> String = { it.toString() },
    titleStyle: TextStyle = MaterialTheme.typography.bodyLarge,
    subtitleStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    onValueChanged: (T) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .alpha(if (enabled) 1f else .68f)
            .clickable(enabled = enabled) { expanded = true }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = name,
            style = titleStyle
        )
        Row {
            Text(
                text = formatter(currentValue),
                style = subtitleStyle
            )
            DropdownMenu(
                containerColor = MaterialTheme.colorScheme.surface,
                expanded = expanded,
                shape = 8.dp.roundedShape,
                onDismissRequest = { expanded = false }) {
                values.forEach { value ->
                    DropdownMenuItem(
                        colors = MenuItemColors(
                            textColor = MaterialTheme.colorScheme.onSurface,
                            leadingIconColor = MaterialTheme.colorScheme.primary,
                            trailingIconColor = MaterialTheme.colorScheme.onSurface,
                            disabledTextColor = MaterialTheme.colorScheme.outline,
                            disabledLeadingIconColor = MaterialTheme.colorScheme.outline,
                            disabledTrailingIconColor = MaterialTheme.colorScheme.outline
                        ),
                        text = {
                            Text(text = formatter(value))
                        },
                        onClick = {
                            onValueChanged(value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}


@Composable
public fun SwitchPreference(
    checked: Boolean,
    onCheckClicked: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = onCheckClicked,
    beforeControl: (@Composable () -> Unit)? = null,
    summaryOff: String? = null,
    summaryOn: String? = null,
) {
    Preference(
        title = title,
        summary = {
            if (summaryOff != null && summaryOn != null) {
                AnimatedContent(checked) { target ->
                    Text(text = if (target) summaryOn else summaryOff)
                }
            } else if (summaryOff != null) {
                Text(text = summaryOff)
            }
        },
        onClick = onClick,
        control = {
            beforeControl?.invoke()

            Switch(
                checked = checked, onCheckedChange = {}
            )
        },
        modifier = modifier,
    )
}

@Composable
public fun Preference(
    title: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    summary: (@Composable () -> Unit)? = null,
    control: (@Composable RowScope.() -> Unit)? = null,
) {
    Surface(
        modifier = modifier,
        color = Color.Transparent,
        onClick = { onClick?.invoke() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                )

                if (summary != null) {
                    ProvideTextStyle(
                        MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    ) {
                        summary()
                    }
                }
            }

            control?.invoke(this)
        }
    }
}

@Composable
public fun PreferenceHeader(
    title: String,
    modifier: Modifier = Modifier,
    tonalElevation: Dp = 0.dp,
    color: Color = MaterialTheme.colorScheme.surface
) {
    Surface(modifier = modifier, color = color, tonalElevation = tonalElevation) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 4.dp),
        )
    }
}

@Composable
public fun PreferenceDivider() {
    HorizontalDivider(
        Modifier.padding(horizontal = 16.dp),
        color = MaterialTheme.colorScheme.outline
    )
}

@MultiThemePreviews
@Composable
private fun PreferencePreview() {
    DexforgePreviewTheme {
        var dark by remember { mutableStateOf(false) }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
        ) {
            PreferenceHeader("主题")
            PreferenceDivider()
            Preference("选择配色", onClick = {})
            SwitchPreference(checked = dark, onCheckClicked = {
                dark = dark.not()
            }, title = "深色模式")
            Option("测试", values = listOf("星期1", "星期2"), "星期1") { }
        }
    }
}