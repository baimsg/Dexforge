package com.baimsg.ui.tutorial

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.baimsg.ui.composable.themed.Scaffold
import com.baimsg.ui.retainEventFlow
import com.baimsg.ui.tutorial.composable.TutorialBottomBar
import com.baimsg.ui.tutorial.section.BatteryOptimizationSheet
import com.baimsg.ui.tutorial.section.QueryAllPackagesSheet
import com.baimsg.ui.tutorial.section.WelcomeSheet

/**
 * Create by Baimsg on 2025/11/15
 *
 */

internal enum class TutorialSheet {
    WELCOME,
    BATTERY_OPTIMIZATION,
    QUERY_ALL_PACKAGES
}


@Composable
context(uiContext: TutorialUiContext)
public fun TutorialUiRoot(
    onComplete: () -> Unit
) {
    val eventFlow = retainEventFlow<TutorialUiEvent>()
    val uiState = retainTutorialUiPresenter(eventFlow = eventFlow).present()

    TutorialUi(uiState = uiState, onNextClick = {
        eventFlow.tryEmit(TutorialUiEvent.OnNextClick(onComplete))
    }, eventSink = eventFlow::tryEmit)

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = uiState.enabledBack,
        onBackCompleted = { eventFlow.tryEmit(TutorialUiEvent.OnBack) },
    )
}

@Composable
internal fun TutorialUi(
    uiState: TutorialUiState,
    onNextClick: () -> Unit,
    eventSink: (TutorialUiEvent) -> Unit,
) {
    val pageState = uiState.pageState

    Scaffold(
        bottomBar = {
            TutorialBottomBar(
                pagerState = pageState,
                pageCount = uiState.list.size,
                isLastPage = pageState.isLastPage,
                onNextClick = onNextClick,
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.testTag("TutorialScreen"),
    ) { contentPadding ->
        HorizontalPager(state = pageState) {
            when (uiState.list[it]) {
                TutorialSheet.WELCOME -> WelcomeSheet(
                    contentPadding = contentPadding
                )

                TutorialSheet.BATTERY_OPTIMIZATION -> BatteryOptimizationSheet(
                    contentPadding = contentPadding,
                    batteryOptimizationPermission = uiState.batteryOptimizationPermission,
                    onSetBatteryOptimization = { eventSink(TutorialUiEvent.OnSetBatteryOptimization) }
                )

                TutorialSheet.QUERY_ALL_PACKAGES -> QueryAllPackagesSheet(
                    contentPadding = contentPadding,
                    queryAllPackagesPermission = uiState.queryAllPackagesPermission,
                    onRequestInstalledAppsPermission = { eventSink(TutorialUiEvent.OnRequestInstalledAppsPermission) }
                )
            }
        }
    }
}