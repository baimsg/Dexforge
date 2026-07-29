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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.baimsg.ui.tutorial.composable.TutorialBottomBar
import com.baimsg.ui.tutorial.section.BatteryOptimizationSheet
import com.baimsg.ui.tutorial.section.QueryAllPackagesSheet
import com.baimsg.ui.tutorial.section.WelcomeSheet
import com.baimsg.ui.tutorial.strings.TutorialStrings
import dev.zacsweers.metrox.viewmodel.metroViewModel
import kotlinx.coroutines.launch

@Composable
public fun TutorialUiRoot(
    onComplete: () -> Unit,
    viewModel: TutorialViewModel = metroViewModel(),
) {
    val uiState by viewModel.state.collectAsStateWithLifecycle()
    val pagerState = rememberPagerState(pageCount = { uiState.sheets.size })
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val currentOnComplete by rememberUpdatedState(onComplete)
    val currentCompletionFailedMessage by rememberUpdatedState(
        TutorialStrings.CompletionFailed.asString(),
    )

    val batteryOptimizationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.accept(TutorialAction.RefreshPermissions)
    }

    val appDetailsSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.accept(TutorialAction.RefreshPermissions)
    }

    val installedAppsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { isGranted ->
        viewModel.accept(TutorialAction.RefreshPermissions)
        if (!isGranted) {
            appDetailsSettingsLauncher.launch(context.applicationDetailsIntent())
        }
    }

    LaunchedEffect(viewModel, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effects.collect { effect ->
                when (effect) {
                    TutorialEffect.OpenBatteryOptimizationSettings ->
                        batteryOptimizationLauncher.launch(
                            context.batteryOptimizationIntent(),
                        )

                    is TutorialEffect.RequestInstalledAppsAccess -> {
                        val runtimePermission = effect.runtimePermission
                        if (runtimePermission == null) {
                            appDetailsSettingsLauncher.launch(
                                context.applicationDetailsIntent(),
                            )
                        } else {
                            installedAppsPermissionLauncher.launch(runtimePermission)
                        }
                    }

                    TutorialEffect.Completed -> currentOnComplete()
                    TutorialEffect.CompletionFailed -> launch {
                        snackbarHostState.showSnackbar(
                            message = currentCompletionFailedMessage,
                        )
                    }
                }
            }
        }
    }

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        viewModel.accept(TutorialAction.RefreshPermissions)
    }

    TutorialUi(
        uiState = uiState,
        pagerState = pagerState,
        snackbarHostState = snackbarHostState,
        onNextClick = {
            if (pagerState.isLastPage) {
                viewModel.accept(TutorialAction.Complete)
            } else {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage + 1)
                }
            }
        },
        actions = viewModel::accept,
    )

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = pagerState.canNavigateBack,
        onBackCompleted = {
            if (!uiState.isCompleting) {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(pagerState.currentPage - 1)
                }
            }
        },
    )
}

@Composable
internal fun TutorialUi(
    uiState: TutorialUiState,
    pagerState: PagerState,
    snackbarHostState: SnackbarHostState,
    onNextClick: () -> Unit,
    actions: (TutorialAction) -> Unit,
) {
    Scaffold(
        bottomBar = {
            TutorialBottomBar(
                pagerState = pagerState,
                isLastPage = pagerState.isLastPage,
                enabled = !uiState.isCompleting,
                onNextClick = onNextClick,
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.testTag("TutorialScreen"),
    ) { contentPadding ->
        HorizontalPager(
            state = pagerState,
            key = { page -> uiState.sheets[page] },
            userScrollEnabled = !uiState.isCompleting,
            modifier = Modifier.testTag("TutorialPager"),
        ) { page ->
            when (uiState.sheets[page]) {
                TutorialSheet.WELCOME -> WelcomeSheet(
                    contentPadding = contentPadding,
                )

                TutorialSheet.BATTERY_OPTIMIZATION -> BatteryOptimizationSheet(
                    contentPadding = contentPadding,
                    isIgnoringBatteryOptimizations =
                        uiState.isIgnoringBatteryOptimizations,
                    onSetBatteryOptimization = {
                        actions(TutorialAction.RequestBatteryOptimization)
                    },
                )

                TutorialSheet.QUERY_ALL_PACKAGES -> QueryAllPackagesSheet(
                    contentPadding = contentPadding,
                    canQueryAllPackages = uiState.canQueryAllPackages,
                    onRequestInstalledAppsAccess = {
                        actions(TutorialAction.RequestInstalledAppsAccess)
                    },
                )
            }
        }
    }
}

internal val PagerState.isLastPage: Boolean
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
