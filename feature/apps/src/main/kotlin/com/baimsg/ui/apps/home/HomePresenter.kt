package com.baimsg.ui.apps.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.baimsg.ui.routing.HomeScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.foundation.NavEvent
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope

@CircuitInject(HomeScreen::class, AppScope::class)
@Composable
public fun HomePresenter(
    navigator: Navigator,
): HomeUiState {
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.DASHBOARD) }

    return HomeUiState(
        selectedTab = selectedTab,
    ) { event ->
        when (event) {
            is HomeUiEvent.SelectTab -> {
                selectedTab = event.tab
            }

            is HomeUiEvent.ChildNav -> {
                when (val navEvent = event.navEvent) {
                    is NavEvent.Pop -> navigator.pop(navEvent.result)
                    is NavEvent.GoTo -> navigator.goTo(navEvent.screen)
                    is NavEvent.ResetRoot -> navigator.resetRoot(
                        newRoot = navEvent.newRoot,
                        options = navEvent.options,
                    )
                    else -> Unit
                }
            }
        }
    }
}
