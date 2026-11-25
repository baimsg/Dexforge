package com.baimsg.data.apps

import com.baimsg.model.AppInfo
import kotlinx.coroutines.flow.Flow

/**
 * Create by Baimsg on 2025/2/26
 *
 */
public interface AppDataRepository {
    /**
     * 插入应用实体数据对象
     * @param apps
     */
    public suspend fun insertApp(vararg apps: AppInfo)

    /**
     * 插入应用根据包名
     * @param packageNames 包名
     */
    public suspend fun insertApp(vararg packageNames: String)

    /**
     * 删除实体数据根据包名
     * @param packageName 包名
     */
    public suspend fun deleteApp(packageName: String)

    /**
     * 删除全部应用列表
     */
    public suspend fun deleteAllApp()

    /**
     * 获取已缓存的应用总数
     */
    public suspend fun count(): Int

    /**
     * 获取全部的应用列表
     */
    public fun getAllApp(loadSettings: Boolean): Flow<List<AppInfo>>

    /**
     * 根据包名获取数据
     * @param packageName 包名
     */
    public fun getApp(packageName: String): Flow<AppInfo?>

}
