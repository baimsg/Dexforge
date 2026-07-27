package com.baimsg.ui.composable.topbar

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.animateTo
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isFinite
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.util.fastFirst
import com.baimsg.common.strings.CommonStrings
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme
import com.baimsg.ui.theme.DexforgeTheme
import kotlin.math.abs
import kotlin.math.roundToInt


@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun SearchTopBar(
    title: @Composable () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    active: Boolean,
    onActiveChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    expandedHeight: Dp = SearchTopBarDefaults.SearchTopBarExpandedHeight,
    windowInsets: WindowInsets = SearchTopBarDefaults.windowInsets,
    colors: SearchTopBarColors = SearchTopBarDefaults.searchTopBarColors(),
    scrollBehavior: TopAppBarScrollBehavior? = null
) {

    require(expandedHeight.isSpecified && expandedHeight.isFinite) {
        "The expandedHeight is expected to be specified and finite"
    }

    val expandedHeightPx = with(LocalDensity.current) { expandedHeight.toPx().coerceAtLeast(0f) }

    SideEffect {
        // 设置应用栏的高度偏移，以便在内容滚动时折叠整个栏的高度
        if (scrollBehavior?.state?.heightOffsetLimit != -expandedHeightPx) {
            scrollBehavior?.state?.heightOffsetLimit = -expandedHeightPx
        }
    }

    // 使用 `overlapFraction` 从 TopAppBarColors 获取容器颜色这可确保无论应用栏行为是固定还是滚动，颜色都会进行调整.
    // 这可能会根据应用栏的滚动状态在容器颜色和容器的滚动颜色之间进行动画处理或插入过渡.
    val colorTransitionFraction by remember(scrollBehavior) {
        // derivedStateOf 防止内容滚动时进行冗余重组.
        derivedStateOf {
            val overlappingFraction = scrollBehavior?.state?.overlappedFraction ?: 0f
            if (overlappingFraction > 0.01f) 1f else 0f
        }
    }

    val appBarContainerColor by animateColorAsState(
        targetValue = colors.containerColor(colorTransitionFraction),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
    )

    // 将给定的操作包装在一行中.
    val actionsRow =
        @Composable {
            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                content = {
                    if (active.not()) {
                        actions()
                    }
                }
            )
        }

    // 设置在垂直拖动顶部应用栏时调整其大小的支持.
    val appBarDragModifier =
        if (scrollBehavior != null && !scrollBehavior.isPinned) {
            Modifier.draggable(
                orientation = Orientation.Vertical,
                state =
                    rememberDraggableState { delta -> scrollBehavior.state.heightOffset += delta },
                onDragStopped = { velocity ->
                    settleAppBar(
                        scrollBehavior.state,
                        velocity,
                        scrollBehavior.flingAnimationSpec,
                        scrollBehavior.snapAnimationSpec
                    )
                }
            )
        } else {
            Modifier
        }

    var text by remember(query) {
        mutableStateOf(
            TextFieldValue(
                query,
                selection = TextRange(query.length)
            )
        )
    }

    BackHandler(active) {
        onQueryChange("")
        onActiveChange(false)
    }

    Surface(modifier = modifier.then(appBarDragModifier), color = appBarContainerColor) {
        Column {
            SearchTopBarLayout(
                modifier =
                    Modifier
                        .windowInsetsPadding(windowInsets)
                        // clip after padding so we don't show the title over the inset area
                        .clipToBounds()
                        .heightIn(max = expandedHeight),
                scrolledOffset = { scrollBehavior?.state?.heightOffset ?: 0f },
                navigationIconContentColor = colors.navigationIconContentColor,
                actionIconContentColor = colors.actionIconContentColor,
                navigationIcon = navigationIcon,
                searchTextField = {
                    SearchTextField(active = active, text = text, onQueryChange = {
                        text = it
                        onQueryChange(it.text)
                    }, onActiveChange = {
                        onActiveChange(it)
                    }, colors = colors)
                },
                actions = actionsRow,
            )
            Box(
                modifier = Modifier
                    .windowInsetsPadding(windowInsets.only(WindowInsetsSides.Horizontal))
                    // clip after padding so we don't show the title over the inset area
                    .clipToBounds()
            ) {
                ProvideContentColorTextStyle(
                    contentColor = colors.titleContentColor,
                    textStyle = DexforgeTheme.typography.titleMedium,
                    content = title
                )
            }
        }

    }
}


private val TopAppBarHorizontalPadding = 4.dp
private val SearchTopBarHorizontalPadding = 8.dp

