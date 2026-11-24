package com.baimsg.ui.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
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
import com.baimsg.ui.routing.AppsScreen
import com.baimsg.ui.routing.SettingsScreen
import com.baimsg.ui.routing.TaskMonitorScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

/**
 * 应用管理主界面的业务 Presenter（Apps Presenter）。
 *
 * ## 职责与生命周期
 * 1. **首启建档与二次增量更新**：通过 [InitializedApps] 自动判别——首次启动执行全量建档并推送进度，
 *    二次启动秒开本地缓存列表并在后台静默触发 [UpdateApps] 差量同步；
 * 2. **多维检索与排序**：驱动 [ObserverApps] 按搜索关键字（名称/包名/UID）、应用分类（用户/系统/全部）、
 *    可启动项、`no-dexopt` 白名单状态及排序条件响应式输出列表；
 * 3. **脱壳配置与任务拉起**：响应目标应用点击拉起配置面板，联动 [TaskCoordinator] 执行策略注入与冷启动，
 *    并在成功后流转至 [TaskMonitorScreen]。
 */
@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
public fun AppsPresenter(
    observerApps: ObserverApps,
    initializedApps: InitializedApps,
    updateApps: UpdateApps,
    environmentRepository: EnvironmentRepository,
    coordinator: TaskCoordinator,
    navigator: Navigator,
): AppsUiState {
    var query by rememberSaveable { mutableStateOf("") }
    var scopeFilter by rememberSaveable { mutableStateOf(AppScopeFilter.USER) }
    var onlyLaunchable by rememberSaveable { mutableStateOf(false) }
    var onlyNoDexopt by rememberSaveable { mutableStateOf(false) }
    var sortBy by rememberSaveable { mutableStateOf(SortBy.DateAdded) }
    var sortOrder by rememberSaveable { mutableStateOf(SortOrder.Descending) }

    var refreshFailed by remember { mutableStateOf(false) }
    var taskStartError by remember { mutableStateOf<String?>(null) }
    var refreshRequest by remember { mutableLongStateOf(0L) }
    var selectedAppForConfig by remember { mutableStateOf<AppInfo?>(null) }
    val messages = remember { mutableStateListOf<UiMessage>() }
    val coroutineScope = rememberCoroutineScope()

    val observedApps by observerApps.stateFlow.collectAsState()
    val initialization by initializedApps.flow.collectAsState()
    val isRefreshing by updateApps.inProgress.collectAsState(initial = false)
    val environment by environmentRepository.environment.collectAsState()
    val noDexoptPackages = environment?.noDexoptPackages.orEmpty()

    val filteredApps by remember(observedApps, onlyNoDexopt, noDexoptPackages) {
        derivedStateOf {
            if (onlyNoDexopt) {
                observedApps.filter { it.packageName in noDexoptPackages }
            } else {
                observedApps
            }
        }
    }

    LaunchedEffect(Unit) {
        initializedApps()
    }

    LaunchedEffect(query, scopeFilter, onlyLaunchable, sortBy, sortOrder, refreshRequest) {
        val appTypes = buildSet {
            add(AppType.Install)
            when (scopeFilter) {
                AppScopeFilter.USER -> add(AppType.User)
                AppScopeFilter.SYSTEM -> add(AppType.System)
                AppScopeFilter.ALL -> Unit
            }
            if (onlyLaunchable) {
                add(AppType.HasActivities)
            }
        }
        observerApps(
            ObserverApps.Params(
                send = refreshRequest,
                loadSettings = true,
                filter = ObserverApps.Filter(
                    query = query.trim(),
                    sortBy = sortBy,
                    sortOrder = sortOrder,
                    appTypes = appTypes,
                ),
            ),
        )
    }

    return AppsUiState(
        initialization = initialization,
        apps = filteredApps,
        query = query,
        scopeFilter = scopeFilter,
        onlyLaunchable = onlyLaunchable,
        onlyNoDexopt = onlyNoDexopt,
        sortBy = sortBy,
        sortOrder = sortOrder,
        noDexoptPackages = noDexoptPackages,
        isRefreshing = isRefreshing,
        refreshFailed = refreshFailed,
        selectedAppForConfig = selectedAppForConfig,
        taskStartError = taskStartError,
        messages = messages.toList(),
    ) { event ->
        when (event) {
            AppsUiEvent.OpenSettings -> navigator.goTo(SettingsScreen)

            is AppsUiEvent.QueryChanged -> query = event.query

            is AppsUiEvent.ScopeFilterChanged -> scopeFilter = event.scopeFilter

            AppsUiEvent.ToggleOnlyLaunchable -> onlyLaunchable = !onlyLaunchable

            AppsUiEvent.ToggleOnlyNoDexopt -> onlyNoDexopt = !onlyNoDexopt

            is AppsUiEvent.SortBySelected -> {
                if (sortBy == event.sortBy) {
                    sortOrder = !sortOrder
                } else {
                    sortBy = event.sortBy
                    sortOrder = when (event.sortBy) {
                        SortBy.DateAdded, SortBy.TargetSdk -> SortOrder.Descending
                        SortBy.Name, SortBy.PackageName -> SortOrder.Ascending
                    }
                }
            }

            AppsUiEvent.Refresh -> {
                if (initialization !is InitializedApps.Init.Success) {
                    // 首次建档未完成或失败时，重试全量初始化
                    initializedApps(forceRefresh = true)
                } else if (!isRefreshing) {
                    // 已完成首次建档时，主动执行后台增量同步
                    coroutineScope.launch {
                        val result = updateApps(
                            UpdateApps.Params(isUserInitiated = true),
                        )
                        refreshFailed = result.isFailure
                        if (result.isSuccess) {
                            refreshRequest++
                        }
                    }
                }
            }

            AppsUiEvent.RefreshErrorShown -> refreshFailed = false

            AppsUiEvent.TaskStartErrorShown -> taskStartError = null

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
                coroutineScope.launch {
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
                        taskStartError = exception?.message?.ifBlank { null }
                            ?: exception?.javaClass?.simpleName.orEmpty()
                    }
                }
            }
        }
    }
}
