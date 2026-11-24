package com.baimsg.datastore.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Create by Baimsg on 2025/12/14
 *
 */
public abstract class BaseDataStore<T>(public open val source: DataStore<T>) {
    public fun get(): T = runBlocking { source.data.first() }

    public fun flow(): Flow<T> = source.data

    @Composable
    public fun collectAsState(
        context: CoroutineContext = EmptyCoroutineContext,
    ): State<T> = flow().collectAsState(initial = remember(source) { get() }, context = context)
}

public interface BasePreferenceDataStore<T> {
    public val data: Flow<T?>
    public fun get(): T?
    public suspend fun set(value: T?)
    public suspend fun collect(collector: FlowCollector<T?>)

    @Composable
    public fun collectAsState(): State<T?>

    @Composable
    public fun <R> collectAsState(transform: (value: T?) -> R): State<R>
}