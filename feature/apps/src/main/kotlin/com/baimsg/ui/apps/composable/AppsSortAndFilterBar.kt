package com.baimsg.ui.apps.composable

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.model.apps.AppFilter
import com.baimsg.type.AppType
import com.baimsg.type.SortBy
import com.baimsg.type.SortOrder
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.ktx.modifier.scroll.overScrollHorizontal
import com.baimsg.ui.ktx.modifier.scroll.parabolaScrollEasing
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.theme.DexforgePreviewTheme

/**
 * Create by Baimsg on 2026/11/24
 *
 */

/**
 * 顶栏下方常驻的紧凑「排序胶囊 + 横向分类过滤胶囊」一体栏。
 */
@Composable
internal fun AppsSortAndFilterBar(
    appFilter: AppFilter,
    noDexoptCount: Int,
    onSelectSortBy: (SortBy) -> Unit,
    onToggleSortOrder: () -> Unit,
    onToggleAppType: (AppType) -> Unit,
    onClearScopeFilter: () -> Unit,
) {
    var sortMenuExpanded by rememberSaveable { mutableStateOf(false) }

    val sortBy = appFilter.sortBy
    val sortOrder = appFilter.sortOrder
    val appTypes = appFilter.appTypes

    val sortLabel = remember(sortBy) {
        when (sortBy) {
            SortBy.DateAdded -> AppsStrings.SortByDateAdded
            SortBy.Name -> AppsStrings.SortByName
            SortBy.PackageName -> AppsStrings.SortByPackageName
            SortBy.TargetSdk -> AppsStrings.SortByTargetSdk
        }
    }

    val arrowRotation by animateFloatAsState(
        targetValue = if (sortOrder == SortOrder.Ascending) 0f else 180f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "SortOrderRotation",
    )

    val density = LocalDensity.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .overScrollHorizontal(
                scrollEasing = { x1, x2 ->
                    parabolaScrollEasing(
                        currentOffset = x1,
                        newOffset = x2,
                        density = density.density,
                        p = 1f
                    )
                },
            )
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
                            text = sortLabel.asString(),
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
        val hasUser = AppType.User in appTypes
        val hasSystem = AppType.System in appTypes
        val isUserOnly = hasUser && !hasSystem
        val isSystemOnly = hasSystem && !hasUser
        val isAllScope = !isUserOnly && !isSystemOnly

        CompactFilterPill(
            label = AppsStrings.FilterUser.asString(),
            selected = isUserOnly,
            onClick = { onToggleAppType(AppType.User) },
        )
        CompactFilterPill(
            label = AppsStrings.FilterSystem.asString(),
            selected = isSystemOnly,
            onClick = { onToggleAppType(AppType.System) },
        )
        CompactFilterPill(
            label = AppsStrings.FilterAll.asString(),
            selected = isAllScope,
            onClick = onClearScopeFilter,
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
            selected = AppType.HasActivities in appTypes,
            onClick = { onToggleAppType(AppType.HasActivities) },
        )

        CompactFilterPill(
            label = if (noDexoptCount > 0) {
                "${AppsStrings.FilterNoDexopt.asString()} ($noDexoptCount)"
            } else {
                AppsStrings.FilterNoDexopt.asString()
            },
            selected = AppType.NoDexopt in appTypes,
            leadingIcon = BmIcons.Shield,
            onClick = { onToggleAppType(AppType.NoDexopt) },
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

@MultiThemePreviews
@Composable
private fun AppsSortAndFilterBarPreview() {

    DexforgePreviewTheme {
        Surface() {
            AppsSortAndFilterBar(
                appFilter = AppFilter.DEFAULT,
                noDexoptCount = 10,
                onSelectSortBy = {},
                onToggleSortOrder = {},
                onToggleAppType = {},
                onClearScopeFilter = {},
            )
        }
    }
}