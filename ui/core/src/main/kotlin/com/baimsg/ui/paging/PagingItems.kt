package com.baimsg.ui.paging

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisallowComposableCalls
import androidx.compose.runtime.retain.retain
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import kotlinx.coroutines.flow.Flow

@Composable
public fun <T : Any> rememberPagingItems(
    key: String? = null,
    block: @DisallowComposableCalls () -> Flow<PagingData<T>>,
): LazyPagingItems<T> {
    val viewModel = viewModel { PagingViewModel() }
    return retain(key) {
        block().cachedIn(viewModel.viewModelScope)
    }.collectAsLazyPagingItems()
}

internal class PagingViewModel : ViewModel()
