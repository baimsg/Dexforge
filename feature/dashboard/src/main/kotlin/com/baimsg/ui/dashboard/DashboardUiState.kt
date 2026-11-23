package com.baimsg.ui.dashboard

import androidx.compose.runtime.Stable
import com.baimsg.type.environment.ArtifactVerifyStatus
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 控制台首页（Dashboard Tab）响应式状态契约。
 */
@Stable
internal data class DashboardUiState(
    val isCheckingEnv: Boolean,
    val rootGranted: Boolean,
    val rootServiceActive: Boolean,
    val releaseId: String?,
    val releaseLabel: String?,
    val art64PatchedStatus: ArtifactVerifyStatus,
    val art32PatchedStatus: ArtifactVerifyStatus,
    val installdPatchedStatus: ArtifactVerifyStatus,
    val noDexoptPackages: Set<String>,
    val activeInjectedConfigsCount: Int,
    val totalTasksCount: Int,
    val mcpRunning: Boolean,
    val mcpPort: Int,
    val mcpActiveClients: Int,
    val message: DashboardMessage?,
    val eventSink: (DashboardUiEvent) -> Unit,
) : CircuitUiState

/**
 * 控制台一次性提示消息，文案由 UI 层解析。
 */
internal sealed interface DashboardMessage {
    data object RootDenied : DashboardMessage
    data class ConfigsCleaned(val count: Int) : DashboardMessage
    data class Copied(val text: String) : DashboardMessage
}

internal sealed interface DashboardUiEvent : CircuitUiEvent {
    data object RefreshEnv : DashboardUiEvent
    data object RequestRootAndConnect : DashboardUiEvent
    data object CleanAllInjectedConfigs : DashboardUiEvent
    data object ToggleMcpServer : DashboardUiEvent
    data object OpenSettings : DashboardUiEvent
    data object MessageShown : DashboardUiEvent
    data class Copied(val text: String) : DashboardUiEvent
}
