package com.baimsg.ui.apps.dashboard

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
import com.baimsg.data.environment.DexforgeEnvironment
import com.baimsg.data.environment.EnvironmentRepository
import com.baimsg.data.environment.PrivilegeRepository
import com.baimsg.framework.mcp.server.McpServerController
import com.baimsg.framework.mcp.service.McpForegroundService
import com.baimsg.ui.routing.DashboardScreen
import com.baimsg.ui.routing.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

@CircuitInject(DashboardScreen::class, AppScope::class)
@Composable
public fun DashboardPresenter(
    privilegeRepository: PrivilegeRepository,
    environmentRepository: EnvironmentRepository,
    mcpController: McpServerController,
    application: Application,
    navigator: Navigator,
): DashboardUiState {
    val coroutineScope = rememberCoroutineScope()

    var isCheckingEnv by remember { mutableStateOf(false) }
    var rootGranted by remember { mutableStateOf(privilegeRepository.isRootGranted()) }
    var environment by remember { mutableStateOf<DexforgeEnvironment?>(null) }
    var message by remember { mutableStateOf<DashboardMessage?>(null) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    val rootServiceActive by privilegeRepository.rootServiceConnected.collectAsState()
    val mcpRunning by mcpController.isRunning.collectAsState()
    val mcpPort by mcpController.port.collectAsState()
    val mcpActiveClients by mcpController.activeClientCount.collectAsState()

    LaunchedEffect(refreshTrigger) {
        isCheckingEnv = true
        try {
            rootGranted = privilegeRepository.isRootGranted()
            if (rootGranted) {
                privilegeRepository.ensureRootServiceConnected()
                environment = environmentRepository.probe()
            }
        } finally {
            isCheckingEnv = false
        }
    }

    return DashboardUiState(
        isCheckingEnv = isCheckingEnv,
        rootGranted = rootGranted,
        rootServiceActive = rootServiceActive,
        art64Patched = environment?.art64Patched == true,
        art32Patched = environment?.art32Patched == true,
        noDexoptPackages = environment?.noDexoptPackages.orEmpty(),
        activeInjectedConfigsCount = environment?.activeConfigsCount ?: 0,
        totalTasksCount = environment?.totalTasksCount ?: 0,
        mcpRunning = mcpRunning,
        mcpPort = mcpPort,
        mcpActiveClients = mcpActiveClients,
        message = message,
    ) { event ->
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
                        rootGranted = privilegeRepository.requestRoot()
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
}
