@file:Suppress("unused")

package com.baimsg.ui.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.ui.ktx.lists.smoothScrollToTop
import com.baimsg.ui.ktx.painter.asPainterOrNull
import com.baimsg.ui.theme.DexforgeTheme
import kotlinx.coroutines.launch

/**
 * Create by Baimsg on 2024/1/17
 *
 **/
@Composable
public fun BoxScope.FloatingActionsContainerWithScrollToTop(
    lazyGridState: LazyGridState,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    data: Any? = null,
    onClick: () -> Unit = {},
) {
    val transitionState = remember {
        MutableTransitionState<ScrollingInfo?>(ScrollingInfo())
    }.apply { targetState = if (visible) lazyGridState.scrollingInfo() else null }

    FloatingActions(
        transitionState = transitionState,
        onScrollToTop = lazyGridState::smoothScrollToTop,
        modifier = modifier,
        data = data,
        onClick = onClick
    )
}

@Composable
public fun BoxScope.FloatingActionsContainerWithScrollToTop(
    lazyListState: LazyListState,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    data: Any? = null,
    onClick: () -> Unit = {},
) {
    val transitionState = remember {
        MutableTransitionState<ScrollingInfo?>(ScrollingInfo())
    }.apply { targetState = if (visible) lazyListState.scrollingInfo() else null }

    FloatingActions(
        transitionState = transitionState,
        onScrollToTop = lazyListState::smoothScrollToTop,
        modifier = modifier,
        data = data,
        onClick = onClick
    )
}

@ExperimentalAnimationApi
@Composable
public fun BoxScope.FloatingActionsContainerWithScrollToTop(
    scrollState: ScrollState,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
    data: Any? = null,
    onClick: () -> Unit = {},
) {
    val transitionState = remember {
        MutableTransitionState<ScrollingInfo?>(ScrollingInfo())
    }.apply { targetState = if (visible) scrollState.scrollingInfo() else null }

    FloatingActions(
        transitionState = transitionState, modifier = modifier, data = data, onClick = onClick
    )
}

@Composable
public fun BoxScope.FloatingActions(
    transitionState: MutableTransitionState<ScrollingInfo?>,
    modifier: Modifier = Modifier,
    onScrollToTop: (suspend () -> Unit)? = null,
    data: Any? = null,
    onClick: () -> Unit = {},
) {
    val transition = rememberTransition(transitionState, "")


    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
            .align(Alignment.BottomEnd)
            .padding(end = 16.dp)
    ) {
        onScrollToTop?.let {
            transition.AnimatedVisibility(
                visible = { it?.isScrollingDown == false && it.isFar },
                enter = slideInVertically(tween(500, if (data == null) 0 else 100)) { it },
                exit = slideOutVertically(tween(500, 0)) { it },
            ) {
                val coroutineScope = rememberCoroutineScope()
                SmallFloatingActionButton(
                    containerColor = DexforgeTheme.colorScheme.tertiaryContainer,
                    contentColor = DexforgeTheme.colorScheme.onTertiaryContainer,
                    onClick = {
                        if (transition.targetState?.isScrollingDown == false && transition.targetState?.isFar == true) {
                            coroutineScope.launch {
                                onScrollToTop()
                            }
                        }
                    }, modifier = Modifier
                        .padding(bottom = 16.dp)
                ) {
                    Icon(imageVector = DebuggingIcons.ArrowUpward, contentDescription = "")
                }
            }
        }

        data?.let {
            transition.AnimatedVisibility(
                visible = { it?.isScrollingDown == false },
                enter = slideInVertically(tween(500, 0)) { it },
                exit = slideOutVertically(tween(500, 100)) { it },
            ) {
                FloatingActionButton(
                    containerColor = DexforgeTheme.colorScheme.tertiaryContainer,
                    contentColor = DexforgeTheme.colorScheme.onTertiaryContainer,
                    onClick = {
                        if (transition.targetState?.isScrollingDown == false && transition.targetState?.isFar == true) {
                            onClick()
                        }
                    }, modifier = Modifier
                        .padding(bottom = 16.dp)
                ) {
                    data.asPainterOrNull()?.let { painter ->
                        Icon(painter, contentDescription = null)
                    }

                    if (data is String) {
                        Text(text = data, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

public data class ScrollingInfo(
    val isScrollingDown: Boolean = false,
    val isFar: Boolean = false,
)

@Composable
public fun LazyListState.scrollingInfo(): ScrollingInfo {
    var previousIndex by remember(this) {
        mutableIntStateOf(firstVisibleItemIndex)
    }

    var previousScrollOffset by remember(this) {
        mutableIntStateOf(firstVisibleItemScrollOffset)
    }

    return remember(this) {
        derivedStateOf {
            val isScrollingDown = if (previousIndex == firstVisibleItemIndex) {
                firstVisibleItemScrollOffset > previousScrollOffset
            } else {
                firstVisibleItemIndex > previousIndex
            }

            val isFar = firstVisibleItemIndex > layoutInfo.visibleItemsInfo.size

            previousIndex = firstVisibleItemIndex
            previousScrollOffset = firstVisibleItemScrollOffset

            ScrollingInfo(isScrollingDown, isFar)
        }
    }.value
}

@Composable
public fun LazyGridState.scrollingInfo(): ScrollingInfo {
    var previousIndex by remember(this) {
        mutableIntStateOf(firstVisibleItemIndex)
    }

    var previousScrollOffset by remember(this) {
        mutableIntStateOf(firstVisibleItemScrollOffset)
    }

    return remember(this) {
        derivedStateOf {
            val isScrollingDown = if (previousIndex == firstVisibleItemIndex) {
                firstVisibleItemScrollOffset > previousScrollOffset
            } else {
                firstVisibleItemIndex > previousIndex
            }

            val isFar = firstVisibleItemIndex > layoutInfo.visibleItemsInfo.size

            previousIndex = firstVisibleItemIndex
            previousScrollOffset = firstVisibleItemScrollOffset

            ScrollingInfo(isScrollingDown, isFar)
        }
    }.value
}

@Composable
public fun ScrollState.scrollingInfo(): ScrollingInfo {
    var previousValue by remember(this) {
        mutableIntStateOf(value)
    }

    return remember(this) {
        derivedStateOf {
            val isScrollingDown = value > previousValue

            previousValue = value

            ScrollingInfo(isScrollingDown, false)
        }
    }.value
}