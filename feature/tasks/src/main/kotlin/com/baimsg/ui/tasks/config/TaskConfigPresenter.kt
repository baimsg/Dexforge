package com.baimsg.ui.tasks.config

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.data.environment.EnvironmentRepository
import com.baimsg.data.task.DexforgePaths
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.domain.observers.ObserverAppDetails
import com.baimsg.model.task.TaskConfig
import com.baimsg.ui.UiMessage
import com.baimsg.ui.routing.TaskConfigScreen
import com.baimsg.ui.routing.TaskMonitorScreen
import com.baimsg.ui.tasks.config.strings.TaskConfigStrings
import com.baimsg.ui.tasks.hud.TaskFloatingHudController
import com.baimsg.ui.wrapEventSink
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * 脱壳与代码还原任务配置页的业务 Presenter（Task Config Presenter）。
 *
 * ## 职责与生命周期
 * 1. **目标应用元数据与现有配置读取**：通过 [ObserverAppDetails] 响应式读取目标包名详情，
 *    并在进入页面时通过 [TaskCoordinator.readConfig] 读取目标沙箱已有的 `config.json` 回填刷新界面；
 * 2. **实时免编译策略控制**：联动 [EnvironmentRepository] 实时读取并切换目标应用的 `no-dexopt` 白名单状态；
 * 3. **保存配置 / 保存并启动**：支持仅保存注入 `config.json`（[TaskConfigUiEvent.SaveConfig]），
 *    或保存注入后立即强杀并冷启动目标应用流转至 [TaskMonitorScreen]（[TaskConfigUiEvent.StartTask]）。
 */
