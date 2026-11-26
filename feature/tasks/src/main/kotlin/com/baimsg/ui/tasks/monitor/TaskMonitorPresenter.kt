package com.baimsg.ui.tasks.monitor

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.baimsg.data.environment.EnvironmentRepository
import com.baimsg.data.task.DexforgePaths
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.data.task.TaskObserver
import com.baimsg.ui.UiMessage
import com.baimsg.ui.routing.TaskConfigScreen
import com.baimsg.ui.routing.TaskMonitorScreen
import com.baimsg.ui.tasks.hud.TaskFloatingHudController
import com.baimsg.ui.tasks.monitor.strings.TaskStrings
import com.baimsg.ui.wrapEventSink
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 脱壳与代码还原任务实时监控业务 Presenter（Task Monitor Presenter）。
 *
 * ## 职责与生命周期
 * 遵循 Circuit 架构模式：
 * 1. 订阅 [TaskObserver.observe] 所暴露的响应式 Flow 数据流，驱动界面实时重绘；
 * 2. 接收并处理用户交互事件：强制停止任务（[TaskMonitorUiEvent.StopTask]）、
 *    断点续跑/重新拉起进程（[TaskMonitorUiEvent.ResumeTask]）、
 *    产物提取与导出（[TaskMonitorUiEvent.ExportArtifacts]）以及跳转配置/返回导航；
 * 3. 联动 [EnvironmentRepository.refreshRuntimeStats] 异步刷新活跃配置与任务计数。
 */
@CircuitInject(TaskMonitorScreen::class, AppScope::class)
@Composable
public fun TaskMonitorPresenter(
    screen: TaskMonitorScreen,
    coordinator: TaskCoordinator,
    observer: TaskObserver,
    environmentRepository: EnvironmentRepository,
    floatingHudController: TaskFloatingHudController,
    navigator: Navigator,
): TaskMonitorUiState {
    var observeGeneration by remember { mutableIntStateOf(0) }
    val isFloatingHudShowing by floatingHudController.isShowing.collectAsState()

    // 状态流订阅：持续观测底层协议快照，支持在断点续跑后重新激活流
    val snapshot by remember(screen.taskDir, screen.packageName, observeGeneration) {
        observer.observe(
            taskDir = screen.taskDir,
            targetPackage = screen.packageName,
        )
    }.collectAsState(initial = null)

    var isStopping by remember { mutableStateOf(false) }
    var isResuming by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var isStoppedByUser by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<UiMessage>() }

    val stopSuccessMsg = TaskStrings.StopSuccess.asString(screen.packageName)
    val stopFailedTemplate = TaskStrings.StopFailed.asString("%s")
    val resumeSuccessMsg = TaskStrings.ResumeSuccess.asString(screen.packageName)
    val resumeFailedTemplate = TaskStrings.ResumeFailed.asString("%s")
    val exportSuccessTemplate = TaskStrings.ExportSuccess.asString(0, "%s")
    val nothingToExportMsg = TaskStrings.NothingToExport.asString()
    val exportFailedTemplate = TaskStrings.ExportFailed.asString("%s")

    val eventSink: CoroutineScope.(TaskMonitorUiEvent) -> Unit = { event ->
        when (event) {
            TaskMonitorUiEvent.Back -> navigator.pop()

            TaskMonitorUiEvent.OpenConfig -> {
                navigator.goTo(TaskConfigScreen(packageName = screen.packageName))
            }

            TaskMonitorUiEvent.ToggleFloatingHud -> {
                if (isFloatingHudShowing) {
                    floatingHudController.dismiss()
                } else {
                    floatingHudController.show(
                        packageName = screen.packageName,
                        packageLabel = screen.packageLabel,
                        taskId = screen.taskId,
                        taskDir = screen.taskDir,
                    )
                }
            }

            TaskMonitorUiEvent.StopTask -> {
                if (!isStopping && !isResuming) {
                    isStopping = true
                    launch {
                        try {
                            coordinator.stopTask(screen.packageName)
                                .onSuccess {
                                    isStoppedByUser = true
                                    launch {
                                        runCatching { environmentRepository.refreshRuntimeStats() }
                                    }
                                    messages.add(UiMessage.Success(message = stopSuccessMsg))
                                }
                                .onFailure { error ->
                                    val reason = error.message?.ifBlank { null }
                                        ?: error.javaClass.simpleName
                                    messages.add(
                                        UiMessage.Error(
                                            message = stopFailedTemplate.replace("%s", reason),
                                            error = error,
                                        ),
                                    )
                                }
                        } finally {
                            isStopping = false
                        }
                    }
                }
            }

            TaskMonitorUiEvent.ResumeTask -> {
                if (!isResuming && !isStopping) {
                    isResuming = true
                    launch {
                        try {
                            coordinator.resumeTask(screen.packageName)
                                .onSuccess {
                                    isStoppedByUser = false
                                    observeGeneration++
                                    floatingHudController.show(
                                        packageName = screen.packageName,
                                        packageLabel = screen.packageLabel,
                                        taskId = screen.taskId,
                                        taskDir = screen.taskDir,
                                    )
                                    messages.add(UiMessage.Success(message = resumeSuccessMsg))
                                }
                                .onFailure { error ->
                                    val reason = error.message?.ifBlank { null }
                                        ?: error.javaClass.simpleName
                                    messages.add(
                                        UiMessage.Error(
                                            message = resumeFailedTemplate.replace("%s", reason),
                                            error = error,
                                        ),
                                    )
                                }
                        } finally {
                            isResuming = false
                        }
                    }
                }
            }

            TaskMonitorUiEvent.ExportArtifacts -> {
                if (!isExporting) {
                    isExporting = true
                    launch {
                        try {
                            val targetDir = DexforgePaths.exportDir(screen.taskId)
                            val result = coordinator.exportArtifacts(
                                taskDir = screen.taskDir,
                                destinationDir = targetDir,
                            )
                            result.onSuccess { files ->
                                if (files.isNotEmpty()) {
                                    val formatted = exportSuccessTemplate
                                        .replaceFirst("0", files.size.toString())
                                        .replace("%s", targetDir)
                                    messages.add(UiMessage.Success(message = formatted))
                                } else {
                                    messages.add(UiMessage.Warning(message = nothingToExportMsg))
                                }
                            }.onFailure { error ->
                                val reason = error.message?.ifBlank { null }
                                    ?: error.javaClass.simpleName
                                messages.add(
                                    UiMessage.Error(
                                        message = exportFailedTemplate.replace("%s", reason),
                                        error = error,
                                    ),
                                )
                            }
                        } finally {
                            isExporting = false
                        }
                    }
                }
            }

            is TaskMonitorUiEvent.ShowMessage -> {
                messages.add(event.message)
            }

            is TaskMonitorUiEvent.RemoveMessage -> {
                messages.removeAll { it.id == event.id }
            }
        }
    }

    return TaskMonitorUiState(
        packageName = screen.packageName,
        packageLabel = screen.packageLabel,
        taskId = screen.taskId,
        taskDir = screen.taskDir,
        snapshot = snapshot,
        isStopping = isStopping,
        isResuming = isResuming,
        isExporting = isExporting,
        isStoppedByUser = isStoppedByUser,
        isFloatingHudShowing = isFloatingHudShowing,
        messages = messages.toList(),
        eventSink = wrapEventSink(eventSink),
    )
}
