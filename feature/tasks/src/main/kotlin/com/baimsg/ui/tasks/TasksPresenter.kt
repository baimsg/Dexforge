package com.baimsg.ui.tasks

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.baimsg.data.apps.AppDataRepository
import com.baimsg.data.environment.EnvironmentRepository
import com.baimsg.data.task.DexforgePaths
import com.baimsg.data.task.InjectedConfigRecord
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.data.task.TaskRecordSummary
import com.baimsg.ui.UiMessage
import com.baimsg.ui.routing.TaskConfigScreen
import com.baimsg.ui.routing.TaskMonitorScreen
import com.baimsg.ui.routing.TasksScreen
import com.baimsg.ui.tasks.hud.TaskFloatingHudController
import com.baimsg.ui.tasks.strings.TasksStrings
import com.baimsg.ui.wrapEventSink
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

/**
 * 任务中心业务 Presenter（Tasks Center Presenter）。
 *
 * ## 核心职责
 * 1. **全设备任务与注入配置聚合扫描**：通过 [TaskCoordinator.scanTaskCenterOverview] 扫描所有应用私有目录中的
 *    `config.json` 与 `dexforge-output/tasks/task_*`；
 * 2. **应用元数据映射**：订阅 [AppDataRepository.getAllApp] 将包名映射为完整的 [com.baimsg.model.AppInfo]（图标、名称、UID）；
 * 3. **活跃任务自动轮询**：当列表存在正在运行的任务时，每 2.5 秒自动静默刷新一次进度与 DEX 计数；
 * 4. **卡片级全生命周期控制**：支持直接在列表中启动待命配置、停止运行中任务、断点续跑、一键导出 DEX、
 *    删除单条/批量历史记录以及清理全部注入配置。
 */