@CircuitInject(TaskConfigScreen::class, AppScope::class)
@Composable
public fun TaskConfigPresenter(
    screen: TaskConfigScreen,
    observerAppDetails: ObserverAppDetails,
    environmentRepository: EnvironmentRepository,
    coordinator: TaskCoordinator,
    floatingHudController: TaskFloatingHudController,
    navigator: Navigator,
): TaskConfigUiState {
    val app by observerAppDetails.flow.collectAsState(initial = null)
    val environment by environmentRepository.environment.collectAsState()
    val isAlreadyNoDexopt = screen.packageName in environment?.noDexoptPackages.orEmpty()

    var loadedConfig by remember { mutableStateOf<TaskConfig?>(null) }
    var configLoadVersion by remember { mutableIntStateOf(0) }
    var isConfigLoaded by remember { mutableStateOf(false) }
    var isSavingConfig by remember { mutableStateOf(false) }
    var isCleaningConfig by remember { mutableStateOf(false) }
    var isStartingTask by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<UiMessage>() }

    val configSaveSuccessTemplate = TaskConfigStrings.ConfigSaveSuccess.asString("%s")
    val configSaveFailedPrefix = TaskConfigStrings.ConfigSaveFailed.asString()
    val configCleanedSuccessTemplate = TaskConfigStrings.ConfigCleanedSuccess.asString("%s")
    val configCleanFailedPrefix = TaskConfigStrings.ConfigCleanFailed.asString()
    val taskStartFailedPrefix = TaskConfigStrings.TaskStartFailed.asString()
    val noDexoptEnabledTemplate = TaskConfigStrings.NoDexoptEnabledSuccess.asString("%s")
    val noDexoptDisabledTemplate = TaskConfigStrings.NoDexoptDisabledSuccess.asString("%s")
    val noDexoptUpdateFailedPrefix = TaskConfigStrings.NoDexoptUpdateFailed.asString()

    LaunchedEffect(screen.packageName) {
        observerAppDetails(ObserverAppDetails.Prams(packageName = screen.packageName))
        coordinator.readConfig(screen.packageName).onSuccess { existing ->
            if (existing != null) {
                loadedConfig = existing
                configLoadVersion++
            }
        }
        isConfigLoaded = true
    }

    LaunchedEffect(Unit) {
        if (environment == null) {
            runCatching { environmentRepository.probe() }
        }
    }

    val eventSink: CoroutineScope.(TaskConfigUiEvent) -> Unit = { event ->
        when (event) {
            TaskConfigUiEvent.Back -> {
                if (!isSavingConfig && !isCleaningConfig && !isStartingTask) {
                    navigator.pop()
                }
            }

            TaskConfigUiEvent.CleanConfig -> {
                if (!isSavingConfig && !isCleaningConfig && !isStartingTask) {
                    isCleaningConfig = true
                    launch {
                        val pkg = screen.packageName
                        logI("Cleaning injected task config for $pkg")
                        val result = coordinator.cleanConfig(pkg)
                        isCleaningConfig = false

                        if (result.isSuccess) {
                            loadedConfig = null
                            launch {
                                runCatching { environmentRepository.refreshRuntimeStats() }
                            }
                            messages.add(
                                UiMessage.Success(
                                    message = configCleanedSuccessTemplate.replace("%s", pkg),
                                ),
                            )
                        } else {
                            val exception = result.exceptionOrNull()
                            logE("Failed to clean task config for $pkg", exception)
                            val detail = exception?.message?.ifBlank { null }
                                ?: exception?.javaClass?.simpleName.orEmpty()
                            val errorMessage = if (detail.isNotBlank()) {
                                "$configCleanFailedPrefix: $detail"
                            } else {
                                configCleanFailedPrefix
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

            is TaskConfigUiEvent.ToggleNoDexopt -> {
                launch {
                    val pkg = screen.packageName
                    val result = environmentRepository.setNoDexopt(
                        packageName = pkg,
                        enabled = event.enabled,
                    )
                    if (result.isSuccess) {
                        val isNowActive = result.getOrDefault(event.enabled)
                        val msg = if (isNowActive) {
                            noDexoptEnabledTemplate.replace("%s", pkg)
                        } else {
                            noDexoptDisabledTemplate.replace("%s", pkg)
                        }
                        messages.add(UiMessage.Success(message = msg))
                    } else {
                        val err = result.exceptionOrNull()
                        val detail = err?.message?.ifBlank { null }
                        val errMsg = if (!detail.isNullOrBlank()) {
                            "$noDexoptUpdateFailedPrefix: $detail"
                        } else {
                            noDexoptUpdateFailedPrefix
                        }
                        messages.add(
                            UiMessage.Error(
                                message = errMsg,
                                error = err,
                            ),
                        )
                    }
                }
            }

            is TaskConfigUiEvent.SaveConfig -> {
                if (!isSavingConfig && !isCleaningConfig && !isStartingTask) {
                    isSavingConfig = true
                    launch {
                        val pkg = screen.packageName
                        val targetUid = app?.uid
                        logI("Saving task config for $pkg (taskId=${event.config.task.id}, uid=$targetUid)")

                        val result = coordinator.saveConfig(
                            packageName = pkg,
                            config = event.config,
                            autoEnableNoDexopt = isAlreadyNoDexopt,
                            targetUid = targetUid,
                        )
                        isSavingConfig = false

                        if (result.isSuccess) {
                            val savedPath = result.getOrDefault("")
                            loadedConfig = event.config
                            launch {
                                runCatching { environmentRepository.refreshRuntimeStats() }
                            }
                            messages.add(
                                UiMessage.Success(
                                    message = configSaveSuccessTemplate.replace("%s", savedPath),
                                ),
                            )
                        } else {
                            val exception = result.exceptionOrNull()
                            logE("Failed to save task config for $pkg", exception)
                            val detail = exception?.message?.ifBlank { null }
                                ?: exception?.javaClass?.simpleName.orEmpty()
                            val errorMessage = if (detail.isNotBlank()) {
                                "$configSaveFailedPrefix: $detail"
                            } else {
                                configSaveFailedPrefix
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

            is TaskConfigUiEvent.StartTask -> {
                if (!isSavingConfig && !isCleaningConfig && !isStartingTask) {
                    isStartingTask = true
                    launch {
                        val pkg = screen.packageName
                        val targetUid = app?.uid
                        val packageLabel = app?.packageLabel?.ifBlank { pkg } ?: pkg
                        logI("Initiating task for $pkg (taskId=${event.config.task.id}, uid=$targetUid)")

                        val result = coordinator.startTask(
                            packageName = pkg,
                            config = event.config,
                            autoEnableNoDexopt = isAlreadyNoDexopt,
                            targetUid = targetUid,
                        )
                        isStartingTask = false

                        if (result.isSuccess) {
                            logI("Task started successfully for $pkg")
                            launch {
                                runCatching { environmentRepository.refreshRuntimeStats() }
                            }
                            val taskDir = DexforgePaths.taskDir(event.config.output.root, event.config.task.id)
                            floatingHudController.show(
                                packageName = pkg,
                                packageLabel = packageLabel,
                                taskId = event.config.task.id,
                                taskDir = taskDir,
                            )
                            navigator.pop()
                            navigator.goTo(
                                TaskMonitorScreen(
                                    packageName = pkg,
                                    packageLabel = packageLabel,
                                    taskId = event.config.task.id,
                                    taskDir = taskDir,
                                ),
                            )
                        } else {
                            val exception = result.exceptionOrNull()
                            logE("Failed to start task for $pkg", exception)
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

            is TaskConfigUiEvent.ShowMessage -> {
                messages.add(event.message)
            }

            is TaskConfigUiEvent.RemoveMessage -> {
                messages.removeAll { it.id == event.id }
            }
        }
    }

    return TaskConfigUiState(
        packageName = screen.packageName,
        app = app,
        loadedConfig = loadedConfig,
        configLoadVersion = configLoadVersion,
        isConfigLoaded = isConfigLoaded,
        isAlreadyNoDexopt = isAlreadyNoDexopt,
        isSavingConfig = isSavingConfig,
        isCleaningConfig = isCleaningConfig,
        isStartingTask = isStartingTask,
        messages = messages.toList(),
        eventSink = wrapEventSink(eventSink),
    )
}
