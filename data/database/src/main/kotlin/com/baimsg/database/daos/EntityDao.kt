package com.baimsg.database.daos

import androidx.paging.PagingSource
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Transaction
import androidx.room.Update
import com.baimsg.database.model.BaseEntity
import com.baimsg.database.model.PaginatedEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull

/**
 * Create by Baimsg on 2024/3/10
 *
 **/
public abstract class BaseDao<E : BaseEntity> {

    /**
     * 插入一个实体
     * @param entity 实体
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract suspend fun insert(entity: E): Long

    /**
     * 插入多个实体
     * @param entity 实体
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract suspend fun insertAll(vararg entity: E)

    /**
     * 插入实体集合
     * @param entities 实体集合
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    public abstract suspend fun insertAll(entities: List<E>): List<Long>

    /**
     * 更新实体
     * @param entity 实体
     */
    @Update
    public abstract suspend fun update(entity: E)

    /**
     * 执行事务
     * @param tx 事务函数
     */
    @Transaction
    public open suspend fun withTransaction(tx: suspend () -> Unit): Unit = tx()

    /**
     * 更新或插入实体  不需要重写
     * @param entity 实体
     */
    @Update
    public suspend fun updateOrInsert(entity: E) {
        val entry = observeEntriesByIdOrNull(entity.getIdentifier()).firstOrNull()
        if (entry == null) {
            insert(entity)
        } else update(entity)
    }

    /**
     * 更新或者插入多个实体  不需要重写
     * @param entities 实体集合
     */
    @Transaction
    public open suspend fun updateOrInsert(entities: List<E>) {
        entities.forEach {
            updateOrInsert(it)
        }
    }

    /**
     * 删除实体 不需要重写
     * @param entity 实体
     */
    @Delete
    public abstract suspend fun delete(entity: E): Int

    /**
     * 根据id删除实体 需要子类实现
     * @param id id
     */
    public abstract suspend fun deleteById(id: String): Int

    /**
     * 删除所有实体 需要子类实现
     */
    public abstract suspend fun deleteAll(): Int

    /**
     * 获取所有实体 需要子类实现
     * @return Flow数据
     */
    @Transaction
    public abstract fun observeEntries(): Flow<List<E>>

    /**
     * 获取数据 需要子类实现
     * @return paging数据
     */
    @Transaction
    public abstract fun pagingSourceEntries(): PagingSource<Int, E>

    /**
     * 根据条件获取数据 需要子类实现
     * @param count 总数
     * @param offset 偏移位置
     */
    @Transaction
    public abstract fun observeEntries(count: Int, offset: Int): Flow<List<E>>

    /**
     * 根据id获取数据 需要子类实现
     * @param id id
     */
    @Transaction
    public abstract fun observeEntriesById(id: String): Flow<E>


    /**
     * 根据id获取数据 需要子类实现
     * @param id id
     */
    @Transaction
    public abstract fun observeEntriesByIdOrNull(id: String): Flow<E?>


    /**
     * 根据id列表获取数据 需要子类实现
     * @param ids id列表
     */
    @Transaction
    public abstract fun observeEntriesById(ids: List<String>): Flow<List<E>>

    /**
     * 获取数据数量 需要子类实现
     */
    public abstract suspend fun count(): Int

    /**
     * 获取数据数量 需要子类实现
     * @return flow
     */
    public abstract fun observeCount(): Flow<Int>
}


public abstract class EntityDao<Params : Any, E : BaseEntity> : BaseDao<E>() {

    /**
     * 根据参数获取数据
     * @param params 参数
     * @return flow
     */
    public abstract fun observeEntries(params: Params): Flow<List<E>>

    /**
     * 根据参数获取数据
     * @param params 参数
     * @return PagingSource
     */
    public abstract fun pagingSourceEntries(params: Params): PagingSource<Int, E>

    /**
     * 参数对应数据数量
     * @param params 参数
     */
    public abstract suspend fun count(params: Params): Int

    /**
     * 根据参数删除对应数据
     * @param params
     */
    public abstract suspend fun delete(params: Params): Int

    /**
     * 更新数据参数
     * @param params 删除参数
     * @param entity 插入实体
     */
    @Transaction
    public open suspend fun update(params: Params, entity: E) {
        delete(params)
        insert(entity)
    }
}


public abstract class PaginatedEntryDao<Params : Any, E : PaginatedEntity> : EntityDao<Params, E>() {

    /**
     * 根据参数和页码获取数据
     * @param params 参数
     * @param page 页码
     * @return Flow
     */
    @Transaction
    public abstract fun observeEntries(params: Params, page: Int): Flow<List<E>>

    /**
     * 根据参数和页码获取数据
     * @param params 参数
     * @param page 页码
     * @return PagingSource
     */
    @Transaction
    public abstract fun pagingSourceEntries(params: Params, page: Int): PagingSource<Int, E>

    /**
     * 删除数据
     * @param params 参数
     * @param page 页码
     */
    @Transaction
    public abstract suspend fun delete(params: Params, page: Int): Int


    /**
     * 参数对应数据数量
     * @param params 参数
     * @param page 页码
     *
     */
    public abstract suspend fun count(params: Params, page: Int): Int

    /**
     * 更新数据
     */
    @Transaction
    public open suspend fun update(id: String, entity: E) {
        deleteById(id)
        insert(entity)
    }

    /**
     * 更新数据
     */
    @Transaction
    public open suspend fun update(params: Params, page: Int, entities: List<E>) {
        delete(params, page)
        insertAll(entities)
    }

    /**
     * Inserts given entities if it doesn't exist already in database.
     * This is little dirty because entity ids are not actually primary keys.
     */
    @Transaction
    public open suspend fun insertMissing(entities: List<E>) {
        val existingIds =
            observeEntriesById(entities.map { it.getIdentifier() }).first()
                .map { it.getIdentifier() }
                .toSet()
        insertAll(entities.filterNot { entity -> existingIds.contains(entity.getIdentifier()) })
    }

}
