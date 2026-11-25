package com.baimsg.ui.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.data.apps.AppFilterDataSource
import com.baimsg.data.environment.EnvironmentRepository
import com.baimsg.data.task.DexforgePaths
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.domain.interactors.UpdateApps
import com.baimsg.domain.observers.ObserverApps
import com.baimsg.model.AppInfo
import com.baimsg.type.AppType
import com.baimsg.type.SortBy
import com.baimsg.type.SortOrder
import com.baimsg.ui.UiMessage
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.routing.AppsScreen
import com.baimsg.ui.routing.SettingsScreen
import com.baimsg.ui.routing.TaskMonitorScreen
import com.baimsg.ui.wrapEventSink
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 应用管理主界面的业务 Presenter（Apps Presenter）。
 *
 * ## 职责与生命周期
 * 1. **首启建档与二次增量更新**：通过 [InitializedApps] 自动判别——首次启动执行全量建档并推送进度，
 *    二次启动秒开本地缓存列表并在后台静默触发 [UpdateApps] 差量同步；
 * 2. **多维检索与持久化过滤排序**：联动 [AppFilterDataSource] 持久化保存用户的应用分类（用户/系统/全部）、
 *    可启动项、`no-dexopt` 白名单过滤与排序偏好，并驱动 [ObserverApps] 响应式输出列表；
 * 3. **脱壳配置与任务拉起**：响应目标应用点击拉起配置面板，联动 [TaskCoordinator] 执行策略注入与冷启动，
 *    并在成功后流转至 [TaskMonitorScreen]。
 */
