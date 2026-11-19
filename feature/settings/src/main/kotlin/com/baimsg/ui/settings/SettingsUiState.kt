package com.baimsg.ui.settings

import androidx.compose.runtime.Stable
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * 设置界面响应式 UI 状态契约（Settings UI State）。
 */
@Stable
public data class SettingsUiState(
    public val rootGranted: Boolean,
    public val isRequestingRoot: Boolean,
    public val rootRequestFailed: Boolean,
    public val rootServiceActive: Boolean,
    public val mcpRunning: Boolean,
    public val mcpPort: Int,
    public val mcpActiveClients: Int,
    public val eventSink: (SettingsUiEvent) -> Unit,
) : CircuitUiState

/**
 * 设置界面用户交互事件。
 */
public sealed interface SettingsUiEvent : CircuitUiEvent {
    public data object Back : SettingsUiEvent
    public data object OpenTutorial : SettingsUiEvent
    public data object RequestRoot : SettingsUiEvent
    public data object ConnectRootService : SettingsUiEvent
    public data object ToggleMcpServer : SettingsUiEvent
}
