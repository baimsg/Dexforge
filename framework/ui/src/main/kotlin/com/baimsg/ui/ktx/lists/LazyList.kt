@file:Suppress("NOTHING_TO_INLINE")

package com.baimsg.ui.ktx.lists

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridItemScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp

/**
 * Create by Baimsg on 2024/11/13
 *
 */
public suspend fun LazyGridState.smoothScrollToTop() {
    if (firstVisibleItemIndex > layoutInfo.visibleItemsInfo.size) {
        scrollToItem(layoutInfo.visibleItemsInfo.size)
    }
    animateScrollToItem(0)
}

public suspend fun LazyListState.smoothScrollToTop() {
    if (firstVisibleItemIndex > layoutInfo.visibleItemsInfo.size) {
        scrollToItem(layoutInfo.visibleItemsInfo.size)
    }
    animateScrollToItem(0)
}

public inline fun LazyListScope.itemSpacer(height: Dp) {
    item {
        Spacer(
            Modifier
                .height(height)
                .fillParentMaxWidth(),
        )
    }
}

public inline fun LazyGridScope.itemSpacer(height: Dp) {
    fullSpanItem {
        Spacer(
            Modifier
                .height(height)
                .fillMaxWidth(),
        )
    }
}

public inline fun LazyGridScope.fullSpanItem(
    key: Any? = null,
    contentType: Any? = null,
    noinline content: @Composable LazyGridItemScope.() -> Unit,
) {
    item(
        key = key,
        span = { GridItemSpan(maxLineSpan) },
        contentType = contentType,
        content = content,
    )
}

public inline fun LazyStaggeredGridScope.fullSpanItem(
    key: Any? = null,
    contentType: Any? = null,
    noinline content: @Composable LazyStaggeredGridItemScope.() -> Unit,
) {
    item(
        key = key,
        span = StaggeredGridItemSpan.FullLine,
        contentType = contentType,
        content = content,
    )
}
