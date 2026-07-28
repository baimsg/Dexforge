package com.baimsg.ui.composable

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.baimsg.common.strings.CommonStrings
import com.baimsg.ui.composable.themed.TextButton
import com.baimsg.ui.theme.DexforgeTheme

/**
 * Create by Baimsg on 2025/4/20
 *
 */
public fun <T : Any> LazyListScope.bindPagingAppendState(pagingItems: LazyPagingItems<T>) {
    when (pagingItems.loadState.append) {
        is LoadState.Error -> {
            item {
                LoadMoreError {
                    pagingItems.retry()
                }
            }

        }

        is LoadState.Loading -> {
            item {
                LoadingMore()
            }
        }

        else -> {
            item {
                LoadMoreEnd()
            }
        }
    }
}

@SuppressLint("ComposeUnstableReceiver")
public fun <T : Any> LazyGridScope.bindPagingAppendState(pagingItems: LazyPagingItems<T>) {
    when (pagingItems.loadState.append) {
        is LoadState.Error -> {
            item(
                span = { GridItemSpan(this.maxLineSpan) },
            ) {
                LoadMoreError {
                    pagingItems.retry()
                }
            }
        }

        is LoadState.Loading -> {
            item(
                span = { GridItemSpan(this.maxLineSpan) },
            ) {
                LoadingMore()
            }
        }

        else -> {
            item(
                span = { GridItemSpan(this.maxLineSpan) },
            ) {
                LoadMoreEnd()
            }
        }
    }
}

@Composable
internal fun LoadingMore() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Loading(
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = CommonStrings.Loading.asString(),
            style = DexforgeTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}

@Composable
internal fun LoadMoreError(onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TextButton(onClick = onClick, text = CommonStrings.Retry.asString(), primary = true)
    }
}

@Composable
internal fun LoadMoreEnd() {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = CommonStrings.NoMore.asString(),
            style = DexforgeTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 8.dp)
        )

    }
}