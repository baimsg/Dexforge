package com.baimsg.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.baimsg.database.converters.BaseTypeConverter
import com.baimsg.database.daos.AppInfoDao
import com.baimsg.database.model.AppInfoEntity

/**
 * Create by Baimsg on 2023/11/29
 *
 **/
@Database(
    entities = [
        AppInfoEntity::class,
    ],
    version = 1,
    autoMigrations = [
    ],
    exportSchema = true
)
@TypeConverters(BaseTypeConverter::class)
public abstract class DexforgeDatabase : RoomDatabase() {

    public abstract fun appInfoDao(): AppInfoDao

    public fun isClosed(): Boolean = isOpen.not()

}
