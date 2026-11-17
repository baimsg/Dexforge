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

            is AppsUiEvent.SelectApp -> {
                selectedAppForConfig = event.app
            }

            AppsUiEvent.DismissConfigSheet -> {
                selectedAppForConfig = null
            }

            is AppsUiEvent.StartTask -> {
                selectedAppForConfig = null
                coroutineScope.launch {
                    val result = coordinator.startTask(
                        packageName = event.app.packageName,
                        config = event.config,
                        autoEnableNoDexopt = event.autoNoDexopt,
                    )
                    if (result.isSuccess) {
                        val taskDir = "${event.config.output.root}/tasks/${event.config.task.id}"
                        navigator.goTo(
                            TaskMonitorScreen(
                                packageName = event.app.packageName,
                                packageLabel = event.app.packageLabel.ifBlank { event.app.packageName },
                                taskId = event.config.task.id,
                                taskDir = taskDir,
                            ),
                        )
                    } else {
                        // 启动失败时通过刷新标记抛出或触发错误感知
                        refreshFailed = true
                    }
                }
            }
        }
    }
}
