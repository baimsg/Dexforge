package com.baimsg.ui.apps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.domain.interactors.UpdateApps
import com.baimsg.domain.observers.ObserverApps
import com.baimsg.ui.routing.AppsScreen
import com.baimsg.ui.routing.SettingsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import com.slack.circuit.runtime.Navigator
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

/**
 * Create by Baimsg on 2026/9/21
 *
 */
@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
public fun AppsPresenter(
    observerApps: ObserverApps,
    initializedApps: InitializedApps,
    updateApps: UpdateApps,
    navigator: Navigator,
): AppsUiState {
    var query by rememberSaveable { mutableStateOf("") }
    var refreshFailed by remember { mutableStateOf(false) }
    var refreshRequest by remember { mutableLongStateOf(0L) }
    val coroutineScope = rememberCoroutineScope()

    val apps by observerApps.flow.collectAsState(initial = emptyList())
    val initialization by initializedApps.flow.collectAsState(
        initial = InitializedApps.Init.Uninitialized,
    )
    val isRefreshing by updateApps.inProgress.collectAsState(initial = false)

    LaunchedEffect(Unit) {
        initializedApps(Unit)
    }

    LaunchedEffect(query, refreshRequest) {
        observerApps(
            ObserverApps.Params(
                send = refreshRequest,
                loadSettings = true,
                filter = ObserverApps.Filter(query = query.trim()),
            ),
        )
    }

    return AppsUiState(
        initialization = initialization,
        apps = apps,
        query = query,
        isRefreshing = isRefreshing,
        refreshFailed = refreshFailed,
    ) { event ->
        when (event) {
            AppsUiEvent.OpenSettings -> navigator.goTo(SettingsScreen)
            is AppsUiEvent.QueryChanged -> query = event.query
            AppsUiEvent.Refresh -> {
                if (!isRefreshing) {
                    coroutineScope.launch {
                        val result = updateApps(
                            UpdateApps.Params(isUserInitiated = true),
                        )
                        refreshFailed = result.isFailure
                        if (result.isSuccess) {
                            refreshRequest++
                        }
                    }
                }
            }

            AppsUiEvent.RefreshErrorShown -> refreshFailed = false
        }
    }
}