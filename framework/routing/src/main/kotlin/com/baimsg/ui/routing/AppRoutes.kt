package com.baimsg.ui.routing

import com.slack.circuit.runtime.screen.Screen
import kotlinx.parcelize.Parcelize

@Parcelize
public data object HomeScreen : Screen

@Parcelize
public data object DashboardScreen : Screen

@Parcelize
public data object AppsScreen : Screen

@Parcelize
public data object TasksScreen : Screen

@Parcelize
public data object SettingsScreen : Screen

@Parcelize
public data class TutorialScreen(
    public val entryPoint: TutorialEntryPoint,
) : Screen

@Parcelize
public data class TaskConfigScreen(
    public val packageName: String,
) : Screen

@Parcelize
public data class TaskMonitorScreen(
    public val packageName: String,
    public val packageLabel: String,
    public val taskId: String,
    public val taskDir: String,
) : Screen

public enum class TutorialEntryPoint {
    FIRST_RUN,
    SETTINGS,
}
