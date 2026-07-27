package com.baimsg.data.apps

import androidx.datastore.core.DataStore
import com.baimsg.datastore.base.BaseDataStore
import com.baimsg.datastore.qualifier.AppFilterDataStore
import com.baimsg.model.apps.AppFilter
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Qualifier
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2025/12/12
 *
 */
@Singleton
public class AppFilterDataSource(
    @Provided
    @Qualifier(AppFilterDataStore::class) private val dataStore: DataStore<AppFilter>,
) : BaseDataStore<AppFilter>(source = dataStore) {

    public suspend fun save(transformer: suspend (AppFilter) -> AppFilter) {
        dataStore.updateData(transformer)
    }
}
