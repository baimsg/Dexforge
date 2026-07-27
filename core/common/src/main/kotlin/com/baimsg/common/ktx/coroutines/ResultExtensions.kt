package com.baimsg.common.ktx.coroutines

import kotlinx.coroutines.CancellationException

/**
 * Create by Baimsg on 2024/11/21
 *
 */
public inline fun <T, R> T.cancellableRunCatching(block: T.() -> R): Result<R> {
    return try {
        Result.success(block())
    } catch (ce: CancellationException) {
        throw ce
    } catch (e: Throwable) {
        Result.failure(e)
    }
}
