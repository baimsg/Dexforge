package com.baimsg.ui.tutorial

import androidx.compose.foundation.pager.PagerState

/**
 * Create by Baimsg on 2025/11/15
 *
 */
internal data class TutorialUiState(
    val list: List<TutorialSheet>,
    val pageState: PagerState,
    val batteryOptimizationPermission: Boolean,
    val queryAllPackagesPermission: Boolean,
) {
    val enabledBack: Boolean get() = pageState.currentPage != 0
}

internal val PagerState.isLastPage: Boolean
    get() = currentPage == pageCount - 1

internal sealed interface TutorialUiEvent {
    data class OnNextClick(val onComplete: () -> Unit) : TutorialUiEvent
    data object OnBack : TutorialUiEvent

    data object OnSetBatteryOptimization : TutorialUiEvent
    data object OnRequestInstalledAppsPermission : TutorialUiEvent
}
