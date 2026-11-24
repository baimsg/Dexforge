package com.baimsg.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import com.baimsg.ui.compositionlocal.LocalBottomNavigationBarsPadding
import com.baimsg.ui.home.strings.HomeStrings
import com.baimsg.ui.routing.HomeScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.CircuitContent
import dev.zacsweers.metro.AppScope

@CircuitInject(HomeScreen::class, AppScope::class)
@Composable
public fun HomeUi(
    state: HomeUiState,
    modifier: Modifier = Modifier,
) {
    val saveableStateHolder = rememberSaveableStateHolder()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                HomeTab.entries.forEach { tab ->
                    val selected = tab == state.selectedTab
                    val label = when (tab) {
                        HomeTab.DASHBOARD -> HomeStrings.TabDashboard.asString()
                        HomeTab.APPS -> HomeStrings.TabApps.asString()
                        HomeTab.TASKS -> HomeStrings.TabTasks.asString()
                    }
                    NavigationBarItem(
                        selected = selected,
                        onClick = { state.eventSink(HomeUiEvent.SelectTab(tab)) },
                        icon = {
                            Icon(
                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = label,
                            )
                        },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { contentPadding ->
        CompositionLocalProvider(LocalBottomNavigationBarsPadding provides contentPadding) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = contentPadding.calculateBottomPadding()),
            ) {
                key(state.selectedTab) {
                    saveableStateHolder.SaveableStateProvider(state.selectedTab) {
                        CircuitContent(
                            screen = state.selectedTab.screen,
                            onNavEvent = { navEvent ->
                                state.eventSink(HomeUiEvent.ChildNav(navEvent))
                            },
                            key = state.selectedTab,
                        )
                    }
                }
            }
        }
    }
}
