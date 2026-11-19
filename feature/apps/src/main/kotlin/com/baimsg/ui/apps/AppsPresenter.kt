package com.baimsg.ui.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.data.task.DexforgePaths
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.domain.interactors.UpdateApps
import com.baimsg.domain.observers.ObserverApps
import com.baimsg.model.AppInfo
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
 * 1. 挂载已安装应用的首次全量加载与持续过滤观测器（[ObserverApps]）；
 * 2. 调度后台扫描刷新（[UpdateApps]）；
 * 3. 响应目标应用条目点击，拉起脱壳配置底部弹窗；
 * 4. 联动 [TaskCoordinator] 执行任务环境准备、策略注入与冷启动拉起，并在成功后流转至 [TaskMonitorScreen]。
 *
 * @param observerApps 应用列表响应式查询与过滤观察用例
 * @param initializedApps 初始启动时首轮应用数据库建档用例
 * @param updateApps 用户主动或被动拉起的全量应用信息更新用例
 * @param coordinator DexForge 任务编排与底层注入协调器
 * @param navigator Circuit 导航控制器
 * @return 组装完成的 [AppsUiState]
 */
@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
public fun AppsPresenter(
    observerApps: ObserverApps,
    initializedApps: InitializedApps,
    updateApps: UpdateApps,
    coordinator: TaskCoordinator,
    navigator: Navigator,
): AppsUiState {
    var query by rememberSaveable { mutableStateOf("") }
    var refreshFailed by remember { mutableStateOf(false) }
    var taskStartError by remember { mutableStateOf<String?>(null) }
    var refreshRequest by remember { mutableLongStateOf(0L) }
    var selectedAppForConfig by remember { mutableStateOf<AppInfo?>(null) }
    val coroutineScope = rememberCoroutineScope()

    val apps by observerApps.flow.collectAsState(initial = emptyList())
    val initialization by initializedApps.flow.collectAsState(
        initial = InitializedApps.Init.Uninitialized,
    )
    val isRefreshing by updateApps.inProgress.collectAsState(initial = false)

    LaunchedEffect(Unit) {
        initializedApps(Unit)
    }

    LaunchedEffect(query, refreshRequest) {
        observerApps(
            ObserverApps.Params(
                send = refreshRequest,
                loadSettings = true,
                filter = ObserverApps.Filter(query = query.trim()),
            ),
        )
    }

    return AppsUiState(
        initialization = initialization,
        apps = apps,
        query = query,
        isRefreshing = isRefreshing,
        refreshFailed = refreshFailed,
        selectedAppForConfig = selectedAppForConfig,
        taskStartError = taskStartError,
    ) { event ->
        when (event) {
            AppsUiEvent.OpenSettings -> navigator.goTo(SettingsScreen)

            is AppsUiEvent.QueryChanged -> query = event.query

            AppsUiEvent.Refresh -> {
                if (!isRefreshing) {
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
                        // 无可用描述时置空串，由 UI 只展示通用失败文案
                        taskStartError = exception?.message?.ifBlank { null }
                            ?: exception?.javaClass?.simpleName.orEmpty()
                    }
                }
            }
        }
    }
}
