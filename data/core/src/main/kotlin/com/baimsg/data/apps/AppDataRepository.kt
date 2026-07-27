package com.baimsg.data.apps

import com.baimsg.model.AppInfo
import com.baimsg.model.AppSettings
import com.baimsg.model.CustomHookRule
import com.baimsg.model.DialogInterceptionRule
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
     * 获取全部的应用列表
     */
    public fun getAllApp(loadSettings: Boolean): Flow<List<AppInfo>>

    /**
     * 根据包名获取数据
     * @param packageName 包名
     */
    public fun getApp(packageName: String): Flow<AppInfo?>

    /**
     * 获取App设置
     */
    public fun getAppSettings(packageName: String): Flow<AppSettings?>

    /**
     * 更新App设置
     */
    public suspend fun updateAppSettings(appSettings: AppSettings)

    /**
     * 观察自定义 Hook 规则列表
     */
    public fun observeCustomHookRules(packageName: String): Flow<List<CustomHookRule>>

    /**
     * 观察自定义 Hook 规则
     */
    public fun observeCustomHookRule(id: Long): Flow<CustomHookRule?>

    /**
     * 保存自定义 Hook 规则
     */
    public suspend fun upsertCustomHookRule(rule: CustomHookRule)

    /**
     * 删除自定义 Hook 规则
     */
    public suspend fun deleteCustomHookRule(id: Long)

    /**
     * 观察弹窗拦截规则列表
     */
    public fun observeDialogInterceptionRules(packageName: String): Flow<List<DialogInterceptionRule>>

    /**
     * 观察弹窗拦截规则
     */
    public fun observeDialogInterceptionRule(id: Long): Flow<DialogInterceptionRule?>

    /**
     * 保存弹窗拦截规则
     */
    public suspend fun upsertDialogInterceptionRule(rule: DialogInterceptionRule)

    /**
     * 删除弹窗拦截规则
     */
    public suspend fun deleteDialogInterceptionRule(id: Long)

}
