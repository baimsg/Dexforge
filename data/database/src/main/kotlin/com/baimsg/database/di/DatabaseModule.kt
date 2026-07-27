@file:Suppress("unused")

package com.baimsg.database.di

import android.app.Application
import androidx.room.Room
import com.baimsg.database.DexforgeDatabase
import com.baimsg.database.daos.AppInfoDao
import com.baimsg.database.migrations.DebuggingMigrations
import org.koin.core.annotation.Configuration
import org.koin.core.annotation.Module
import org.koin.core.annotation.Singleton

/**
 * Create by Baimsg on 2026/3/17
 *
 */
@Module
@Configuration("data")
internal object DatabaseModule {

    @Singleton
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

    @Singleton
    internal fun AppInfoDao(dexforgeDatabase: DexforgeDatabase): AppInfoDao =
        dexforgeDatabase.appInfoDao()

}