@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
internal fun AppsPresenter(
    observerApps: ObserverApps,
    initializedApps: InitializedApps,
    updateApps: UpdateApps,
    appFilterDataSource: AppFilterDataSource,
    environmentRepository: EnvironmentRepository,
    coordinator: TaskCoordinator,
    navigator: Navigator,
): AppsUiState {
    var query by rememberSaveable { mutableStateOf("") }
    var refreshRequest by remember { mutableLongStateOf(0L) }
    var selectedAppForConfig by remember { mutableStateOf<AppInfo?>(null) }
    val messages = remember { mutableStateListOf<UiMessage>() }

    val appFilter by appFilterDataSource.collectAsState()
    val appsSnapshot by observerApps.stateFlow.collectAsState()
    val apps = appsSnapshot.orEmpty()
    val isAppsLoaded = appsSnapshot != null
    val initialization by initializedApps.flow.collectAsState()
    val isRefreshing by updateApps.inProgress.collectAsState(initial = false)
    val environment by environmentRepository.environment.collectAsState()
    val noDexoptPackages = environment?.noDexoptPackages.orEmpty()

    val refreshFailedMessage = AppsStrings.RefreshFailed.asString()
    val taskStartFailedPrefix = AppsStrings.TaskStartFailed.asString()

    LaunchedEffect(Unit) {
        initializedApps()
    }

    LaunchedEffect(query, appFilter, noDexoptPackages, refreshRequest) {
        val appTypes = buildSet {
            add(AppType.Install)
            addAll(appFilter.appTypes)
            if (AppType.User in this && AppType.System in this) {
                remove(AppType.User)
                remove(AppType.System)
            }
        }
        observerApps(
            ObserverApps.Params(
                send = refreshRequest,
                loadSettings = true,
                filter = ObserverApps.Filter(
                    query = query.trim(),
                    sortBy = appFilter.sortBy,
                    sortOrder = appFilter.sortOrder,
                    appTypes = appTypes,
                    noDexoptPackages = noDexoptPackages,
                ),
            ),
        )
    }

    val eventSink: CoroutineScope.(AppsUiEvent) -> Unit = { event ->
        when (event) {
            AppsUiEvent.OpenSettings -> navigator.goTo(SettingsScreen)

            is AppsUiEvent.QueryChanged -> query = event.query

            is AppsUiEvent.ToggleAppType -> {
                launch {
                    appFilterDataSource.save { current ->
                        val nextTypes = current.appTypes.toMutableSet().apply {
                            when (event.appType) {
                                AppType.User -> {
                                    remove(AppType.System)
                                    if (!add(AppType.User)) {
                                        remove(AppType.User)
                                    }
                                }

                                AppType.System -> {
                                    remove(AppType.User)
                                    if (!add(AppType.System)) {
                                        remove(AppType.System)
                                    }
                                }

                                else -> {
                                    if (!add(event.appType)) {
                                        remove(event.appType)
                                    }
                                }
                            }
                        }
                        current.copy(appTypes = nextTypes)
                    }
                }
            }

            AppsUiEvent.ClearScopeFilter -> {
                launch {
                    appFilterDataSource.save { current ->
                        current.copy(
                            appTypes = current.appTypes - AppType.User - AppType.System,
                        )
                    }
                }
            }

            is AppsUiEvent.SortBySelected -> {
                launch {
                    appFilterDataSource.save { current ->
                        if (current.sortBy == event.sortBy) {
                            current.copy(sortOrder = !current.sortOrder)
                        } else {
                            val defaultOrder = when (event.sortBy) {
                                SortBy.DateAdded, SortBy.TargetSdk -> SortOrder.Descending
                                SortBy.Name, SortBy.PackageName -> SortOrder.Ascending
                            }
                            current.copy(
                                sortBy = event.sortBy,
                                sortOrder = defaultOrder,
                            )
                        }
                    }
                }
            }

            AppsUiEvent.ToggleSortOrder -> {
                launch {
                    appFilterDataSource.save { current ->
                        current.copy(sortOrder = !current.sortOrder)
                    }
                }
            }

            AppsUiEvent.Refresh -> {
                if (initialization !is InitializedApps.Init.Success) {
                    initializedApps(forceRefresh = true)
                } else if (!isRefreshing) {
                    launch {
                        val result = updateApps(
                            UpdateApps.Params(isUserInitiated = true),
                        )
                        if (result.isSuccess) {
                            refreshRequest++
                        } else {
                            messages.add(
                                UiMessage.Error(
                                    message = refreshFailedMessage,
                                    error = result.exceptionOrNull(),
                                ),
                            )
                        }
                    }
                }
            }

            is AppsUiEvent.ShowMessage -> {
                messages.add(event.message)
            }

            is AppsUiEvent.RemoveMessage -> {
                messages.removeAll { it.id == event.id }
            }

            is AppsUiEvent.SelectApp -> {
                selectedAppForConfig = event.app
            }

            AppsUiEvent.DismissConfigSheet -> {
                selectedAppForConfig = null
            }

            is AppsUiEvent.StartTask -> {
                selectedAppForConfig = null
                launch {
                    logI("Initiating task for ${event.app.packageName} (taskId=${event.config.task.id}, uid=${event.app.uid})")
                    val result = coordinator.startTask(
                        packageName = event.app.packageName,
                        config = event.config,
                        autoEnableNoDexopt = event.autoNoDexopt,
                        targetUid = event.app.uid,
                    )
                    if (result.isSuccess) {
                        logI("Task started successfully for ${event.app.packageName}")
                        if (event.autoNoDexopt) {
                            runCatching { environmentRepository.probe() }
                        }
                        val taskDir = DexforgePaths.taskDir(event.config.output.root, event.config.task.id)
                        navigator.goTo(
                            TaskMonitorScreen(
                                packageName = event.app.packageName,
                                packageLabel = event.app.packageLabel.ifBlank { event.app.packageName },
                                taskId = event.config.task.id,
                                taskDir = taskDir,
                            ),
                        )
                    } else {
                        val exception = result.exceptionOrNull()
                        logE("Failed to start task for ${event.app.packageName}", exception)
                        val detail = exception?.message?.ifBlank { null }
                            ?: exception?.javaClass?.simpleName.orEmpty()
                        val errorMessage = if (detail.isNotBlank()) {
                            "$taskStartFailedPrefix: $detail"
                        } else {
                            taskStartFailedPrefix
                        }
                        messages.add(
                            UiMessage.Error(
                                message = errorMessage,
                                error = exception,
                            ),
                        )
                    }
                }
            }
        }
    }

    return AppsUiState(
        initialization = initialization,
        apps = apps,
        isAppsLoaded = isAppsLoaded,
        query = query,
        appFilter = appFilter,
        noDexoptPackages = noDexoptPackages,
        isRefreshing = isRefreshing,
        selectedAppForConfig = selectedAppForConfig,
        messages = messages.toList(),
        eventSink = wrapEventSink(eventSink),
    )
}
