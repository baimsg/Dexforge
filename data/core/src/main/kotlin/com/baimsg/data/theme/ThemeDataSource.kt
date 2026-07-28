package com.baimsg.data.theme

import androidx.datastore.core.DataStore
import com.baimsg.datastore.base.BaseDataStore
import com.baimsg.datastore.qualifier.ThemeDataStore
import com.baimsg.model.theme.Theme
import dev.zacsweers.metro.Inject

/**
 * Create by Baimsg on 2025/11/13
 *
 */
@Inject
public class ThemeDataSource(
    @ThemeDataStore private val dataStore: DataStore<Theme>,
) : BaseDataStore<Theme>(source = dataStore) {

    public suspend fun save(transform: suspend (Theme) -> Theme) {
        dataStore.updateData(transform)
    }

}
