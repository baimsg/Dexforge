package com.baimsg.data.apps

import androidx.datastore.core.DataStore
import com.baimsg.datastore.base.BaseDataStore
import com.baimsg.datastore.qualifier.AppFilterDataStore
import com.baimsg.model.apps.AppFilter
import dev.zacsweers.metro.Inject

/**
 * Create by Baimsg on 2025/12/12
 *
 */
@Inject
public class AppFilterDataSource(
    @AppFilterDataStore private val dataStore: DataStore<AppFilter>,
) : BaseDataStore<AppFilter>(source = dataStore) {

    public suspend fun save(transformer: suspend (AppFilter) -> AppFilter) {
        dataStore.updateData(transformer)
    }
}
