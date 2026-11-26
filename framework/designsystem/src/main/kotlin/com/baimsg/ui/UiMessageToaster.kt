package com.baimsg.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.baimsg.ui.compositionlocal.LocalBottomNavigationBarsPadding
import com.baimsg.ui.theme.DexforgeTheme
import com.baimsg.ui.toast.ToastDismissPause
import com.baimsg.ui.toast.Toaster
import com.baimsg.ui.toast.listenMany
import com.baimsg.ui.toast.rememberToasterState

/**
 * Create by Baimsg on 2024/11/21
 *
 */
@Composable
public fun UiMessageToaster(
    messages: List<UiMessage>,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = DexforgeTheme.isDarkTheme,
    onRemoveMessage: (id: Long) -> Unit,
) {
    val toaster = rememberToasterState(
        onToastDismissed = { onRemoveMessage(it.id as Long) },
    )

    val currentMessages by rememberUpdatedState(messages)

    val density = LocalDensity.current
    val bottomNavPadding = LocalBottomNavigationBarsPadding.current.calculateBottomPadding()
    val systemBottomBar = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val toastBottomOffset = maxOf(bottomNavPadding, systemBottomBar) + 12.dp

    LaunchedEffect(toaster) {
        // 监听 State<List<UiMessage>> 的变化并映射到 toasts
        toaster.listenMany {
            currentMessages.map { message ->
                message.toToast(onDismiss = { onRemoveMessage(message.id) })
            }
        }
    }

    Toaster(
        state = toaster,
        modifier = modifier,
        richColors = true,
        darkTheme = darkTheme,
        contentColor = { MaterialTheme.colorScheme.primary },
        background = {
            SolidColor(MaterialTheme.colorScheme.secondaryContainer)
        },
        border = {
            BorderStroke(
                width = 0.8.dp,
                brush = SolidColor(MaterialTheme.colorScheme.error),
            )
        },
//        iconSlot = {
//
//        },
//        messageSlot = {
//
//        },
        actionSlot = {

        },
        offset = IntOffset(
            x = 0,
            y = with(density) { -toastBottomOffset.roundToPx() },
        ), dismissPause = ToastDismissPause.OnNotFront
    )
}
