package com.baimsg.ui.apps

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.baimsg.ui.ktx.layout.roundedShape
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
                        if (state.initialization is InitializedApps.Init.Success) {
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
                            sortBy = state.sortBy,
                            sortOrder = state.sortOrder,
                            scopeFilter = state.scopeFilter,
                            onlyLaunchable = state.onlyLaunchable,
                            onlyNoDexopt = state.onlyNoDexopt,
                            noDexoptCount = state.noDexoptPackages.size,
                            onSelectSortBy = { state.eventSink(AppsUiEvent.SortBySelected(it)) },
                            onToggleSortOrder = { state.eventSink(AppsUiEvent.ToggleSortOrder) },
                            onSelectScope = { state.eventSink(AppsUiEvent.ScopeFilterChanged(it)) },
                            onToggleLaunchable = { state.eventSink(AppsUiEvent.ToggleOnlyLaunchable) },
                            onToggleNoDexopt = { state.eventSink(AppsUiEvent.ToggleOnlyNoDexopt) },
                        )

                        val currentInitialization = state.initialization
                        if (currentInitialization is InitializedApps.Init.Initializing) {
                            LinearProgressIndicator(
                                progress = { currentInitialization.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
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

/**
 * 顶栏下方常驻的紧凑「排序胶囊 + 横向分类过滤胶囊」一体栏。
 */
@Composable
private fun AppsSortAndFilterBar(
    sortBy: SortBy,
    sortOrder: SortOrder,
    scopeFilter: AppScopeFilter,
    onlyLaunchable: Boolean,
    onlyNoDexopt: Boolean,
    noDexoptCount: Int,
    onSelectSortBy: (SortBy) -> Unit,
    onToggleSortOrder: () -> Unit,
    onSelectScope: (AppScopeFilter) -> Unit,
    onToggleLaunchable: () -> Unit,
    onToggleNoDexopt: () -> Unit,
) {
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val sortLabel = when (sortBy) {
        SortBy.DateAdded -> AppsStrings.SortByDateAdded.asString()
        SortBy.Name -> AppsStrings.SortByName.asString()
        SortBy.PackageName -> AppsStrings.SortByPackageName.asString()
        SortBy.TargetSdk -> AppsStrings.SortByTargetSdk.asString()
    }

    val arrowRotation by animateFloatAsState(
        targetValue = if (sortOrder == SortOrder.Ascending) 0f else 180f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SortOrderRotation",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. 左侧：排序胶囊（点击文字切换排序字段，点击方向箭头直接翻转升降序）
        Box {
            Surface(
                shape = 16.dp.roundedShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                ),
                modifier = Modifier.height(32.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxHeight()
                            .clip(16.dp.roundedShape)
                            .clickable(onClick = onToggleSortOrder)
                            .padding(start = 10.dp, end = 6.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.ArrowUpward,
                            contentDescription = AppsStrings.Sort.asString(),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer {
                                    rotationZ = arrowRotation
                                },
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxHeight()
                            .clickable { sortMenuExpanded = true }
                            .padding(start = 8.dp, end = 12.dp),
                    ) {
                        Text(
                            text = sortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            SortDropdownMenu(
                expanded = sortMenuExpanded,
                currentSortBy = sortBy,
                currentSortOrder = sortOrder,
                onDismiss = { sortMenuExpanded = false },
                onSelectSortBy = { selected ->
                    onSelectSortBy(selected)
                    sortMenuExpanded = false
                },
            )
        }

        VerticalDivider(
            modifier = Modifier
                .height(18.dp)
                .padding(horizontal = 2.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )

        // 2. 应用来源分类胶囊组（用户应用 / 系统应用 / 全部）
        CompactFilterPill(
            label = AppsStrings.FilterUser.asString(),
            selected = scopeFilter == AppScopeFilter.USER,
            onClick = { onSelectScope(AppScopeFilter.USER) },
        )
        CompactFilterPill(
            label = AppsStrings.FilterSystem.asString(),
            selected = scopeFilter == AppScopeFilter.SYSTEM,
            onClick = { onSelectScope(AppScopeFilter.SYSTEM) },
        )
        CompactFilterPill(
            label = AppsStrings.FilterAll.asString(),
            selected = scopeFilter == AppScopeFilter.ALL,
            onClick = { onSelectScope(AppScopeFilter.ALL) },
        )

        VerticalDivider(
            modifier = Modifier
                .height(18.dp)
                .padding(horizontal = 2.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )

        // 3. 附加特征过滤胶囊（可启动 / 已免编译）
        CompactFilterPill(
            label = AppsStrings.FilterLaunchable.asString(),
            selected = onlyLaunchable,
            onClick = onToggleLaunchable,
        )

        CompactFilterPill(
            label = if (noDexoptCount > 0) {
                "${AppsStrings.FilterNoDexopt.asString()} ($noDexoptCount)"
            } else {
                AppsStrings.FilterNoDexopt.asString()
            },
            selected = onlyNoDexopt,
            leadingIcon = BmIcons.Shield,
            onClick = onToggleNoDexopt,
        )
    }
}

@Composable
private fun CompactFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    leadingIcon: ImageVector? = null,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PillContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PillContentColor",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "PillBorderColor",
    )

    Surface(
        shape = 16.dp.roundedShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(width = 0.8.dp, color = borderColor),
        modifier = Modifier
            .height(32.dp)
            .clip(16.dp.roundedShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
            } else if (selected) {
                Icon(
                    imageVector = BmIcons.Check,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = contentColor,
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
        shape = 14.dp.roundedShape,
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
                        style = MaterialTheme.typography.bodyMedium,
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
                        Spacer(modifier = Modifier.width(8.dp))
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