@Composable
private fun SearchTopBarLayout(
    modifier: Modifier,
    scrolledOffset: ScrolledOffset,
    navigationIconContentColor: Color,
    actionIconContentColor: Color,
    navigationIcon: @Composable () -> Unit,
    searchTextField: @Composable () -> Unit,
    actions: @Composable () -> Unit,
) {
    Layout(
        {
            Box(
                Modifier
                    .layoutId("navigationIcon")
                    .padding(start = TopAppBarHorizontalPadding)
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides navigationIconContentColor,
                    content = navigationIcon
                )
            }
            Box(
                Modifier
                    .layoutId("actionIcons")
                    .padding(end = TopAppBarHorizontalPadding)
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides actionIconContentColor,
                    content = actions
                )
            }
            Box(
                Modifier
                    .layoutId("searchTextFiled")
                    .padding(horizontal = SearchTopBarHorizontalPadding)
            ) {
                CompositionLocalProvider(
                    LocalContentColor provides actionIconContentColor,
                    content = searchTextField
                )
            }
        },
        modifier = modifier
    ) { measurables, constraints ->

        val navigationIconPlaceable =
            measurables
                .fastFirst { it.layoutId == "navigationIcon" }
                .measure(constraints.copy(minWidth = 0))

        val actionIconsPlaceable =
            measurables
                .fastFirst { it.layoutId == "actionIcons" }
                .measure(constraints.copy(minWidth = 0))

        val searchTextFiledPlaceable =
            measurables
                .fastFirst { it.layoutId == "searchTextFiled" }
                .measure(constraints.copy(minWidth = 0))

        // 从 maxHeight 中减去 scrolledOffset.
        // scrolledOffset 应等于或小于零.
        val scrolledOffsetValue = scrolledOffset.offset()
        val heightOffset = if (scrolledOffsetValue.isNaN()) 0 else scrolledOffsetValue.roundToInt()

        val layoutHeight =
            if (constraints.maxHeight == Constraints.Infinity) {
                constraints.maxHeight
            } else {
                constraints.maxHeight + heightOffset
            }

        layout(constraints.maxWidth, layoutHeight) {
            // Navigation icon
            navigationIconPlaceable.placeRelative(
                x = 0,
                y = (layoutHeight - navigationIconPlaceable.height) / 2
            )

            // Action icons
            actionIconsPlaceable.placeRelative(
                x = constraints.maxWidth - actionIconsPlaceable.width,
                y = (layoutHeight - actionIconsPlaceable.height) / 2
            )

            searchTextFiledPlaceable.placeRelative(
                x = 0,
                y = (layoutHeight - searchTextFiledPlaceable.height) / 2
            )
        }
    }
}

