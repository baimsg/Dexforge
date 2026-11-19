package com.baimsg.ui.settings

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.baimsg.data.environment.PrivilegeRepository
import com.baimsg.framework.mcp.server.McpServerController
import com.baimsg.framework.mcp.service.McpForegroundService
import com.baimsg.ui.routing.SettingsScreen
import com.baimsg.ui.routing.TutorialEntryPoint
import com.baimsg.ui.routing.TutorialScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import java.util.concurrent.CancellationException
import kotlinx.coroutines.launch

/**
 * 设置界面业务 Presenter（Settings Presenter）。
 *
 * 负责监听与控制 Root 提权授权、特权 Binder 隧道 (Root Service)、引导重看以及内置 MCP SSE 服务端的开关与前台常驻服务调度。
 */
@CircuitInject(SettingsScreen::class, AppScope::class)
@Composable
public fun SettingsPresenter(
    privilegeRepository: PrivilegeRepository,
    mcpController: McpServerController,
    application: Application,
    navigator: Navigator,
): SettingsUiState {
    var rootGranted by remember { mutableStateOf(privilegeRepository.isRootGranted()) }
    var isRequestingRoot by remember { mutableStateOf(false) }
    var rootRequestFailed by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val rootServiceActive by privilegeRepository.rootServiceConnected.collectAsState()
    val mcpRunning by mcpController.isRunning.collectAsState()
    val mcpPort by mcpController.port.collectAsState()
    val mcpActiveClients by mcpController.activeClientCount.collectAsState()

    LaunchedEffect(rootGranted) {
        if (rootGranted) {
            privilegeRepository.ensureRootServiceConnected()
        }
    }

    return SettingsUiState(
        rootGranted = rootGranted,
        isRequestingRoot = isRequestingRoot,
        rootRequestFailed = rootRequestFailed,
        rootServiceActive = rootServiceActive,
        mcpRunning = mcpRunning,
        mcpPort = mcpPort,
        mcpActiveClients = mcpActiveClients,
    ) { event ->
        when (event) {
            SettingsUiEvent.Back -> navigator.pop()

            SettingsUiEvent.OpenTutorial -> navigator.goTo(
                TutorialScreen(entryPoint = TutorialEntryPoint.SETTINGS),
            )

            SettingsUiEvent.RequestRoot -> {
                if (!rootGranted && !isRequestingRoot) {
                    isRequestingRoot = true
                    rootRequestFailed = false
                    coroutineScope.launch {
                        try {
                            rootGranted = privilegeRepository.requestRoot()
                            rootRequestFailed = !rootGranted
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (_: Throwable) {
                            rootGranted = false
                            rootRequestFailed = true
                        } finally {
                            isRequestingRoot = false
                        }
                    }
                }
            }

            SettingsUiEvent.ConnectRootService -> {
                if (rootGranted && !rootServiceActive) {
                    coroutineScope.launch {
                        privilegeRepository.ensureRootServiceConnected()
                    }
                }
            }

            SettingsUiEvent.ToggleMcpServer -> {
                if (mcpRunning) {
                    McpForegroundService.stop(application)
                } else {
                    McpForegroundService.start(application, mcpPort)
                }
            }
        }
    }
}
