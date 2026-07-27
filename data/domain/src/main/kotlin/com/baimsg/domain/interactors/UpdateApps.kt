package com.baimsg.domain.interactors

import android.content.pm.PackageInfo
import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.ktx.log.logD
import com.baimsg.common.ktx.log.logE
import com.baimsg.android.compat.PackageManagerCompat
import com.baimsg.android.model.Features
import com.baimsg.android.users.Users
import com.baimsg.data.apps.AppDataRepository
import com.baimsg.data.apps.PackInfoCache
import com.baimsg.data.apps.asApp
import com.baimsg.domain.Interactor
import com.baimsg.domain.UserInitiatedParams
import com.baimsg.model.AppInfo
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Factory
public class UpdateApps(
    @Provided
    private val appDataRepository: AppDataRepository,
    @Provided
    private val dispatchers: AppCoroutineDispatchers
) : Interactor<UpdateApps.Params, Unit>() {

    private val mutex = Mutex()

    override suspend fun doWork(params: Params): Unit = withContext(dispatchers.io) {
        mutex.withLock {
            if (params.isUserInitiated) {
                if (params.packages.isEmpty()) {
                    syncApps()
                } else {
                    Users.getAllUsers().map { info ->
                        // TODO:  待实现多用户
                        if (info.id != 0) return@map

                        params.packages.map { packageName ->
                            PackageManagerCompat.getPackageInfo(
                                packageName = packageName,
                                flags = PackageManagerCompat.DEFAULT_FLAG,
                                userId = 0
                            )
                        }.forEachIndexed { index, packageInfo ->
                            PackInfoCache[packageInfo.packageName] = packageInfo
                            val old =
                                appDataRepository.getApp(packageName = packageInfo.packageName)
                                    .firstOrNull()
                            if (old == null || !isLatest(old, packageInfo)) {
                                val app = packageInfo.asApp()
                                appDataRepository.insertApp(app)
                                logD("Update appEntity  index = $index app = $app")
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun syncApps() {
        //本地App
        val oldApps = buildMap {
            appDataRepository.getAllApp(loadSettings = false).firstOrNull()?.forEach { appInfo ->
                put(appInfo.packageName, appInfo)
            }
        }

        var delete = 0
        var new = 0
        var modify = 0

        Users.getAllUsers().forEach userIds@{ info ->
            // TODO:  待实现多用户
            if (info.id != 0) return@userIds
            val packageInfoMap: Map<String, PackageInfo> = buildMap {
                try {
                    PackageManagerCompat.getInstalledPackages(userId = 0).forEach { packageInfo ->
                        put(packageInfo.packageName, packageInfo)
                    }
                } catch (e: Exception) {
                    logE("Could not retrieve package info list for user 0", e)
                    return@userIds
                }
            }

            oldApps.forEach { (packageName, appInfo) ->
                if (!packageInfoMap.containsKey(packageName)) {
                    appDataRepository.deleteApp(packageName)
                    delete++
                    logD("Delete appEntity  index = $delete app = $appInfo")
                }
            }

            packageInfoMap.forEach packages@{ (packageName, packageInfo) ->
                PackInfoCache[packageName] = packageInfo
                val oldApp = oldApps[packageName]
                if (oldApp != null) {
                    // There's already existing app
                    if (!isLatest(oldApp, packageInfo)) {
                        val app = packageInfo.asApp()
                        appDataRepository.insertApp(app)
                        modify++
                        logD("Modify appEntity index = $modify app = $oldApp update to app = $app")
                    }
                } else {
                    // New app
                    val app = packageInfo.asApp()
                    appDataRepository.insertApp(app)
                    new++
                    logD("New appEntity app = $app")
                }
            }

        }
    }

    /**
     * 是否是最新版
     * @param currentApp 本地 APP 实体
     * @param installedPackageInfo 安装 PackageInfo
     */
    private fun isLatest(currentApp: AppInfo, installedPackageInfo: PackageInfo): Boolean {
        return if (!currentApp.isInstalled) {
            // 该应用程序未提前安装
            false
        } else (currentApp.lastUpdatedTime.toEpochMilliseconds() == installedPackageInfo.lastUpdateTime && currentApp.flags == installedPackageInfo.applicationInfo?.flags && currentApp.featureFlags != 0 or Features.NONE)
        // 应用程序已安装
    }

    public data class Params(
        override val isUserInitiated: Boolean,
        val packages: List<String> = listOf()
    ) : UserInitiatedParams

}