package com.baimsg.ui.composable.themed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.ktx.theme.center
import com.baimsg.ui.ktx.theme.color
import com.baimsg.ui.ktx.theme.medium

/**
 * Create by Baimsg on 2024/2/7
 *
 **/

@Composable
public fun TextButton(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    TextButton(
        text = text,
        modifier = modifier,
        enabled = enabled,
        containerColor = if (primary) MaterialTheme.colorScheme.primary else Color.Transparent,
        contentColor = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
        onClick = onClick
    )
}

@Composable
public fun TextButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = Color.Transparent,
    contentColor: Color = MaterialTheme.colorScheme.primary,
    shape: Shape = 12.dp.roundedShape,
    onClick: () -> Unit,
) {
    val textColor = when {
        !enabled -> MaterialTheme.colorScheme.outline
        else -> contentColor
    }

    BasicText(
        text = text,
        style = MaterialTheme.typography.titleMedium.medium.center.color(textColor),
        modifier = modifier
            .clip(shape)
            .background(
                color = containerColor,
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp)
    )
}
