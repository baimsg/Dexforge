package com.baimsg.ui.apps.dashboard

import androidx.compose.runtime.Stable
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 控制台首页（Dashboard Tab）响应式状态契约。
 */
@Stable
public data class DashboardUiState(
    public val isCheckingEnv: Boolean,
    public val rootGranted: Boolean,
    public val rootServiceActive: Boolean,
    public val art64Patched: Boolean,
    public val art32Patched: Boolean,
    public val noDexoptPackages: Set<String>,
    public val activeInjectedConfigsCount: Int,
    public val totalTasksCount: Int,
    public val mcpRunning: Boolean,
    public val mcpPort: Int,
    public val mcpActiveClients: Int,
    public val message: DashboardMessage?,
    public val eventSink: (DashboardUiEvent) -> Unit,
) : CircuitUiState

/**
 * 控制台一次性提示消息，文案由 UI 层解析。
 */
public sealed interface DashboardMessage {
    public data object RootDenied : DashboardMessage
    public data class ConfigsCleaned(public val count: Int) : DashboardMessage
    public data class Copied(public val text: String) : DashboardMessage
}

public sealed interface DashboardUiEvent : CircuitUiEvent {
    public data object RefreshEnv : DashboardUiEvent
    public data object RequestRootAndConnect : DashboardUiEvent
    public data object CleanAllInjectedConfigs : DashboardUiEvent
    public data object ToggleMcpServer : DashboardUiEvent
    public data object OpenSettings : DashboardUiEvent
    public data object MessageShown : DashboardUiEvent
    public data class Copied(public val text: String) : DashboardUiEvent
}
