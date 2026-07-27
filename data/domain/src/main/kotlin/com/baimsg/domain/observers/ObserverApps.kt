package com.baimsg.domain.observers

import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.ktx.log.logE
import com.baimsg.data.apps.AppDataRepository
import com.baimsg.database.model.isPwa
import com.baimsg.database.model.isSystemApp
import com.baimsg.database.model.isXposedModule
import com.baimsg.database.model.splitApks
import com.baimsg.database.model.useJetpackCompose
import com.baimsg.database.model.useKotlin
import com.baimsg.domain.SubjectInteractor
import com.baimsg.model.AppInfo
import com.baimsg.type.AppType
import com.baimsg.type.SortBy
import com.baimsg.type.SortOrder
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.flowOn
import org.koin.core.annotation.Factory
import org.koin.core.annotation.Provided

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Factory
public class ObserverApps(
    @Provided
    private val appDataRepository: AppDataRepository,
    @Provided
    private val dispatchers: AppCoroutineDispatchers,
) : SubjectInteractor<ObserverApps.Params, List<AppInfo>>() {

    override fun createObservable(params: Params): Flow<List<AppInfo>> = channelFlow {
        appDataRepository.getAllApp(loadSettings = params.loadSettings).collectLatest { allApps ->
            val filter = params.filter
            trySend(allApps.filter(filter::meet).sortBy(filter.sortOrder, filter.sortBy))
        }
        awaitClose {}
    }
        .catch {
            logE("ObserverApps error $it")
            emit(listOf())
        }.flowOn(dispatchers.io)

    /**
     * 对数据进行排序
     * @param sortOrder 排序算法
     * @param appsSortBy 排序条件
     */
    private fun List<AppInfo>.sortBy(
        sortOrder: SortOrder,
        appsSortBy: SortBy,
    ): List<AppInfo> {
        val isDescending = sortOrder == SortOrder.Descending
        val comparator = compareBy<AppInfo> {
            if (it.hookEnabled) -1 else 0
        }


        return sortedWith(if (isDescending) comparator.thenByDescending {
            when (appsSortBy) {
                SortBy.Name -> it.packageLabel
                SortBy.PackageName -> it.packageName
                SortBy.TargetSdk -> it.targetSdkVersion
                SortBy.DateAdded -> it.lastUpdatedTime
            }
        }
        else comparator.thenBy {
            when (appsSortBy) {
                SortBy.Name -> it.packageLabel
                SortBy.PackageName -> it.packageName
                SortBy.TargetSdk -> it.targetSdkVersion
                SortBy.DateAdded -> it.lastUpdatedTime
            }
        })
    }

    public data class Params(val send: Long, val loadSettings: Boolean, val filter: Filter)

    public data class Filter(
        val query: String = "",
        val sortBy: SortBy = SortBy.DateAdded,
        val sortOrder: SortOrder = SortOrder.Descending,
        val appTypes: Set<AppType> = setOf(),
    ) {
        public fun meet(app: AppInfo): Boolean {
            val bool = if (query.isNotEmpty()) {
                app.packageName.contains(query, true) || app.packageLabel.contains(query, true)
            } else {
                true
            }

            if (appTypes.isEmpty()) {
                return bool
            }

            return appTypes.map {
                when (it) {
                    AppType.System -> {
                        app.isSystemApp()
                    }

                    AppType.User -> {
                        !app.isSystemApp()
                    }

                    AppType.Freeze -> {
                        !app.isEnabled
                    }

                    AppType.Kotlin -> {
                        app.useKotlin()
                    }

                    AppType.Compose -> {
                        app.useJetpackCompose()
                    }

                    AppType.SplitsApk -> {
                        app.splitApks()
                    }

                    AppType.Xposed -> {
                        app.isXposedModule()
                    }

                    AppType.Pwa -> {
                        app.isPwa()
                    }

                    AppType.Install -> {
                        app.isInstalled
                    }

                    AppType.Uninstall -> {
                        !app.isInstalled
                    }

                    AppType.HasActivities -> {
                        app.hasActivities
                    }

                }
            }.all { it } && bool
        }
    }
}