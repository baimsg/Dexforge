package com.baimsg.ui.tutorial

internal enum class TutorialSheet {
    WELCOME,
    BATTERY_OPTIMIZATION,
    QUERY_ALL_PACKAGES,
}

internal data class TutorialUiState(
    val sheets: List<TutorialSheet> = TutorialSheet.entries,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val canQueryAllPackages: Boolean = false,
    val isCompleting: Boolean = false,
)

internal sealed class TutorialAction(val key: String) {
    data object RefreshPermissions : TutorialAction(key = "RefreshPermissions")
    data object RequestBatteryOptimization : TutorialAction(key = "RequestBatteryOptimization")
    data object RequestInstalledAppsAccess : TutorialAction(key = "RequestInstalledAppsAccess")
    data object Complete : TutorialAction(key = "Complete")
}

internal sealed interface TutorialEffect {
    data object OpenBatteryOptimizationSettings : TutorialEffect

    data class RequestInstalledAppsAccess(
        val runtimePermission: String?,
    ) : TutorialEffect

    data object Completed : TutorialEffect
    data object CompletionFailed : TutorialEffect
}
