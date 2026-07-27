package com.baimsg.ui.paging

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.paging.compose.LazyPagingItems
import com.baimsg.ui.layout.animateMainContentPaddingValues
import com.baimsg.ui.layout.plus
import com.baimsg.ui.theme.DexforgeTheme

public sealed class LazyPagingColumn {
    public abstract val columns: GridCells

    public data object List : LazyPagingColumn() {
        override val columns: GridCells.Fixed = GridCells.Fixed(1)
    }

    public data object ListMedium : LazyPagingColumn() {
        override val columns: GridCells.Adaptive = GridCells.Adaptive(500.dp)
    }

    public data class Grid(val minSize: Int) : LazyPagingColumn() {
        override val columns: GridCells.Adaptive = GridCells.Adaptive(minSize.dp)
    }
}

@Composable
public fun <T : Any> LazyPagingColumn(
    lazyPagingItems: LazyPagingItems<T>,
    type: LazyPagingColumn,
    modifier: Modifier = Modifier,
    autoPadding: Boolean = true,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(),
    fillWidth: Boolean = type is LazyPagingColumn.List,
    key: ((index: Int) -> Any)? = null,
    contentType: (index: Int) -> Any? = { type },
    itemContent: @Composable (LazyGridItemScope.(index: Int, item: T) -> Unit),
) {
    val padding = if (autoPadding) {
        animateMainContentPaddingValues(type == LazyPagingColumn.List).value
    } else {
        PaddingValues()
    }
    LazyVerticalGrid(
        columns = type.columns,
        state = state,
        contentPadding = contentPadding.plus(padding),
        verticalArrangement = if (fillWidth) {
            Arrangement.Top
        } else {
            Arrangement.spacedBy(
                DexforgeTheme.dimension.padding,
            )
        },
        horizontalArrangement = Arrangement.spacedBy(DexforgeTheme.dimension.padding),
        modifier = modifier,
    ) {
        items(
            count = lazyPagingItems.itemCount,
            key = key,
            contentType = contentType,
        ) { index ->
            lazyPagingItems[index]?.let {
                itemContent(index, it)
            }
        }
    }
}
