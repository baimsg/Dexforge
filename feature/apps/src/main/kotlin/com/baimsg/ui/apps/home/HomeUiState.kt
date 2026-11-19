package com.baimsg.ui.apps.home

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.vector.ImageVector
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
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
    ),
    APPS(
        screen = AppsScreen,
        selectedIcon = Icons.Filled.Apps,
        unselectedIcon = Icons.Outlined.Apps,
    ),
    TASKS(
        screen = TasksScreen,
        selectedIcon = Icons.Filled.Assignment,
        unselectedIcon = Icons.Outlined.Assignment,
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
