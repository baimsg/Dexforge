package com.baimsg.data.apps

import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.database.daos.AppInfoDao
import com.baimsg.database.model.asAppInfo
import com.baimsg.database.model.asEntity
import com.baimsg.model.AppInfo
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.withContext

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Inject
@ContributesBinding(AppScope::class)
internal class DefaultAppDataRepository(
    private val dispatchers: AppCoroutineDispatchers,
    private val appInfoDao: AppInfoDao,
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

    override suspend fun count(): Int = withContext(dispatchers.io) {
        appInfoDao.count()
    }

    override fun getAllApp(loadSettings: Boolean): Flow<List<AppInfo>> = appInfoDao.observeEntries()
        .distinctUntilChanged()
        .mapLatest { appEntities ->
            appEntities.map { appEntity ->
                appEntity.asAppInfo()
            }
        }.flowOn(dispatchers.io)


    override fun getApp(packageName: String): Flow<AppInfo?> =
        appInfoDao.observeEntriesByIdOrNull(packageName).distinctUntilChanged().map { it?.asAppInfo() }

}
