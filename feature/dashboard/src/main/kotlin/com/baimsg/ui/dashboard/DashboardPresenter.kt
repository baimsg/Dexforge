package com.baimsg.ui.dashboard

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.baimsg.data.environment.EnvironmentRepository
import com.baimsg.data.environment.PrivilegeRepository
import com.baimsg.framework.mcp.server.McpServerController
import com.baimsg.framework.mcp.service.McpForegroundService
import com.baimsg.type.environment.ArtifactVerifyStatus
import com.baimsg.ui.routing.DashboardScreen
import com.baimsg.ui.routing.SettingsScreen
import com.baimsg.ui.wrapEventSink
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@CircuitInject(DashboardScreen::class, AppScope::class)
@Composable
internal fun DashboardPresenter(
    privilegeRepository: PrivilegeRepository,
    environmentRepository: EnvironmentRepository,
    mcpController: McpServerController,
    application: Application,
    navigator: Navigator,
): DashboardUiState {
    val coroutineScope = rememberCoroutineScope()

    var isCheckingEnv by remember { mutableStateOf(false) }
    var rootGranted by remember { mutableStateOf(privilegeRepository.isRootGranted()) }
    val environment by environmentRepository.environment.collectAsState()
    var message by remember { mutableStateOf<DashboardMessage?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    val rootServiceActive by privilegeRepository.rootServiceConnected.collectAsState()
    val mcpRunning by mcpController.isRunning.collectAsState()
    val mcpPort by mcpController.port.collectAsState()
    val mcpActiveClients by mcpController.activeClientCount.collectAsState()

    LaunchedEffect(refreshTrigger) {
        if (environment != null && refreshTrigger == 0) {
            return@LaunchedEffect
        }
        isCheckingEnv = true
        try {
            // 首次进入时主动获取/复用 Root Shell，避免已授权设备冷启动第一帧因 CachedShell 尚未初始化而误报未授权
            rootGranted = privilegeRepository.isRootGranted() || privilegeRepository.requestRoot()
            if (rootGranted) {
                privilegeRepository.ensureRootServiceConnected()
            }
            // 系统 release.json 与 ART SHA-256 校验无需 Root 即可直读；
            // 若已有 Root，则同时统计 no-dexopt 名单、注入配置及 installd 特权兜底校验。
            environmentRepository.probe(includeRootStats = rootGranted)
        } finally {
            isCheckingEnv = false
        }
    }

    val eventSink: CoroutineScope.(DashboardUiEvent) -> Unit = { event ->
        when (event) {
            DashboardUiEvent.RefreshEnv -> {
                if (!isCheckingEnv) {
                    refreshTrigger++
                }
            }

            DashboardUiEvent.RequestRootAndConnect -> {
                coroutineScope.launch {
                    isCheckingEnv = true
                    try {
                        if (!rootGranted) {
                            rootGranted = privilegeRepository.requestRoot()
                        } else {
                            privilegeRepository.ensureRootServiceConnected()
                        }
                        if (rootGranted) {
                            refreshTrigger++
                        } else {
                            message = DashboardMessage.RootDenied
                        }
                    } finally {
                        isCheckingEnv = false
                    }
                }
            }

            DashboardUiEvent.CleanAllInjectedConfigs -> {
                coroutineScope.launch {
                    val cleaned = environmentRepository.cleanInjectedConfigs()
                    message = DashboardMessage.ConfigsCleaned(cleaned)
                    refreshTrigger++
                }
            }

            DashboardUiEvent.ToggleMcpServer -> {
                if (mcpRunning) {
                    McpForegroundService.stop(application)
                } else {
                    McpForegroundService.start(application, mcpPort)
                }
            }

            DashboardUiEvent.OpenSettings -> {
                navigator.goTo(SettingsScreen)
            }

            DashboardUiEvent.MessageShown -> {
                message = null
            }

            is DashboardUiEvent.Copied -> {
                message = DashboardMessage.Copied(event.text)
            }
        }
    }

    return DashboardUiState(
        isCheckingEnv = isCheckingEnv,
        rootGranted = rootGranted,
        rootServiceActive = rootServiceActive,
        releaseId = environment?.releaseManifest?.releaseId?.ifBlank { null },
        releaseLabel = environment?.releaseManifest?.label?.ifBlank { null },
        art64PatchedStatus = environment?.libart64Verification?.status ?: ArtifactVerifyStatus.FAILED,
        art32PatchedStatus = environment?.libart32Verification?.status ?: ArtifactVerifyStatus.FAILED,
        installdPatchedStatus = environment?.installd64Verification?.status ?: ArtifactVerifyStatus.FAILED,
        noDexoptPackages = environment?.noDexoptPackages.orEmpty(),
        activeInjectedConfigsCount = environment?.activeConfigsCount ?: 0,
        totalTasksCount = environment?.totalTasksCount ?: 0,
        mcpRunning = mcpRunning,
        mcpPort = mcpPort,
        mcpActiveClients = mcpActiveClients,
        message = message,
        eventSink = wrapEventSink(eventSink)
    )
}
