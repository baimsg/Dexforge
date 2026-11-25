package com.baimsg.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.domain.interactors.InitializedApps
import com.baimsg.type.AppType
import com.baimsg.ui.UiMessage
import com.baimsg.ui.UiMessageToaster
import com.baimsg.ui.apps.AppsUiEvent.SelectApp
import com.baimsg.ui.apps.composable.AppListItem
import com.baimsg.ui.apps.composable.AppsEmptyState
import com.baimsg.ui.apps.composable.AppsErrorState
import com.baimsg.ui.apps.composable.AppsLoadingState
import com.baimsg.ui.apps.composable.AppsSortAndFilterBar
import com.baimsg.ui.apps.composable.TaskConfigBottomSheet
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.composable.FloatingActionsContainerWithScrollToTop
import com.baimsg.ui.composable.scrollbar.DraggableScrollbar
import com.baimsg.ui.composable.scrollbar.rememberDraggableScroller
import com.baimsg.ui.composable.scrollbar.scrollbarState
import com.baimsg.ui.composable.topbar.SearchTopBar
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.ktx.modifier.scroll.overScrollVertical
import com.baimsg.ui.ktx.modifier.scroll.parabolaScrollEasing
import com.baimsg.ui.routing.AppsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
internal fun AppsUi(
    state: AppsUiState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lazyListState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    var searchActive by rememberSaveable { mutableStateOf(state.query.isNotEmpty()) }
    val packageCopiedTemplate = AppsStrings.PackageCopied.asString("%s")

    val copyPackageAndNotify: (String) -> Unit = { pkg ->
        copyPackageToClipboard(context, pkg)
        val copiedMsg = packageCopiedTemplate.replace("%s", pkg)
        state.eventSink(
            AppsUiEvent.ShowMessage(UiMessage.Success(message = copiedMsg)),
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            SearchTopBar(
                query = state.query,
                onQueryChange = { state.eventSink(AppsUiEvent.QueryChanged(it)) },
                active = searchActive,
                onActiveChange = { active ->
                    searchActive = active
                    if (!active && state.query.isNotEmpty()) {
                        state.eventSink(AppsUiEvent.QueryChanged(""))
                    }
                },
                placeholder = AppsStrings.SearchPlaceholder.asString(),
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 12.dp),
                    ) {
                        Text(
                            text = AppsStrings.Title.asString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (state.initialization is InitializedApps.Init.Success && state.isAppsLoaded) {
                            Surface(
                                shape = 10.dp.roundedShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = state.apps.size.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                },
                actions = {
                    IconButton(
                        onClick = { searchActive = true },
                    ) {
                        Icon(
                            imageVector = BmIcons.Search,
                            contentDescription = AppsStrings.SearchPlaceholder.asString(),
                        )
                    }

                    IconButton(
                        enabled = !state.isRefreshing,
                        onClick = { state.eventSink(AppsUiEvent.Refresh) },
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = BmIcons.Refresh,
                                contentDescription = AppsStrings.Refresh.asString(),
                            )
                        }
                    }

                    IconButton(
                        onClick = { state.eventSink(AppsUiEvent.OpenSettings) },
                    ) {
                        Icon(
                            imageVector = BmIcons.Settings,
                            contentDescription = AppsStrings.OpenSettings.asString(),
                        )
                    }
                },
                title = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AppsSortAndFilterBar(
                            appFilter = state.appFilter,
                            noDexoptCount = state.noDexoptPackages.size,
                            onSelectSortBy = { state.eventSink(AppsUiEvent.SortBySelected(it)) },
                            onToggleSortOrder = { state.eventSink(AppsUiEvent.ToggleSortOrder) },
                            onToggleAppType = { state.eventSink(AppsUiEvent.ToggleAppType(it)) },
                            onClearScopeFilter = { state.eventSink(AppsUiEvent.ClearScopeFilter) },
                        )

                        val currentInitialization = state.initialization
                        if (currentInitialization is InitializedApps.Init.Initializing) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp),
                            )
                        } else {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                            )
                        }
                    }
                },
            )
        },
    ) { contentPadding ->
        val hasExtraFilter = AppType.HasActivities in state.appFilter.appTypes || AppType.NoDexopt in state.appFilter.appTypes

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
        ) {
            when (val initializedAppsInit = state.initialization) {
                is InitializedApps.Init.Uninitialized,
                is InitializedApps.Init.Initializing -> {
                    AppsLoadingState(
                        progress = (initializedAppsInit as? InitializedApps.Init.Initializing)?.progress,
                    )
                }

                is InitializedApps.Init.Error if state.apps.isEmpty() -> {
                    AppsErrorState(onRefresh = { state.eventSink(AppsUiEvent.Refresh) })
                }

                else -> {
                    if (!state.isAppsLoaded) {
                        // 首帧数据库缓存尚未产出前保持空白占位，避免闪现「未找到匹配的应用」
                        AppsLoadingState(progress = null)
                    } else if (state.apps.isEmpty() && (state.query.isNotBlank() || hasExtraFilter)) {
                        AppsEmptyState(message = AppsStrings.NoSearchResults.asString())
                    } else if (state.apps.isEmpty()) {
                        AppsEmptyState(message = AppsStrings.Empty.asString())
                    } else {
                        val scrollbarState = lazyListState.scrollbarState(
                            itemsAvailable = state.apps.size,
                        )

                        LazyColumn(
                            state = lazyListState,
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 10.dp,
                                end = 16.dp,
                                bottom = 16.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxSize()
                                .overScrollVertical(
                                    scrollEasing = { x1, x2 ->
                                        parabolaScrollEasing(
                                            currentOffset = x1,
                                            newOffset = x2,
                                            density = density.density,
                                        )
                                    },
                                ),
                        ) {
                            items(
                                items = state.apps,
                                key = { it.packageName },
                            ) { app ->
                                AppListItem(
                                    app = app,
                                    query = state.query,
                                    isNoDexopt = app.packageName in state.noDexoptPackages,
                                    onClick = { state.eventSink(SelectApp(app)) },
                                    onLongClick = { copyPackageAndNotify(app.packageName) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }

                        // 右侧可拖拽快速滚动条
                        lazyListState.DraggableScrollbar(
                            state = scrollbarState,
                            orientation = Orientation.Vertical,
                            onThumbMoved = lazyListState.rememberDraggableScroller(
                                itemsAvailable = state.apps.size,
                            ),
                            modifier = Modifier
                                .fillMaxHeight()
                                .padding(horizontal = 2.dp)
                                .align(Alignment.CenterEnd),
                        )

                        // 下滑后自动浮现的「回到顶部」悬浮按钮
                        FloatingActionsContainerWithScrollToTop(
                            lazyListState = lazyListState,
                        )
                    }
                }

            }

        }


        // 脱壳任务前置配置底部弹窗
        state.selectedAppForConfig?.let { targetApp ->
            TaskConfigBottomSheet(
                app = targetApp,
                isAlreadyNoDexopt = targetApp.packageName in state.noDexoptPackages,
                onCopyPackageName = copyPackageAndNotify,
                onDismissRequest = { state.eventSink(AppsUiEvent.DismissConfigSheet) },
                onStartTask = { config, autoNoDexopt ->
                    state.eventSink(AppsUiEvent.StartTask(targetApp, config, autoNoDexopt))
                },
            )
        }

        // 统一使用项目自有的 Sonner 风格 UiMessageToaster
        UiMessageToaster(
            messages = state.messages,
            darkTheme = isSystemInDarkTheme(),
            onRemoveMessage = { id ->
                state.eventSink(AppsUiEvent.RemoveMessage(id))
            },
        )

    }
}


private fun copyPackageToClipboard(context: Context, packageName: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("PackageName", packageName))
}
