package com.baimsg.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.baimsg.type.SortBy
import com.baimsg.type.SortOrder
import com.baimsg.ui.UiMessage
import com.baimsg.ui.UiMessageToaster
import com.baimsg.ui.apps.composable.AppListItem
import com.baimsg.ui.apps.composable.AppsEmptyState
import com.baimsg.ui.apps.composable.AppsErrorState
import com.baimsg.ui.apps.composable.AppsLoadingState
import com.baimsg.ui.apps.composable.TaskConfigBottomSheet
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.composable.FloatingActionsContainerWithScrollToTop
import com.baimsg.ui.composable.scrollbar.DraggableScrollbar
import com.baimsg.ui.composable.scrollbar.rememberDraggableScroller
import com.baimsg.ui.composable.scrollbar.scrollbarState
import com.baimsg.ui.composable.topbar.SearchTopBar
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.modifier.scroll.overScrollVertical
import com.baimsg.ui.ktx.modifier.scroll.parabolaScrollEasing
import com.baimsg.ui.routing.AppsScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(AppsScreen::class, AppScope::class)
@Composable
public fun AppsUi(
    state: AppsUiState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lazyListState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    var searchActive by rememberSaveable { mutableStateOf(state.query.isNotEmpty()) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val refreshFailedMessage = AppsStrings.RefreshFailed.asString()
    val taskStartFailedPrefix = AppsStrings.TaskStartFailed.asString()
    val packageCopiedTemplate = AppsStrings.PackageCopied.asString("%s")

    if (state.refreshFailed) {
        LaunchedEffect(state.refreshFailed) {
            state.eventSink(
                AppsUiEvent.ShowMessage(UiMessage.Error(message = refreshFailedMessage)),
            )
            state.eventSink(AppsUiEvent.RefreshErrorShown)
        }
    }

    state.taskStartError?.let { errorMessage ->
        LaunchedEffect(errorMessage) {
            val message = if (errorMessage.isNotBlank()) {
                "$taskStartFailedPrefix: $errorMessage"
            } else {
                taskStartFailedPrefix
            }
            state.eventSink(
                AppsUiEvent.ShowMessage(UiMessage.Error(message = message)),
            )
            state.eventSink(AppsUiEvent.TaskStartErrorShown)
        }
    }

    val copyPackageAndNotify: (String) -> Unit = { pkg ->
        copyPackageToClipboard(context, pkg)
        val copiedMsg = packageCopiedTemplate.replace("%s", pkg)
        state.eventSink(
            AppsUiEvent.ShowMessage(UiMessage.Success(message = copiedMsg)),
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
                scrollBehavior = scrollBehavior,
                navigationIcon = {
                    if (!searchActive) {
                        Column(
                            modifier = Modifier.padding(start = 12.dp),
                        ) {
                            Text(
                                text = AppsStrings.Title.asString(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            if (state.initialization is InitializedApps.Init.Success) {
                                Text(
                                    text = AppsStrings.AppsCount.asString(state.apps.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                        ) {
                            Icon(
                                imageVector = BmIcons.SortByAlpha,
                                contentDescription = AppsStrings.Sort.asString(),
                            )
                        }
                        SortDropdownMenu(
                            expanded = sortMenuExpanded,
                            currentSortBy = state.sortBy,
                            currentSortOrder = state.sortOrder,
                            onDismiss = { sortMenuExpanded = false },
                            onSelectSortBy = { selected ->
                                state.eventSink(AppsUiEvent.SortBySelected(selected))
                                sortMenuExpanded = false
                            },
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
                        // 快捷过滤 Chips 横向栏
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = state.scopeFilter == AppScopeFilter.USER,
                                onClick = {
                                    state.eventSink(
                                        AppsUiEvent.ScopeFilterChanged(AppScopeFilter.USER),
                                    )
                                },
                                label = { Text(AppsStrings.FilterUser.asString()) },
                            )
                            FilterChip(
                                selected = state.scopeFilter == AppScopeFilter.SYSTEM,
                                onClick = {
                                    state.eventSink(
                                        AppsUiEvent.ScopeFilterChanged(AppScopeFilter.SYSTEM),
                                    )
                                },
                                label = { Text(AppsStrings.FilterSystem.asString()) },
                            )
                            FilterChip(
                                selected = state.scopeFilter == AppScopeFilter.ALL,
                                onClick = {
                                    state.eventSink(
                                        AppsUiEvent.ScopeFilterChanged(AppScopeFilter.ALL),
                                    )
                                },
                                label = { Text(AppsStrings.FilterAll.asString()) },
                            )

                            VerticalDivider(
                                modifier = Modifier
                                    .height(20.dp)
                                    .padding(horizontal = 2.dp),
                            )

                            FilterChip(
                                selected = state.onlyLaunchable,
                                onClick = { state.eventSink(AppsUiEvent.ToggleOnlyLaunchable) },
                                label = { Text(AppsStrings.FilterLaunchable.asString()) },
                            )

                            FilterChip(
                                selected = state.onlyNoDexopt,
                                onClick = { state.eventSink(AppsUiEvent.ToggleOnlyNoDexopt) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = BmIcons.Shield,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    val count = state.noDexoptPackages.size
                                    Text(
                                        if (count > 0) {
                                            "${AppsStrings.FilterNoDexopt.asString()} ($count)"
                                        } else {
                                            AppsStrings.FilterNoDexopt.asString()
                                        },
                                    )
                                },
                            )
                        }

                        val currentInitialization = state.initialization
                        if (currentInitialization is InitializedApps.Init.Initializing) {
                            LinearProgressIndicator(
                                progress = { currentInitialization.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                },
            )
        },
    ) { contentPadding ->
        val currentInitialization = state.initialization
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding()),
        ) {
            when {
                currentInitialization is InitializedApps.Init.Uninitialized ||
                    currentInitialization is InitializedApps.Init.Initializing -> {
                    AppsLoadingState(
                        progress = (currentInitialization as? InitializedApps.Init.Initializing)
                            ?.progress,
                    )
                }

                currentInitialization is InitializedApps.Init.Error && state.apps.isEmpty() -> {
                    AppsErrorState(onRefresh = { state.eventSink(AppsUiEvent.Refresh) })
                }

                state.apps.isEmpty() &&
                    (state.query.isNotBlank() || state.onlyLaunchable || state.onlyNoDexopt) -> {
                    AppsEmptyState(message = AppsStrings.NoSearchResults.asString())
                }

                state.apps.isEmpty() -> {
                    AppsEmptyState(message = AppsStrings.Empty.asString())
                }

                else -> {
                    val scrollbarState = lazyListState.scrollbarState(
                        itemsAvailable = state.apps.size,
                    )

                    LazyColumn(
                        state = lazyListState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 8.dp,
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
                                onClick = { state.eventSink(AppsUiEvent.SelectApp(app)) },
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
    }
}

@Composable
private fun SortDropdownMenu(
    expanded: Boolean,
    currentSortBy: SortBy,
    currentSortOrder: SortOrder,
    onDismiss: () -> Unit,
    onSelectSortBy: (SortBy) -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
    ) {
        val options = listOf(
            SortBy.DateAdded to AppsStrings.SortByDateAdded.asString(),
            SortBy.Name to AppsStrings.SortByName.asString(),
            SortBy.PackageName to AppsStrings.SortByPackageName.asString(),
            SortBy.TargetSdk to AppsStrings.SortByTargetSdk.asString(),
        )
        options.forEach { (sortBy, label) ->
            val selected = sortBy == currentSortBy
            DropdownMenuItem(
                text = {
                    Text(
                        text = label,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    )
                },
                trailingIcon = if (selected) {
                    {
                        Icon(
                            imageVector = if (currentSortOrder == SortOrder.Ascending) {
                                BmIcons.ArrowUpward
                            } else {
                                BmIcons.ArrowDownward
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    null
                },
                onClick = { onSelectSortBy(sortBy) },
            )
        }
    }
}

private fun copyPackageToClipboard(context: Context, packageName: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("PackageName", packageName))
}
