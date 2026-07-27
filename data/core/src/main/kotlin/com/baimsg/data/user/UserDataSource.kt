package com.baimsg.data.user

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.baimsg.datastore.base.PreferencesDataStore
import com.baimsg.datastore.qualifier.UserDataStore
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Qualifier
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2025/11/24
 *
 */
@Singleton
public class UserDataSource(
    @Provided
    @Qualifier(UserDataStore::class) dataStore: DataStore<Preferences>,
) {
    public val doneTutorial: PreferencesDataStore<Boolean> =
        PreferencesDataStore(dataStore, DONE_TUTORIAL_KEY, false)
    public val initializedApps: PreferencesDataStore<Boolean> =
        PreferencesDataStore(dataStore, INITIALIZED_APPS_KEY, false)

    public val applicationLanguage: PreferencesDataStore<String> =
        PreferencesDataStore(dataStore, APPLICATION_LANGUAGE_KEY, null)


    private companion object {
        val DONE_TUTORIAL_KEY = booleanPreferencesKey("DONE_TUTORIAL_KEY")
        val INITIALIZED_APPS_KEY = booleanPreferencesKey("INITIALIZED_APPS_KEY")
        val APPLICATION_LANGUAGE_KEY = stringPreferencesKey("APPLICATION_LANGUAGE_KEY")
    }
}
