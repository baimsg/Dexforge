@file:Suppress("NOTHING_TO_INLINE")

package com.baimsg.ui.ktx.paging

import androidx.paging.CombinedLoadStates
import androidx.paging.LoadState
import com.baimsg.ui.UiMessage

public inline fun CombinedLoadStates.appendErrorOrNull(): UiMessage? {
    return (append as? LoadState.Error)?.let {
        UiMessage.Error(
            message = it.error.message ?: "",
            error = it.error
        )
    }
}

public inline fun CombinedLoadStates.prependErrorOrNull(): UiMessage? {
    return (prepend as? LoadState.Error)?.let {
        UiMessage.Error(
            message = it.error.message ?: "",
            error = it.error
        )
    }
}

public inline fun CombinedLoadStates.refreshErrorOrNull(): UiMessage? {
    return (refresh as? LoadState.Error)?.let {
        UiMessage.Error(
            message = it.error.message ?: "",
            error = it.error
        )
    }
}
