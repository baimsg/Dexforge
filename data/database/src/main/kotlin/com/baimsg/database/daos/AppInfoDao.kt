package com.baimsg.database.daos

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Query
import com.baimsg.database.model.AppInfoEntity
import kotlinx.coroutines.flow.Flow

/**
 * Create by Baimsg on 2025/2/13
 *
 */
@Dao
public abstract class AppInfoDao : BaseDao<AppInfoEntity>() {

    @Query("DELETE FROM apps WHERE package_name = :id")
    abstract override suspend fun deleteById(id: String): Int

    @Query("DElETE FROM apps")
    abstract override suspend fun deleteAll(): Int

    @Query("SELECT * FROM apps")
    abstract override fun observeEntries(): Flow<List<AppInfoEntity>>

    @Query("SELECT * FROM apps")
    abstract override fun pagingSourceEntries(): PagingSource<Int, AppInfoEntity>

    @Query(
        """
        SELECT * FROM apps 
        LIMIT :count 
        OFFSET :offset
    """
    )
    abstract override fun observeEntries(count: Int, offset: Int): Flow<List<AppInfoEntity>>

    @Query("SELECT * FROM apps WHERE package_name = :id")
    abstract override fun observeEntriesById(id: String): Flow<AppInfoEntity>

    @Query("SELECT * FROM apps WHERE package_name = :id")
    abstract override fun observeEntriesByIdOrNull(id: String): Flow<AppInfoEntity?>

    @Query("SELECT * FROM apps WHERE package_name IN (:ids)")
    abstract override fun observeEntriesById(ids: List<String>): Flow<List<AppInfoEntity>>

    @Query("SELECT COUNT(*) FROM apps")
    abstract override suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM apps")
    abstract override fun observeCount(): Flow<Int>

    @Query("UPDATE apps SET feature_flags = :featureFlags WHERE package_name = :packageName")
    public abstract fun updateFeatureFlags(packageName: String, featureFlags: Int)

}