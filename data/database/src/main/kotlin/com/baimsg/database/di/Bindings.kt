@file:Suppress("unused")

package com.baimsg.database.di

import android.app.Application
import androidx.room.Room
import com.baimsg.database.DexforgeDatabase
import com.baimsg.database.daos.AppInfoDao
import com.baimsg.database.migrations.DebuggingMigrations
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn

/**
 * Create by Baimsg on 2026/3/17
 *
 */
@BindingContainer
public object DatabaseBindings {

    @SingleIn(AppScope::class)
    @Provides
    internal fun provideDexforgeDatabase(application: Application): DexforgeDatabase {
        return Room.databaseBuilder(
            application.baseContext,
            DexforgeDatabase::class.java,
            "debugging-database"
        )
            .addMigrations(*DebuggingMigrations.MIGRATIONS)
            .fallbackToDestructiveMigrationOnDowngrade(false)
            .build()
    }

    @SingleIn(AppScope::class)
    @Provides
    internal fun AppInfoDao(dexforgeDatabase: DexforgeDatabase): AppInfoDao =
        dexforgeDatabase.appInfoDao()
}