@Composable
private fun SearchTextField(
    active: Boolean,
    text: TextFieldValue,
    onQueryChange: (TextFieldValue) -> Unit,
    onActiveChange: (Boolean) -> Unit,
    colors: SearchTopBarColors
) {
    AnimatedVisibility(
        visible = active,
        enter = slideInHorizontally(
            animationSpec = tween(
                durationMillis = 150
            ), initialOffsetX = { it }) + scaleIn(tween(100), initialScale = .5f),
        exit = slideOutHorizontally(
            animationSpec = tween(
                durationMillis = 150
            ), targetOffsetX = { it }) + scaleOut(tween(100), targetScale = .5f)
    ) {
        var hasFocus by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        val focusManager = LocalFocusManager.current

        Row(
            modifier = Modifier
                .background(
                    color = colors.searchTextFieldContainerColor,
                    shape = 16.dp.roundedShape
                )
                .padding(horizontal = 8.dp)
                .fillMaxWidth()
                .clipToBounds(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = text,
                textStyle = DexforgeTheme.typography.labelLarge.copy(color = colors.searchTextContentColor),
                onValueChange = onQueryChange,
                singleLine = true,
                cursorBrush = SolidColor(DexforgeTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = DebuggingIcons.Search,
                            contentDescription = CommonStrings.Search.asString(),
                            tint = colors.searchTextContentColor
                        )
                        Box(
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .weight(1f)
                        ) {
                            innerTextField()
                        }
                        AnimatedVisibility(
                            visible = text.text.isNotEmpty() && hasFocus,
                            enter = scaleIn(animationSpec = tween(80)),
                            exit = scaleOut(animationSpec = tween(80))
                        ) {
                            IconButton(
                                onClick = {
                                    onQueryChange(TextFieldValue())
                                },
                                colors = IconButtonDefaults.iconButtonColors(contentColor = colors.searchTextContentColor)
                            ) {
                                Icon(
                                    imageVector = DebuggingIcons.Clear,
                                    contentDescription = CommonStrings.Search.asString()
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .focusRequester(focusRequester)
                    .onFocusChanged {
                        hasFocus = it.hasFocus
                    }
                    .weight(1f)
            )

            IconButton(
                onClick = {
                    focusManager.clearFocus()
                    onQueryChange(TextFieldValue())
                    onActiveChange(false)
                },
                colors = IconButtonDefaults.iconButtonColors(contentColor = colors.searchTextContentColor)
            ) {
                Icon(
                    imageVector = DebuggingIcons.ArrowBack,
                    contentDescription = CommonStrings.Search.asString()
                )
            }
        }

        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }
    }
}

/**
 * 如果给定的速度大于零，则通过抛动来稳定应用栏，并在抛动稳定后捕捉.
 */
@OptIn(ExperimentalMaterial3Api::class)
private suspend fun settleAppBar(
    state: TopAppBarState,
    velocity: Float,
    flingAnimationSpec: DecayAnimationSpec<Float>?,
    snapAnimationSpec: AnimationSpec<Float>?
): Velocity {
    // 检查应用栏是否完全折叠/展开.
    // 如果是，则无需稳定应用栏，只需返回零速度即可.
    // 请注意，由于 collapsedFraction 计算的浮点精度，我们不检查 0f.
    if (state.collapsedFraction < 0.01f || state.collapsedFraction == 1f) {
        return Velocity.Zero
    }
    var remainingVelocity = velocity
    // 如果在上一次用户滑动后还留有初始速度，则动画将继续执行扩展或折叠应用栏的动作.
    if (flingAnimationSpec != null && abs(velocity) > 1f) {
        var lastValue = 0f
        AnimationState(
            initialValue = 0f,
            initialVelocity = velocity,
        )
            .animateDecay(flingAnimationSpec) {
                val delta = value - lastValue
                val initialHeightOffset = state.heightOffset
                state.heightOffset = initialHeightOffset + delta
                val consumed = abs(initialHeightOffset - state.heightOffset)
                lastValue = value
                remainingVelocity = this.velocity
                // 避免舍入错误，如果有任何未消耗的内容则停止
                if (abs(delta - consumed) > 0.5f) this.cancelAnimation()
            }
    }
    // 如果提供了动画规范，则捕捉.
    if (snapAnimationSpec != null) {
        if (state.heightOffset < 0 && state.heightOffset > state.heightOffsetLimit) {
            AnimationState(initialValue = state.heightOffset).animateTo(
                if (state.collapsedFraction < 0.5f) {
                    0f
                } else {
                    state.heightOffsetLimit
                },
                animationSpec = snapAnimationSpec
            ) {
                state.heightOffset = value
            }
        }
    }

    return Velocity(0f, remainingVelocity)
}

private fun interface ScrolledOffset {
    fun offset(): Float
}

@Composable
internal fun ProvideContentColorTextStyle(
    contentColor: Color,
    textStyle: TextStyle,
    content: @Composable () -> Unit
) {
    val mergedStyle = LocalTextStyle.current.merge(textStyle)
    CompositionLocalProvider(
        LocalContentColor provides contentColor,
        LocalTextStyle provides mergedStyle,
        content = content
    )
}


@OptIn(ExperimentalMaterial3Api::class)
@MultiThemePreviews
@Composable
internal fun PreviewPackageSearchBar() {

    var active by remember {
        mutableStateOf(false)
    }

    var query by remember {
        mutableStateOf("")
    }

    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    DexforgePreviewTheme {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(DexforgeTheme.colorScheme.surface)
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) {
            SearchTopBar(
                title = {
                    Text("标题")
                },
                query = query,
                onQueryChange = {
                    query = it
                },
                active = active,
                onActiveChange = {
                    active = it
                },
                actions = {

                    IconButton(onClick = {
                        active = active.not()
                    }) {
                        Icon(imageVector = DebuggingIcons.Search, contentDescription = "")

                    }
                    IconButton(onClick = { }) {
                        Icon(imageVector = DebuggingIcons.FilterAlt, contentDescription = "")

                    }
                },
                scrollBehavior = scrollBehavior
            )

            LazyColumn {
                items(100) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(text = "$it")
                    }
                }
            }
        }
    }
}