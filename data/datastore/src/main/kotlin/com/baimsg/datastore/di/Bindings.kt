package com.baimsg.datastore.di

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.coroutines.ApplicationCoroutineScope
import com.baimsg.common.data.defaultJson
import com.baimsg.datastore.DataStoreMaker
import com.baimsg.datastore.DataStorePathProducer
import com.baimsg.datastore.qualifier.AppFilterDataStore
import com.baimsg.datastore.qualifier.ThemeDataStore
import com.baimsg.datastore.qualifier.UserDataStore
import com.baimsg.datastore.serializer.AppFilterSerializer
import com.baimsg.datastore.serializer.ThemeSerializer
import com.baimsg.model.apps.AppFilter
import com.baimsg.model.theme.Theme
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.serialization.json.Json
import okio.Path.Companion.toPath

/**
 * Create by Baimsg on 2026/7/28
 *
 */
@BindingContainer
public object DataStoreBindings {
    private const val DATA_STORE_PREFERENCES_DATASTORE_FILE_NAME: String = "user.preferences_pb"

    @SingleIn(AppScope::class)
    @Provides
    internal fun provideDataStorePathProducer(application: Application): DataStorePathProducer {
        return DataStorePathProducer { fileName ->
            application.baseContext.dataStoreFile(fileName).path
        }
    }

    @ThemeDataStore
    @SingleIn(AppScope::class)
    @Provides
    internal fun provideThemeDataStore(dataStoreMaker: DataStoreMaker): DataStore<Theme> {
        return dataStoreMaker.createDataStore(ThemeSerializer)
    }

    @AppFilterDataStore
    @SingleIn(AppScope::class)
    @Provides
    internal fun provideAppFilterDataStore(dataStoreMaker: DataStoreMaker): DataStore<AppFilter> {
        return dataStoreMaker.createDataStore(AppFilterSerializer)
    }

    @UserDataStore
    @SingleIn(AppScope::class)
    @Provides
    internal fun provideUserDataStore(pathProducer: DataStorePathProducer): DataStore<Preferences> {
        return createUserDataStore(dataStorePathProducer = pathProducer)
    }

    @Provides
    @SingleIn(AppScope::class)
    internal fun provideJson(): Json = defaultJson()


    @Provides
    @SingleIn(AppScope::class)
    internal fun provideAppCoroutineDispatchers(): AppCoroutineDispatchers =
        AppCoroutineDispatchers(
            io = Dispatchers.IO,
            databaseWrite = Dispatchers.IO.limitedParallelism(1),
            databaseRead = Dispatchers.IO.limitedParallelism(4),
            computation = Dispatchers.Main,
            main = Dispatchers.Default,
        )

    @Provides
    @SingleIn(AppScope::class)
    internal fun provideApplicationCoroutineScope(dispatchers: AppCoroutineDispatchers): ApplicationCoroutineScope {
        return CoroutineScope(dispatchers.main + SupervisorJob())
    }

    private fun createUserDataStore(dataStorePathProducer: DataStorePathProducer): DataStore<Preferences> {
        return PreferenceDataStoreFactory.createWithPath(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            migrations = emptyList(),
            scope = CoroutineScope(Dispatchers.IO),
            produceFile = {
                dataStorePathProducer.producePath(DATA_STORE_PREFERENCES_DATASTORE_FILE_NAME)
                    .toPath()
            },
        )
    }
}