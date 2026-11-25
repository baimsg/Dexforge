package com.baimsg.domain.observers

import com.baimsg.common.coroutines.AppCoroutineDispatchers
import com.baimsg.common.ktx.log.logE
import com.baimsg.data.apps.AppDataRepository
import com.baimsg.database.model.isSystemApp
import com.baimsg.domain.SubjectInteractor
import com.baimsg.model.AppInfo
import com.baimsg.type.AppType
import com.baimsg.type.SortBy
import com.baimsg.type.SortOrder
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn

/**
 * Create by Baimsg on 2025/2/26
 *
 */
@Inject
@SingleIn(AppScope::class)
public class ObserverApps(
    private val dispatchers: AppCoroutineDispatchers,
    private val appDataRepository: AppDataRepository,
) : SubjectInteractor<ObserverApps.Params, List<AppInfo>>() {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)

    private val allAppsFlow: Flow<List<AppInfo>> = appDataRepository
        .getAllApp(loadSettings = true)
        .shareIn(
            scope = scope,
            started = SharingStarted.Lazily,
            replay = 1,
        )

    public val stateFlow: StateFlow<List<AppInfo>?> = flow.stateIn(
        scope = scope,
        started = SharingStarted.Lazily,
        initialValue = null,
    )

    override fun createObservable(params: Params): Flow<List<AppInfo>> = allAppsFlow
        .mapLatest { allApps ->
            val filter = params.filter
            allApps.filter(filter::meet).sortBy(filter.sortOrder, filter.sortBy)
        }
        .catch {
            logE("ObserverApps error $it")
            emit(listOf())
        }
        .flowOn(dispatchers.io)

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
        val comparator = compareBy<AppInfo> { !it.isInstalled }

        return sortedWith(
            if (isDescending) {
                comparator.thenByDescending {
                    when (appsSortBy) {
                        SortBy.Name -> it.packageLabel.ifBlank { it.packageName }.lowercase()
                        SortBy.PackageName -> it.packageName.lowercase()
                        SortBy.TargetSdk -> it.targetSdkVersion
                        SortBy.DateAdded -> it.lastUpdatedTime
                    }
                }
            } else {
                comparator.thenBy {
                    when (appsSortBy) {
                        SortBy.Name -> it.packageLabel.ifBlank { it.packageName }.lowercase()
                        SortBy.PackageName -> it.packageName.lowercase()
                        SortBy.TargetSdk -> it.targetSdkVersion
                        SortBy.DateAdded -> it.lastUpdatedTime
                    }
                }
            },
        )
    }

    public data class Params(val send: Long, val loadSettings: Boolean, val filter: Filter)

    public data class Filter(
        val query: String = "",
        val sortBy: SortBy = SortBy.DateAdded,
        val sortOrder: SortOrder = SortOrder.Descending,
        val appTypes: Set<AppType> = setOf(),
        val noDexoptPackages: Set<String> = setOf(),
    ) {
        public fun meet(app: AppInfo): Boolean {
            val matchesQuery = if (query.isNotEmpty()) {
                app.packageName.contains(query, ignoreCase = true) ||
                    app.packageLabel.contains(query, ignoreCase = true) ||
                    app.uid.toString().contains(query)
            } else {
                true
            }

            if (!matchesQuery) {
                return false
            }

            if (appTypes.isEmpty()) {
                return true
            }

            return appTypes.all { type ->
                when (type) {
                    AppType.System -> app.isSystemApp()
                    AppType.User -> !app.isSystemApp()
                    AppType.Install -> app.isInstalled
                    AppType.Uninstall -> !app.isInstalled
                    AppType.HasActivities -> app.hasActivities
                    AppType.NoDexopt -> app.packageName in noDexoptPackages
                    else -> false
                }
            }
        }
    }
}
