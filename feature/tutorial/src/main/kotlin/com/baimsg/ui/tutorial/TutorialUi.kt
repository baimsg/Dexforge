package com.baimsg.ui.tutorial

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.core.net.toUri
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.baimsg.ui.routing.TutorialScreen
import com.baimsg.ui.tutorial.composable.TutorialBottomBar
import com.baimsg.ui.tutorial.section.BatteryOptimizationSheet
import com.baimsg.ui.tutorial.section.QueryAllPackagesSheet
import com.baimsg.ui.tutorial.section.WelcomeSheet
import com.baimsg.ui.tutorial.strings.TutorialStrings
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

@CircuitInject(TutorialScreen::class, AppScope::class)
@Composable
public fun TutorialUi(
    state: TutorialUiState,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { state.sheets.size })
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val batteryOptimizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        state.eventSink(TutorialUiEvent.RefreshPermissions)
    }

    val appDetailsSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        state.eventSink(TutorialUiEvent.RefreshPermissions)
    }

    val installedAppsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        state.eventSink(TutorialUiEvent.RefreshPermissions)
        if (!isGranted) {
            appDetailsSettingsLauncher.launch(context.applicationDetailsIntent())
        }
    }

    LaunchedEffect(Unit) {
        state.eventSink(TutorialUiEvent.RefreshPermissions)
    }

    if (state.showCompletionFailure) {
        val message = TutorialStrings.CompletionFailed.asString()
        LaunchedEffect(state.showCompletionFailure, message) {
            snackbarHostState.showSnackbar(message = message)
            state.eventSink(TutorialUiEvent.CompletionFailureShown)
        }
    }

    Scaffold(
        bottomBar = {
            TutorialBottomBar(
                pagerState = pagerState,
                isLastPage = pagerState.isLastPage,
                enabled = !state.isCompleting &&
                    (!pagerState.isLastPage || state.canComplete),
                onNextClick = {
                    if (pagerState.isLastPage) {
                        state.eventSink(TutorialUiEvent.Complete)
                    } else {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = modifier.testTag("TutorialScreen"),
    ) { contentPadding ->
        HorizontalPager(
            state = pagerState,
            key = { page -> state.sheets[page] },
            userScrollEnabled = !state.isCompleting,
            modifier = Modifier.testTag("TutorialPager"),
        ) { page ->
            when (state.sheets[page]) {
                TutorialSheet.WELCOME -> WelcomeSheet(
                    contentPadding = contentPadding,
                )

                TutorialSheet.BATTERY_OPTIMIZATION -> BatteryOptimizationSheet(
                    contentPadding = contentPadding,
                    isIgnoringBatteryOptimizations = state.isIgnoringBatteryOptimizations,
                    onSetBatteryOptimization = {
                        batteryOptimizationLauncher.launch(
                            context.batteryOptimizationIntent(),
                        )
                    },
                )

                TutorialSheet.QUERY_ALL_PACKAGES -> QueryAllPackagesSheet(
                    contentPadding = contentPadding,
                    canQueryAllPackages = state.canQueryAllPackages,
                    onRequestInstalledAppsAccess = {
                        val runtimePermission = state.installedAppsRuntimePermission
                        if (runtimePermission == null) {
                            appDetailsSettingsLauncher.launch(
                                context.applicationDetailsIntent(),
                            )
                        } else {
                            installedAppsPermissionLauncher.launch(runtimePermission)
                        }
                    },
                )
            }
        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = pagerState.canNavigateBack,
        onBackCompleted = {
            if (!state.isCompleting) {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
            }
        },
    )
}

private val PagerState.isLastPage: Boolean
    get() = pageCount > 0 && currentPage == pageCount - 1

private val PagerState.canNavigateBack: Boolean
    get() = currentPage > 0

private fun Context.batteryOptimizationIntent(): Intent {
    val appSpecificIntent = Intent(
        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
        "package:$packageName".toUri(),
    )
    return appSpecificIntent.takeIf { it.resolveActivity(packageManager) != null }
        ?: Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
}

private fun Context.applicationDetailsIntent(): Intent = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
    "package:$packageName".toUri(),
)
