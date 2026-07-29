package com.baimsg.ui.routing

import com.slack.circuit.runtime.screen.Screen
import kotlinx.parcelize.Parcelize

@Parcelize
public data object AppsScreen : Screen

@Parcelize
public data object SettingsScreen : Screen

@Parcelize
public data class TutorialScreen(
    public val entryPoint: TutorialEntryPoint,
) : Screen

public enum class TutorialEntryPoint {
    FIRST_RUN,
    SETTINGS,
}
