package com.baimsg.common.coroutines

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Create by Baimsg on 2025/2/7
 *
 */
public data class AppCoroutineDispatchers(
    val io: CoroutineDispatcher,
    val databaseWrite: CoroutineDispatcher,
    val databaseRead: CoroutineDispatcher,
    val computation: CoroutineDispatcher,
    val main: CoroutineDispatcher,
)