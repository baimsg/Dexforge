@file:Suppress("unused")

package com.baimsg.datastore.di

import android.app.Application
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.baimsg.datastore.DataStoreMaker
import com.baimsg.datastore.DataStorePathProducer
import com.baimsg.datastore.qualifier.AppFilterDataStore
import com.baimsg.datastore.qualifier.ThemeDataStore
import com.baimsg.datastore.qualifier.UserDataStore
import com.baimsg.datastore.serializer.AppFilterSerializer
import com.baimsg.datastore.serializer.ThemeSerializer
import com.baimsg.model.apps.AppFilter
import com.baimsg.model.theme.Theme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import okio.Path.Companion.toPath
import org.koin.core.annotation.ComponentScan
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Qualifier
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2026/3/17
 * 
 */
@Module
@Configuration("data")
@ComponentScan("com.baimsg.datastore")
internal object DataStoreModule {

    @Singleton
    internal fun provideDataStorePathProducer(application: Application): DataStorePathProducer {
        return DataStorePathProducer { fileName ->
            application.baseContext.dataStoreFile(fileName).path
        }
    }

    @Singleton
    @Qualifier(ThemeDataStore::class)
    internal fun provideThemeDataStore(dataStoreMaker: DataStoreMaker): DataStore<Theme> {
        return dataStoreMaker.createDataStore(ThemeSerializer)
    }

    @Singleton
    @Qualifier(AppFilterDataStore::class)
    internal fun provideAppFilterDataStore(dataStoreMaker: DataStoreMaker): DataStore<AppFilter> {
        return dataStoreMaker.createDataStore(AppFilterSerializer)
    }

    @Singleton
    @Qualifier(UserDataStore::class)
    internal fun provideUserDataStore(pathProducer: DataStorePathProducer): DataStore<Preferences> {
        return createUserDataStore(dataStorePathProducer = pathProducer)
    }

    private const val DATA_STORE_PREFERENCES_DATASTORE_FILE_NAME: String = "user.preferences_pb"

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
