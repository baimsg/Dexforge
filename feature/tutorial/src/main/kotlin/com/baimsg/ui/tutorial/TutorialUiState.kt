package com.baimsg.ui.tutorial

import androidx.compose.runtime.Stable
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState

public enum class TutorialSheet {
    WELCOME,
    BATTERY_OPTIMIZATION,
    QUERY_ALL_PACKAGES,
}

@Stable
public data class TutorialUiState(
    val sheets: List<TutorialSheet> = TutorialSheet.entries,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val canQueryAllPackages: Boolean = false,
    val installedAppsRuntimePermission: String? = null,
    val canComplete: Boolean = false,
    val isCompleting: Boolean = false,
    val showCompletionFailure: Boolean = false,
    val eventSink: (TutorialUiEvent) -> Unit,
) : CircuitUiState

public sealed interface TutorialUiEvent : CircuitUiEvent {
    public data object RefreshPermissions : TutorialUiEvent
    public data object Complete : TutorialUiEvent
    public data object CompletionFailureShown : TutorialUiEvent
}
