package com.baimsg.ui.paging

import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems

public val <T : Any> LazyPagingItems<T>.isEmptyData: Boolean
    get() =
        loadState.refresh is LoadState.NotLoading && loadState.append.endOfPaginationReached &&
            loadState.source.append.endOfPaginationReached &&
            itemCount == 0

public val <T : Any> LazyPagingItems<T>.isLoadedData: Boolean
    get() =
        loadState.source.refresh is LoadState.NotLoading &&
            (
                loadState.mediator == null || requireNotNull(
                    loadState.mediator,
                ).refresh is LoadState.NotLoading
                )

public fun <T : Any> LazyPagingItems<T>.indexOf(op: (T?) -> Boolean): Int {
    for (i in 0..<itemCount) {
        if (op(get(i))) {
            return i
        }
    }
    return -1
}

public val CombinedLoadStates.isLoading: Boolean
    get() = refresh is LoadState.Loading
