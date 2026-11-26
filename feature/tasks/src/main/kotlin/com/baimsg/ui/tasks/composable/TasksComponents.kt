package com.baimsg.ui.tasks.composable

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baimsg.data.task.InjectedConfigRecord
import com.baimsg.data.task.TaskRecordSummary
import com.baimsg.model.AppInfo
import com.baimsg.model.task.ManifestOutcome
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.ReasonCatalog
import com.baimsg.model.task.TaskConfig
import com.baimsg.ui.composable.CoverImage
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.tasks.TaskListFilter
import com.baimsg.ui.tasks.strings.TasksStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 顶部任务态势概览与批量维护卡片。
 */
@Composable
internal fun TaskCenterOverviewCard(
    activeCount: Int,
    armedConfigCount: Int,
    completedCount: Int,
    failedCount: Int,
    cleanableHistoryCount: Int,
    isBusy: Boolean,
    onCleanAllConfigs: () -> Unit,
    onCleanHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        shape = 18.dp.roundedShape,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 四列态势指标
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OverviewMetricBox(
                    label = TasksStrings.MetricActiveTasks.asString(),
                    value = activeCount,
                    valueColor = if (activeCount > 0) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
                OverviewMetricBox(
                    label = TasksStrings.MetricArmedConfigs.asString(),
                    value = armedConfigCount,
                    valueColor = if (armedConfigCount > 0) {
                        MaterialTheme.colorScheme.tertiary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
                OverviewMetricBox(
                    label = TasksStrings.MetricCompletedTasks.asString(),
                    value = completedCount,
                    valueColor = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                OverviewMetricBox(
                    label = TasksStrings.MetricFailedTasks.asString(),
                    value = failedCount,
                    valueColor = if (failedCount > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 批量清理操作栏（存在已注入配置或已结束历史任务时展示）
            if (armedConfigCount > 0 || cleanableHistoryCount > 0) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (armedConfigCount > 0) {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = onCleanAllConfigs,
                            shape = 10.dp.roundedShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                        ) {
                            Icon(
                                imageVector = BmIcons.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = TasksStrings.CleanAllConfigs.asString(armedConfigCount),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (cleanableHistoryCount > 0) {
                        OutlinedButton(
                            enabled = !isBusy,
                            onClick = onCleanHistory,
                            shape = 10.dp.roundedShape,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                        ) {
                            Icon(
                                imageVector = BmIcons.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = TasksStrings.CleanHistoryRecords.asString(cleanableHistoryCount),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewMetricBox(
    label: String,
    value: Int,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = 12.dp.roundedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = valueColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * 任务中心搜索输入框。
 */
@Composable
internal fun TaskCenterSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                text = TasksStrings.SearchPlaceholder.asString(),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = BmIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = BmIcons.Clear,
                        contentDescription = TasksStrings.ClearSearch.asString(),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            null
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        shape = 14.dp.roundedShape,
        modifier = modifier.fillMaxWidth(),
    )
}

/**
 * 状态分类筛选胶囊行。
 */
@Composable
internal fun TaskCenterFilterRow(
    selectedFilter: TaskListFilter,
    totalCount: Int,
    activeCount: Int,
    completedCount: Int,
    failedCount: Int,
    onSelectFilter: (TaskListFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
    ) {
        FilterChipPill(
            label = "${TasksStrings.FilterAll.asString()} ($totalCount)",
            selected = selectedFilter == TaskListFilter.ALL,
            onClick = { onSelectFilter(TaskListFilter.ALL) },
        )
        FilterChipPill(
            label = "${TasksStrings.FilterActive.asString()} ($activeCount)",
            selected = selectedFilter == TaskListFilter.ACTIVE,
            onClick = { onSelectFilter(TaskListFilter.ACTIVE) },
        )
        FilterChipPill(
            label = "${TasksStrings.FilterCompleted.asString()} ($completedCount)",
            selected = selectedFilter == TaskListFilter.COMPLETED,
            onClick = { onSelectFilter(TaskListFilter.COMPLETED) },
        )
        FilterChipPill(
            label = "${TasksStrings.FilterFailed.asString()} ($failedCount)",
            selected = selectedFilter == TaskListFilter.FAILED,
            onClick = { onSelectFilter(TaskListFilter.FAILED) },
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "TaskFilterContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "TaskFilterContent",
    )

    Surface(
        shape = 16.dp.roundedShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(
            width = 0.8.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
            },
        ),
        modifier = Modifier
            .height(32.dp)
            .clip(16.dp.roundedShape)
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            if (selected) {
                Icon(
                    imageVector = BmIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

/**
 * 分组标题栏。
 */
@Composable
internal fun TaskSectionHeader(
    title: String,
    subtitle: String?,
    count: Int,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                shape = 6.dp.roundedShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * 已注入待启动配置卡片（`ArmedInjectedConfigCard`）。
 */
@Composable
internal fun ArmedInjectedConfigCard(
    record: InjectedConfigRecord,
    app: AppInfo?,
    isBusy: Boolean,
    onStartNow: () -> Unit,
    onEditConfig: () -> Unit,
    onCleanConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRestoreStage = record.config.stages == TaskConfig.STAGE_RESTORE

    Surface(
        shape = 16.dp.roundedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(16.dp.roundedShape)
            .clickable(enabled = !isBusy, onClick = onEditConfig),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 第一行：应用图标 + 名称/包名 + 已注入待命徽标
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(
                    data = app,
                    size = 44.dp,
                    shape = 12.dp.roundedShape,
                    contentDescription = record.packageName,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = app?.packageLabel?.ifBlank { record.packageName } ?: record.packageName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = record.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = TasksStrings.ArmedStatusBadge.asString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // 第二行：配置阶段 + task.id + 进程状态
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SmallTagBadge(
                        text = if (isRestoreStage) {
                            TasksStrings.StageRestoreShort.asString()
                        } else {
                            TasksStrings.StageDiscoverShort.asString()
                        },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                    Text(
                        text = record.config.task.id,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Text(
                    text = if (record.processPid != null) {
                        TasksStrings.PidLabel.asString(record.processPid)
                    } else {
                        TasksStrings.ArmedProcessWaiting.asString()
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (record.processPid != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            // 第三行：操作按钮栏（立即启动 + 配置 + 清除配置）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    enabled = !isBusy,
                    onClick = onStartNow,
                    shape = 10.dp.roundedShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(36.dp),
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = BmIcons.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TasksStrings.ActionStartNow.asString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onEditConfig,
                    shape = 10.dp.roundedShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(36.dp),
                ) {
                    Icon(
                        imageVector = BmIcons.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = TasksStrings.ActionEditConfig.asString(),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                OutlinedButton(
                    enabled = !isBusy,
                    onClick = onCleanConfig,
                    shape = 10.dp.roundedShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp),
                ) {
                    Icon(
                        imageVector = BmIcons.CleaningServices,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = TasksStrings.ActionCleanConfig.asString(),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

/**
 * 单个任务执行记录卡片（`TaskRecordCard`）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskRecordCard(
    record: TaskRecordSummary,
    app: AppInfo?,
    isBusy: Boolean,
    onOpenMonitor: () -> Unit,
    onOpenConfig: () -> Unit,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onCopyText: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val manifest = record.manifest
    val status = record.status
    val isRunning = record.isRunning
    val isTerminal = record.isTerminal
    val isProcessAlive = record.processPid != null

    val timeFormat = remember { SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()) }
    val formattedTime = remember(record.updatedAtMs) {
        if (record.updatedAtMs > 0L) timeFormat.format(Date(record.updatedAtMs)) else ""
    }

    val borderColor = when {
        isRunning -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        status == ManifestStatus.FAILED -> MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    }

    Surface(
        shape = 16.dp.roundedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isRunning) 1.4.dp else 0.8.dp,
            color = borderColor,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(16.dp.roundedShape)
            .clickable(onClick = onOpenMonitor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 第一行：应用图标 + 应用名/包名 + 状态胶囊
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CoverImage(
                    data = app,
                    size = 44.dp,
                    shape = 12.dp.roundedShape,
                    contentDescription = record.packageName,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = app?.packageLabel?.ifBlank { record.packageName } ?: record.packageName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = record.packageName,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                TaskRecordStatusBadge(
                    status = status,
                    isProcessAlive = isProcessAlive,
                    isTerminal = isTerminal,
                    hasManifest = manifest != null,
                )
            }

            // 第二行：taskId + 阶段标签 + 产出质量/已导出徽标 + 更新时间
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onCopyText(record.taskId) },
                    ) {
                        Text(
                            text = record.taskId,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Icon(
                            imageVector = BmIcons.ContentCopy,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(11.dp),
                        )
                    }

                    if (manifest != null) {
                        SmallTagBadge(
                            text = manifest.activeStage.uppercase(),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )

                        when (manifest.outcomeEnum) {
                            ManifestOutcome.COMPLETE -> SmallTagBadge(
                                text = TasksStrings.OutcomeComplete.asString(),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            ManifestOutcome.PARTIAL -> SmallTagBadge(
                                text = TasksStrings.OutcomePartial.asString(),
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            else -> Unit
                        }
                    }

                    if (record.exportedDexCount > 0) {
                        SmallTagBadge(
                            text = TasksStrings.ExportedBadge.asString(record.exportedDexCount),
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }

                    if (record.processPid != null) {
                        SmallTagBadge(
                            text = TasksStrings.PidLabel.asString(record.processPid),
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            contentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (formattedTime.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 第三行：Discover / Restore 核心统计摘要
            if (manifest != null) {
                val disc = manifest.discoverSummary
                val rest = manifest.restoreSummary
                val dexCount = maxOf(disc.dexCount, manifest.dexes.size)
                val hasRestoreStats = rest.capturedMethodCount > 0 ||
                    rest.skippedMethodCount > 0 ||
                    rest.failedMethodCount > 0

                Surface(
                    shape = 10.dp.roundedShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FlowRow(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = TasksStrings.StatDexes.asString(dexCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = TasksStrings.StatClasses.asString(disc.classCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = TasksStrings.StatMethods.asString(disc.methodCount),
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (hasRestoreStats) {
                            Text(
                                text = TasksStrings.StatRestored.asString(rest.capturedMethodCount),
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (rest.skippedMethodCount > 0) {
                                Text(
                                    text = TasksStrings.StatSkipped.asString(rest.skippedMethodCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (rest.failedMethodCount > 0) {
                                Text(
                                    text = TasksStrings.StatFailed.asString(rest.failedMethodCount),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }

                // 若存在非空 reason，显示一行紧凑诊断摘要
                if (manifest.reason.isNotBlank()) {
                    val reasonInfo = remember(manifest.reason) { ReasonCatalog.resolve(manifest.reason) }
                    Text(
                        text = "${manifest.reason}: ${reasonInfo.description}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            // 第四行：卡片级快捷动作栏
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isRunning) {
                    // 运行中：停止 + 实时监控 + 配置
                    Button(
                        enabled = !isBusy,
                        onClick = onStop,
                        shape = 10.dp.roundedShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                        ),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(36.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TasksStrings.ActionStop.asString(),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }

                    FilledTonalButton(
                        enabled = !isBusy,
                        onClick = onOpenMonitor,
                        shape = 10.dp.roundedShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(36.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TasksStrings.ActionMonitor.asString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = onOpenConfig,
                        shape = 10.dp.roundedShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(36.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TasksStrings.ActionEditConfig.asString(),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                } else {
                    // 暂停/进程退出/已结束：继续任务(若未完成) + 导出 DEX + 配置 + 删除
                    if (!isTerminal) {
                        Button(
                            enabled = !isBusy,
                            onClick = onResume,
                            shape = 10.dp.roundedShape,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1.05f)
                                .height(36.dp),
                        ) {
                            Icon(
                                imageVector = BmIcons.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = TasksStrings.ActionResume.asString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }

                    FilledTonalButton(
                        enabled = !isBusy,
                        onClick = onExport,
                        shape = 10.dp.roundedShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .height(36.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Download,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TasksStrings.ActionExportDex.asString(),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }

                    OutlinedButton(
                        enabled = !isBusy,
                        onClick = onOpenConfig,
                        shape = 10.dp.roundedShape,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .height(36.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = TasksStrings.ActionEditConfig.asString(),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                        )
                    }

                    IconButton(
                        enabled = !isBusy,
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Delete,
                            contentDescription = TasksStrings.ActionDeleteRecord.asString(),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskRecordStatusBadge(
    status: ManifestStatus,
    isProcessAlive: Boolean,
    isTerminal: Boolean,
    hasManifest: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val (label, bg, fg, icon, showSpinner) = when {
        status == ManifestStatus.COMPLETED -> TaskBadgeStyle(
            label = TasksStrings.StatusCompleted.asString(),
            bg = scheme.primaryContainer,
            fg = scheme.onPrimaryContainer,
            icon = BmIcons.CheckCircle,
            showSpinner = false,
        )
        status == ManifestStatus.FAILED -> TaskBadgeStyle(
            label = TasksStrings.StatusFailed.asString(),
            bg = scheme.errorContainer,
            fg = scheme.onErrorContainer,
            icon = BmIcons.Error,
            showSpinner = false,
        )
        status == ManifestStatus.PAUSED -> TaskBadgeStyle(
            label = TasksStrings.StatusPaused.asString(),
            bg = scheme.tertiaryContainer,
            fg = scheme.onTertiaryContainer,
            icon = BmIcons.Pause,
            showSpinner = false,
        )
        !isTerminal && !isProcessAlive && hasManifest -> TaskBadgeStyle(
            label = TasksStrings.StatusProcessExited.asString(),
            bg = scheme.tertiaryContainer,
            fg = scheme.onTertiaryContainer,
            icon = BmIcons.Warning,
            showSpinner = false,
        )
        status == ManifestStatus.RUNNING || isProcessAlive -> TaskBadgeStyle(
            label = TasksStrings.StatusRunning.asString(),
            bg = scheme.primaryContainer,
            fg = scheme.onPrimaryContainer,
            icon = null,
            showSpinner = true,
        )
        else -> TaskBadgeStyle(
            label = TasksStrings.StatusUnknown.asString(),
            bg = scheme.surfaceContainerHighest,
            fg = scheme.onSurfaceVariant,
            icon = null,
            showSpinner = false,
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        if (showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(11.dp),
                strokeWidth = 2.dp,
                color = fg,
            )
            Spacer(modifier = Modifier.width(5.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
        )
    }
}

@Composable
private fun SmallTagBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = 6.dp.roundedShape,
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

/**
 * 任务中心空状态组件。
 */
@Composable
internal fun TaskCenterEmptyState(
    isFilteredEmpty: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = 18.dp.roundedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = BmIcons.Assignment,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                modifier = Modifier.size(44.dp),
            )
            Text(
                text = if (isFilteredEmpty) {
                    TasksStrings.EmptyFilteredTitle.asString()
                } else {
                    TasksStrings.EmptyAllTitle.asString()
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (isFilteredEmpty) {
                    TasksStrings.EmptyFilteredDesc.asString()
                } else {
                    TasksStrings.EmptyAllDesc.asString()
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private data class TaskBadgeStyle(
    val label: String,
    val bg: Color,
    val fg: Color,
    val icon: ImageVector?,
    val showSpinner: Boolean,
)