@CircuitInject(TasksScreen::class, AppScope::class)
@Composable
public fun TasksPresenter(
    coordinator: TaskCoordinator,
    appDataRepository: AppDataRepository,
    environmentRepository: EnvironmentRepository,
    floatingHudController: TaskFloatingHudController,
    navigator: Navigator,
): TasksUiState {
    val appsByPackage by remember(appDataRepository) {
        appDataRepository.getAllApp(loadSettings = false).map { list ->
            list.associateBy { it.packageName }
        }
    }.collectAsState(initial = emptyMap())

    var isInitialLoaded by remember { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    var busyItemKey by remember { mutableStateOf<String?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedFilter by rememberSaveable { mutableStateOf(TaskListFilter.ALL) }

    var injectedConfigs by remember { mutableStateOf<List<InjectedConfigRecord>>(emptyList()) }
    var taskRecords by remember { mutableStateOf<List<TaskRecordSummary>>(emptyList()) }
    val messages = remember { mutableStateListOf<UiMessage>() }

    val configCleanedTemplate = TasksStrings.ToastConfigCleaned.asString("%s")
    val allConfigsCleanedTemplate = TasksStrings.ToastAllConfigsCleaned.asString(0)
    val taskStoppedTemplate = TasksStrings.ToastTaskStopped.asString("%s")
    val taskResumedTemplate = TasksStrings.ToastTaskResumed.asString("%s")
    val recordDeletedTemplate = TasksStrings.ToastRecordDeleted.asString("%s")
    val historyCleanedTemplate = TasksStrings.ToastHistoryCleaned.asString(0)
    val exportSuccessTemplate = TasksStrings.ToastExportSuccess.asString(0, "%s")
    val nothingToExportMsg = TasksStrings.ToastNothingToExport.asString()
    val operationFailedTemplate = TasksStrings.ToastOperationFailed.asString("%s")

    // 初次进入或手动触发时扫描全设备任务与配置
    LaunchedEffect(refreshTrigger) {
        isRefreshing = true
        coordinator.scanTaskCenterOverview().onSuccess { overview ->
            injectedConfigs = overview.injectedConfigs
            taskRecords = overview.taskRecords
        }
        isRefreshing = false
        isInitialLoaded = true
    }

    // 当存在正在运行的任务时，后台定时静默轮询刷新卡片指标
    val hasRunningTasks = remember(taskRecords, injectedConfigs) {
        taskRecords.any { !it.isTerminal && it.processPid != null } ||
                injectedConfigs.any { it.processPid != null }
    }
    LaunchedEffect(hasRunningTasks) {
        if (!hasRunningTasks) return@LaunchedEffect
        while (true) {
            delay(2500L.milliseconds)
            if (!isRefreshing && busyItemKey == null) {
                coordinator.scanTaskCenterOverview().onSuccess { overview ->
                    injectedConfigs = overview.injectedConfigs
                    taskRecords = overview.taskRecords
                }
            }
        }
    }

    val eventSink: CoroutineScope.(TasksUiEvent) -> Unit = { event ->
        when (event) {
            TasksUiEvent.Refresh -> {
                if (!isRefreshing) {
                    refreshTrigger++
                }
            }

            is TasksUiEvent.UpdateSearchQuery -> {
                searchQuery = event.query
            }

            is TasksUiEvent.SelectFilter -> {
                selectedFilter = event.filter
            }

            is TasksUiEvent.OpenConfig -> {
                navigator.goTo(TaskConfigScreen(packageName = event.packageName))
            }

            is TasksUiEvent.OpenMonitor -> {
                val record = event.record
                val label = appsByPackage[record.packageName]?.packageLabel
                    ?.ifBlank { record.packageName }
                    ?: record.packageName
                navigator.goTo(
                    TaskMonitorScreen(
                        packageName = record.packageName,
                        packageLabel = label,
                        taskId = record.taskId,
                        taskDir = record.taskDir,
                    ),
                )
            }

            is TasksUiEvent.StartArmedConfig -> {
                if (busyItemKey == null) {
                    val record = event.record
                    val pkg = record.packageName
                    busyItemKey = "config:$pkg"
                    launch {
                        try {
                            val app = appsByPackage[pkg]
                            val label = app?.packageLabel?.ifBlank { pkg } ?: pkg
                            val result = coordinator.startTask(
                                packageName = pkg,
                                config = record.config,
                                autoEnableNoDexopt = true,
                                targetUid = app?.uid,
                            )
                            result.onSuccess {
                                launch { runCatching { environmentRepository.refreshRuntimeStats() } }
                                val taskDir = DexforgePaths.taskDir(
                                    record.config.output.root,
                                    record.config.task.id,
                                )
                                floatingHudController.show(
                                    packageName = pkg,
                                    packageLabel = label,
                                    taskId = record.config.task.id,
                                    taskDir = taskDir,
                                )
                                navigator.goTo(
                                    TaskMonitorScreen(
                                        packageName = pkg,
                                        packageLabel = label,
                                        taskId = record.config.task.id,
                                        taskDir = taskDir,
                                    ),
                                )
                            }.onFailure { err ->
                                val detail = err.message?.ifBlank { null } ?: err.javaClass.simpleName
                                messages.add(
                                    UiMessage.Error(
                                        message = operationFailedTemplate.replace("%s", detail),
                                        error = err,
                                    ),
                                )
                            }
                        } finally {
                            busyItemKey = null
                            refreshTrigger++
                        }
                    }
                }
            }

            is TasksUiEvent.CleanConfig -> {
                if (busyItemKey == null) {
                    val pkg = event.packageName
                    busyItemKey = "config:$pkg"
                    launch {
                        try {
                            coordinator.cleanConfig(pkg)
                                .onSuccess {
                                    launch { runCatching { environmentRepository.refreshRuntimeStats() } }
                                    messages.add(
                                        UiMessage.Success(
                                            message = configCleanedTemplate.replace("%s", pkg),
                                        ),
                                    )
                                }
                                .onFailure { err ->
                                    val detail = err.message?.ifBlank { null } ?: err.javaClass.simpleName
                                    messages.add(
                                        UiMessage.Error(
                                            message = operationFailedTemplate.replace("%s", detail),
                                            error = err,
                                        ),
                                    )
                                }
                        } finally {
                            busyItemKey = null
                            refreshTrigger++
                        }
                    }
                }
            }

            TasksUiEvent.CleanAllConfigs -> {
                if (!isRefreshing && busyItemKey == null) {
                    isRefreshing = true
                    launch {
                        try {
                            val cleanedCount = environmentRepository.cleanInjectedConfigs()
                            launch { runCatching { environmentRepository.refreshRuntimeStats() } }
                            messages.add(
                                UiMessage.Success(
                                    message = allConfigsCleanedTemplate.replaceFirst("0", cleanedCount.toString()),
                                ),
                            )
                        } finally {
                            isRefreshing = false
                            refreshTrigger++
                        }
                    }
                }
            }

            is TasksUiEvent.StopTask -> {
                if (busyItemKey == null) {
                    val record = event.record
                    busyItemKey = record.taskId
                    launch {
                        try {
                            coordinator.stopTask(record.packageName)
                                .onSuccess {
                                    launch { runCatching { environmentRepository.refreshRuntimeStats() } }
                                    messages.add(
                                        UiMessage.Success(
                                            message = taskStoppedTemplate.replace("%s", record.packageName),
                                        ),
                                    )
                                }
                                .onFailure { err ->
                                    val detail = err.message?.ifBlank { null } ?: err.javaClass.simpleName
                                    messages.add(
                                        UiMessage.Error(
                                            message = operationFailedTemplate.replace("%s", detail),
                                            error = err,
                                        ),
                                    )
                                }
                        } finally {
                            busyItemKey = null
                            refreshTrigger++
                        }
                    }
                }
            }

            is TasksUiEvent.ResumeTask -> {
                if (busyItemKey == null) {
                    val record = event.record
                    busyItemKey = record.taskId
                    launch {
                        try {
                            coordinator.resumeTask(record.packageName)
                                .onSuccess {
                                    val label = appsByPackage[record.packageName]?.packageLabel
                                        ?.ifBlank { record.packageName }
                                        ?: record.packageName
                                    floatingHudController.show(
                                        packageName = record.packageName,
                                        packageLabel = label,
                                        taskId = record.taskId,
                                        taskDir = record.taskDir,
                                    )
                                    messages.add(
                                        UiMessage.Success(
                                            message = taskResumedTemplate.replace("%s", record.packageName),
                                        ),
                                    )
                                }
                                .onFailure { err ->
                                    val detail = err.message?.ifBlank { null } ?: err.javaClass.simpleName
                                    messages.add(
                                        UiMessage.Error(
                                            message = operationFailedTemplate.replace("%s", detail),
                                            error = err,
                                        ),
                                    )
                                }
                        } finally {
                            busyItemKey = null
                            refreshTrigger++
                        }
                    }
                }
            }

            is TasksUiEvent.ExportTaskArtifacts -> {
                if (busyItemKey == null) {
                    val record = event.record
                    busyItemKey = record.taskId
                    launch {
                        try {
                            val targetDir = DexforgePaths.exportDir(record.taskId)
                            coordinator.exportArtifacts(
                                taskDir = record.taskDir,
                                destinationDir = targetDir,
                            ).onSuccess { files ->
                                if (files.isNotEmpty()) {
                                    val msg = exportSuccessTemplate
                                        .replaceFirst("0", files.size.toString())
                                        .replace("%s", targetDir)
                                    messages.add(UiMessage.Success(message = msg))
                                } else {
                                    messages.add(UiMessage.Warning(message = nothingToExportMsg))
                                }
                            }.onFailure { err ->
                                val detail = err.message?.ifBlank { null } ?: err.javaClass.simpleName
                                messages.add(
                                    UiMessage.Error(
                                        message = operationFailedTemplate.replace("%s", detail),
                                        error = err,
                                    ),
                                )
                            }
                        } finally {
                            busyItemKey = null
                            refreshTrigger++
                        }
                    }
                }
            }

            is TasksUiEvent.DeleteTaskRecord -> {
                if (busyItemKey == null) {
                    val record = event.record
                    busyItemKey = record.taskId
                    launch {
                        try {
                            coordinator.deleteTaskRecord(record.taskDir)
                                .onSuccess {
                                    launch { runCatching { environmentRepository.refreshRuntimeStats() } }
                                    messages.add(
                                        UiMessage.Success(
                                            message = recordDeletedTemplate.replace("%s", record.taskId),
                                        ),
                                    )
                                }
                                .onFailure { err ->
                                    val detail = err.message?.ifBlank { null } ?: err.javaClass.simpleName
                                    messages.add(
                                        UiMessage.Error(
                                            message = operationFailedTemplate.replace("%s", detail),
                                            error = err,
                                        ),
                                    )
                                }
                        } finally {
                            busyItemKey = null
                            refreshTrigger++
                        }
                    }
                }
            }

            TasksUiEvent.CleanFinishedHistory -> {
                if (!isRefreshing && busyItemKey == null) {
                    val finishedDirs = taskRecords
                        .filter { it.isTerminal || it.processPid == null }
                        .map { it.taskDir }
                    if (finishedDirs.isNotEmpty()) {
                        isRefreshing = true
                        launch {
                            try {
                                coordinator.deleteTaskRecords(finishedDirs)
                                    .onSuccess { deletedCount ->
                                        launch { runCatching { environmentRepository.refreshRuntimeStats() } }
                                        messages.add(
                                            UiMessage.Success(
                                                message = historyCleanedTemplate.replaceFirst(
                                                    "0",
                                                    deletedCount.toString(),
                                                ),
                                            ),
                                        )
                                    }
                                    .onFailure { err ->
                                        val detail = err.message?.ifBlank { null } ?: err.javaClass.simpleName
                                        messages.add(
                                            UiMessage.Error(
                                                message = operationFailedTemplate.replace("%s", detail),
                                                error = err,
                                            ),
                                        )
                                    }
                            } finally {
                                isRefreshing = false
                                refreshTrigger++
                            }
                        }
                    }
                }
            }

            is TasksUiEvent.ShowMessage -> {
                messages.add(event.message)
            }

            is TasksUiEvent.RemoveMessage -> {
                messages.removeAll { it.id == event.id }
            }
        }
    }

    return TasksUiState(
        isInitialLoaded = isInitialLoaded,
        isRefreshing = isRefreshing,
        busyItemKey = busyItemKey,
        searchQuery = searchQuery,
        selectedFilter = selectedFilter,
        injectedConfigs = injectedConfigs,
        taskRecords = taskRecords,
        appsByPackage = appsByPackage,
        messages = messages.toList(),
        eventSink = wrapEventSink(eventSink),
    )
}
