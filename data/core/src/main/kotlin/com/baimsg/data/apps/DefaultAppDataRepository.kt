package com.baimsg.data.apps

import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.model.AppInfo
import com.baimsg.model.AppSettings
import com.baimsg.model.CustomHookRule
import com.baimsg.model.DialogInterceptionRule
import com.baimsg.database.daos.AppInfoDao
import com.baimsg.database.daos.AppSettingsDao
import com.baimsg.database.daos.CustomHookRuleDao
import com.baimsg.database.daos.DialogInterceptionRuleDao
import com.baimsg.database.model.asAppInfo
import com.baimsg.database.model.asAppSetting
import com.baimsg.database.model.asEntity
import com.baimsg.database.model.asExternalModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Provided
import org.koin.core.annotation.Singleton
import kotlin.time.Clock

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Singleton
internal class DefaultAppDataRepository(
    @Provided
    private val dispatchers: AppCoroutineDispatchers,
    @Provided
    private val appInfoDao: AppInfoDao,
    @Provided
    private val appSettingsDao: AppSettingsDao,
    @Provided
    private val customHookRuleDao: CustomHookRuleDao,
    @Provided
    private val dialogInterceptionRuleDao: DialogInterceptionRuleDao,
) : AppDataRepository {

    override suspend fun insertApp(vararg apps: AppInfo) = withContext(dispatchers.io) {
        appInfoDao.updateOrInsert(apps.map { it.asEntity() })
    }

    override suspend fun insertApp(vararg packageNames: String) = withContext(dispatchers.io) {
        packageNames.forEach { packageName ->
            val app =
                PackageManagerCompat.getPackageInfo(packageName = packageName, userId = 0).asApp()
            appInfoDao.updateOrInsert(app.asEntity())
        }
    }

    override suspend fun deleteApp(packageName: String): Unit = withContext(dispatchers.io) {
        appInfoDao.deleteById(packageName)
    }

    override suspend fun deleteAllApp(): Unit = withContext(dispatchers.io) {
        appInfoDao.deleteAll()
    }

    override fun getAllApp(loadSettings: Boolean): Flow<List<AppInfo>> = appInfoDao.observeEntries()
        .distinctUntilChanged()
        .mapLatest { appEntities ->
            appEntities.map { appEntity ->
                val hookEnabled = if (loadSettings) appSettingsDao.enabled(appEntity.packageName) else false
                appEntity.asAppInfo(hookEnabled)
            }
        }.flowOn(dispatchers.io)


    override fun getApp(packageName: String): Flow<AppInfo?> =
        appInfoDao.observeEntriesByIdOrNull(packageName).distinctUntilChanged().map { it?.asAppInfo() }

    override fun getAppSettings(packageName: String): Flow<AppSettings?> =
        appSettingsDao.observeEntriesByIdOrNull(packageName).map { it?.asAppSetting() }

    override suspend fun updateAppSettings(appSettings: AppSettings) = withContext(dispatchers.io) {
        appSettingsDao.updateOrInsert(appSettings.asEntity())
    }

    override fun observeCustomHookRules(packageName: String): Flow<List<CustomHookRule>> =
        customHookRuleDao.observeEntriesByPackageName(packageName)
            .map { entries -> entries.map { it.asExternalModel() } }

    override fun observeCustomHookRule(id: Long): Flow<CustomHookRule?> =
        customHookRuleDao.observeEntriesByIdOrNull(id.toString())
            .map { it?.asExternalModel() }

    override suspend fun upsertCustomHookRule(rule: CustomHookRule) = withContext(dispatchers.io) {
        val now = Clock.System.now().toEpochMilliseconds()
        val current = rule.id.takeIf { it > 0 }?.let { customHookRuleDao.entriesOrNullById(it.toString()) }
        val savedRule = rule.copy(
            createdAt = current?.createdAt ?: rule.createdAt.takeIf { it > 0 } ?: now,
            updatedAt = now
        )
        customHookRuleDao.updateOrInsert(savedRule.asEntity())
    }

    override suspend fun deleteCustomHookRule(id: Long): Unit = withContext(dispatchers.io) {
        customHookRuleDao.deleteById(id.toString())
    }

    override fun observeDialogInterceptionRules(packageName: String): Flow<List<DialogInterceptionRule>> =
        dialogInterceptionRuleDao.getRules(packageName)
            .map { entries -> entries.map { it.asExternalModel() } }

    override fun observeDialogInterceptionRule(id: Long): Flow<DialogInterceptionRule?> =
        dialogInterceptionRuleDao.observeEntriesByIdOrNull(id.toString())
            .map { it?.asExternalModel() }

    override suspend fun upsertDialogInterceptionRule(rule: DialogInterceptionRule) = withContext(dispatchers.io) {
        val now = Clock.System.now().toEpochMilliseconds()
        val current = rule.id.takeIf { it > 0 }?.let { dialogInterceptionRuleDao.observeEntriesByIdOrNull(it.toString()) }
        val savedRule = rule.copy(
            createdAt = current?.firstOrNull()?.createdAt ?: rule.createdAt.takeIf { it > 0 } ?: now,
            updatedAt = now
        )
        dialogInterceptionRuleDao.updateOrInsert(savedRule.asEntity())
    }

    override suspend fun deleteDialogInterceptionRule(id: Long): Unit = withContext(dispatchers.io) {
        dialogInterceptionRuleDao.deleteById(id.toString())
    }
}
