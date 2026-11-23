package com.baimsg.ui.home

import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.routing.AppsScreen
import com.baimsg.ui.routing.DashboardScreen
import com.baimsg.ui.routing.TasksScreen
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.CircuitUiEvent
import com.slack.circuit.runtime.CircuitUiState
import com.slack.circuit.runtime.screen.Screen

/**
 * 底部主导航栏的三个一级 Tab 枚举。
 */
public enum class HomeTab(
    public val screen: Screen,
    public val selectedIcon: ImageVector,
    public val unselectedIcon: ImageVector,
) {
    DASHBOARD(
        screen = DashboardScreen,
        selectedIcon = BmIcons.DashboardFilled,
        unselectedIcon = BmIcons.Dashboard,
    ),
    APPS(
        screen = AppsScreen,
        selectedIcon = BmIcons.AppsFilled,
        unselectedIcon = BmIcons.Apps,
    ),
    TASKS(
        screen = TasksScreen,
        selectedIcon =   BmIcons.AssignmentFilled,
        unselectedIcon = BmIcons.Assignment,
    ),
}

@Stable
public data class HomeUiState(
    public val selectedTab: HomeTab,
    public val eventSink: (HomeUiEvent) -> Unit,
) : CircuitUiState

public sealed interface HomeUiEvent : CircuitUiEvent {
    public data class SelectTab(public val tab: HomeTab) : HomeUiEvent
    public data class ChildNav(public val navEvent: NavEvent) : HomeUiEvent
}
