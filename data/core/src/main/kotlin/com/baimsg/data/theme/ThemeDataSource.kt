package com.baimsg.data.theme

import androidx.datastore.core.DataStore
import com.baimsg.datastore.base.BaseDataStore
import com.baimsg.datastore.qualifier.ThemeDataStore
import com.baimsg.model.theme.Theme
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Qualifier
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2025/11/13
 *
 */
@Singleton
public class ThemeDataSource(
    @Provided
    @Qualifier(ThemeDataStore::class) private val dataStore: DataStore<Theme>,
) : BaseDataStore<Theme>(source = dataStore) {

    public suspend fun save(transform: suspend (Theme) -> Theme) {
        dataStore.updateData(transform)
    }

}
