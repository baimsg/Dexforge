package com.baimsg.ui.apps.task

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.data.task.TaskObserver
import com.baimsg.ui.routing.TaskMonitorScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

/**
 * 脱壳与代码还原任务实时监控业务 Presenter（Task Monitor Presenter）。
 *
 * ## 职责与生命周期
 * 遵循 Circuit 架构模式：
 * 1. 订阅 [TaskObserver.observe] 所暴露的响应式 Flow 数据流，驱动界面实时重绘；
 * 2. 接收并处理用户交互事件：强制停止任务（[TaskMonitorUiEvent.StopTask]）、
 *    产物提取与导出（[TaskMonitorUiEvent.ExportArtifacts]）以及页面导航（[TaskMonitorUiEvent.Back]）；
 * 3. 维护局部交互与反馈状态（如导出提示、操作中状态等）。
 *
 * @param screen 当前监控屏幕对应的静态路由参数契约 [TaskMonitorScreen]
 * @param coordinator DexForge 任务编排门面，用于执行任务终止与产物导出
 * @param observer 协议文件监听引擎，用于实时轮询解析 `manifest.json` 与 `events.jsonl`
 * @param navigator Circuit 导航控制器
 * @return 组装完成的不可变 [TaskMonitorUiState]
 */
@CircuitInject(TaskMonitorScreen::class, AppScope::class)
@Composable
public fun TaskMonitorPresenter(
    screen: TaskMonitorScreen,
    coordinator: TaskCoordinator,
    observer: TaskObserver,
    navigator: Navigator,
): TaskMonitorUiState {
    val coroutineScope = rememberCoroutineScope()

    // 状态流订阅：持续观测底层协议快照
    val snapshot by remember(screen.taskDir, screen.packageName) {
        observer.observe(
            taskDir = screen.taskDir,
            targetPackage = screen.packageName,
        )
    }.collectAsState(initial = null)

    var isStopping by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    return TaskMonitorUiState(
        packageName = screen.packageName,
        packageLabel = screen.packageLabel,
        taskId = screen.taskId,
        taskDir = screen.taskDir,
        snapshot = snapshot,
        isStopping = isStopping,
        isExporting = isExporting,
        exportMessage = exportMessage,
    ) { event ->
        when (event) {
            TaskMonitorUiEvent.Back -> navigator.pop()

            TaskMonitorUiEvent.StopTask -> {
                if (!isStopping) {
                    isStopping = true
                    coroutineScope.launch {
                        try {
                            coordinator.stopTask(screen.packageName)
                        } finally {
                            isStopping = false
                        }
                    }
                }
            }

            TaskMonitorUiEvent.ExportArtifacts -> {
                if (!isExporting) {
                    isExporting = true
                    coroutineScope.launch {
                        try {
                            val targetDir = "/sdcard/Download/Dexforge/${screen.taskId}"
                            val result = coordinator.exportArtifacts(
                                taskDir = screen.taskDir,
                                destinationDir = targetDir,
                            )
                            result.onSuccess { files ->
                                exportMessage = if (files.isNotEmpty()) {
                                    "已成功导出 ${files.size} 个 DEX 文件至: $targetDir"
                                } else {
                                    "未在产物目录中发现可导出的 DEX 文件"
                                }
                            }.onFailure { error ->
                                exportMessage = "导出产物失败: ${error.message ?: "未知 I/O 错误"}"
                            }
                        } finally {
                            isExporting = false
                        }
                    }
                }
            }

            TaskMonitorUiEvent.DismissExportMessage -> {
                exportMessage = null
            }
        }
    }
}
