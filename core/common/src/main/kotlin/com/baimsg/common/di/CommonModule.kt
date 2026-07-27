@file:Suppress("unused")

package com.baimsg.common.di

import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.coroutines.ApplicationCoroutineScope
import com.baimsg.common.data.defaultJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2026/3/17
 *
 */
@Module
@Configuration("data")
internal object CommonModule {

    @Singleton
    internal fun provideJson(): Json = defaultJson()

    @Singleton
    internal fun provideAppCoroutineDispatchers(): AppCoroutineDispatchers =
        AppCoroutineDispatchers(
            io = Dispatchers.IO,
            databaseWrite = Dispatchers.IO.limitedParallelism(1),
            databaseRead = Dispatchers.IO.limitedParallelism(4),
            computation = Dispatchers.Main,
            main = Dispatchers.Default,
        )

    @Singleton
    internal fun provideApplicationCoroutineScope(dispatchers: AppCoroutineDispatchers): ApplicationCoroutineScope {
        return CoroutineScope(dispatchers.main + SupervisorJob())
    }
}