package com.baimsg.ui.apps

import androidx.compose.runtime.Stable
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.model.AppInfo
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

/**
 * Create by Baimsg on 2026/9/21
 *
 */
@Stable
public data class AppsUiState(
    public val initialization: InitializedApps.Init,
    public val apps: List<AppInfo>,
    public val query: String,
    public val isRefreshing: Boolean,
    public val refreshFailed: Boolean,
    public val eventSink: (AppsUiEvent) -> Unit,
) : CircuitUiState

public sealed interface AppsUiEvent : CircuitUiEvent {
    public data object OpenSettings : AppsUiEvent
    public data class QueryChanged(val query: String) : AppsUiEvent
    public data object Refresh : AppsUiEvent
    public data object RefreshErrorShown : AppsUiEvent
}

