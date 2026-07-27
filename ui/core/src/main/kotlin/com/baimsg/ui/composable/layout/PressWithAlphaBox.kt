package com.baimsg.ui.composable.layout

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha

/**
 * Create by Baimsg on 2024/3/2
 *
 **/
@Composable
public fun PressWithAlphaBox(
    modifier: Modifier = Modifier,
    enable: Boolean = true,
    pressAlpha: Float = 0.5f,
    disableAlpha: Float = 0.5f,
    contentAlignment: Alignment = Alignment.Center,
    propagateMinConstraints: Boolean = false,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onDoubleClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }

    val isPressed by interactionSource.collectIsPressedAsState()

    Box(
        modifier = Modifier
            .alpha(
                when {
                    !enable -> disableAlpha
                    isPressed -> pressAlpha
                    else -> 1f
                }
            )
            .combinedClickable(
                enabled = enable,
                onLongClick = onLongClick,
                onDoubleClick = onDoubleClick,
                interactionSource = interactionSource,
                indication = null
            ) {
                onClick?.invoke()
            }
            .then(modifier),
        contentAlignment = contentAlignment,
        propagateMinConstraints = propagateMinConstraints,
        content = content)
}
