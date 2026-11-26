package com.baimsg.ui.tasks.monitor.composable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baimsg.data.task.TaskExecutionSnapshot
import com.baimsg.model.task.DexRecord
import com.baimsg.model.task.ManifestActiveStage
import com.baimsg.model.task.ManifestOutcome
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.ReasonCatalog
import com.baimsg.model.task.StageSummary
import com.baimsg.model.task.TaskCheckpoint
import com.baimsg.model.task.TaskEvent
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.tasks.monitor.strings.TaskStrings
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 任务核心状态、双阶段汇总、断点游标与诊断看板卡片。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TaskHeaderCard(
    packageName: String,
    taskDir: String,
    snapshot: TaskExecutionSnapshot?,
    isStoppedByUser: Boolean,
    onCopyTaskDir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val manifest = snapshot?.manifest
    val checkpoint = snapshot?.checkpoint
    val pid = snapshot?.processPid
    val status = manifest?.statusEnum ?: ManifestStatus.UNKNOWN
    val activeStage = manifest?.activeStageEnum ?: ManifestActiveStage.STARTING
    val outcome = manifest?.outcomeEnum ?: ManifestOutcome.NONE
    val isTerminal = snapshot?.isTerminal ?: false

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        shape = 16.dp.roundedShape,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 第一行：状态胶囊 + 阶段标签 + 产出质量标签 + 进程 PID 胶囊
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    StatusBadge(
                        status = status,
                        isProcessAlive = pid != null,
                        isTerminal = isTerminal,
                        isStoppedByUser = isStoppedByUser,
                        hasManifest = manifest != null,
                    )
                    StagePill(activeStage = activeStage)
                    if (outcome != ManifestOutcome.NONE && outcome != ManifestOutcome.UNKNOWN) {
                        OutcomePill(outcome = outcome)
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                PidBadge(pid = pid)
            }

            // 第二行：包名 + 版本 revision + 可点击复制的任务输出路径
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = packageName,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (manifest != null && manifest.revision > 0) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = TaskStrings.RevisionLabel.asString(manifest.revision),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // 第三行：Discover 与 Restore 双阶段实时汇总统计面板
            if (manifest != null) {
                val showRestoreSummary = activeStage == ManifestActiveStage.RESTORING ||
                    activeStage == ManifestActiveStage.PUBLISHING ||
                    manifest.restoreSummary.methodCount > 0 ||
                    manifest.restoreSummary.capturedMethodCount > 0 ||
                    "restore" in manifest.completedStages

                StageSummariesPanel(
                    discoverSummary = manifest.discoverSummary,
                    fallbackDexCount = manifest.dexes.size,
                    restoreSummary = manifest.restoreSummary,
                    showRestoreSummary = showRestoreSummary,
                )
            }

            // 第四行：实时断点续跑游标 (checkpoint.json)
            AnimatedVisibility(
                visible = checkpoint != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                checkpoint?.let { cp ->
                    CheckpointCursorStrip(checkpoint = cp)
                }
            }

            // 第五行：运行时 reason 诊断与 qualityFlags 提示横幅
            val hasDiagnosticReason = !manifest?.reason.isNullOrBlank()
            val hasQualityFlags = !manifest?.qualityFlags.isNullOrEmpty()
            AnimatedVisibility(
                visible = hasDiagnosticReason || hasQualityFlags,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                if (manifest != null && (hasDiagnosticReason || hasQualityFlags)) {
                    DiagnosticReasonBanner(
                        reasonCode = manifest.reason,
                        qualityFlags = manifest.qualityFlags,
                    )
                }
            }

            // 底部：任务输出目录快捷复制行
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(8.dp.roundedShape)
                    .clickable(onClick = onCopyTaskDir)
                    .padding(vertical = 2.dp),
            ) {
                Text(
                    text = taskDir,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = BmIcons.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

/**
 * Discover 与 Restore 双阶段汇总统计网格与还原进度条。
 */
@Composable
private fun StageSummariesPanel(
    discoverSummary: StageSummary,
    fallbackDexCount: Int,
    restoreSummary: StageSummary,
    showRestoreSummary: Boolean,
) {
    Surface(
        shape = 12.dp.roundedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Discover 统计行
            val resolvedDexCount = maxOf(discoverSummary.dexCount, fallbackDexCount)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = BmIcons.Memory,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = TaskStrings.DiscoverSummaryTitle.asString(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CompactMetricText(
                        label = TaskStrings.SummaryDexes.asString(),
                        value = resolvedDexCount.toString(),
                        highlight = true,
                    )
                    CompactMetricText(
                        label = TaskStrings.SummaryClasses.asString(),
                        value = discoverSummary.classCount.toString(),
                    )
                    CompactMetricText(
                        label = TaskStrings.SummaryMethods.asString(),
                        value = discoverSummary.methodCount.toString(),
                    )
                }
            }

            // Restore 统计与进度条
            if (showRestoreSummary) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = BmIcons.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = TaskStrings.RestoreSummaryTitle.asString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            CompactMetricText(
                                label = TaskStrings.SummaryRestored.asString(),
                                value = restoreSummary.capturedMethodCount.toString(),
                                highlight = true,
                            )
                            CompactMetricText(
                                label = TaskStrings.SummarySkipped.asString(),
                                value = restoreSummary.skippedMethodCount.toString(),
                            )
                            if (restoreSummary.failedMethodCount > 0) {
                                CompactMetricText(
                                    label = TaskStrings.SummaryFailed.asString(),
                                    value = restoreSummary.failedMethodCount.toString(),
                                    isError = true,
                                )
                            }
                        }
                    }

                    val totalTargetMethods = restoreSummary.methodCount
                    val processedMethods = restoreSummary.capturedMethodCount +
                        restoreSummary.skippedMethodCount +
                        restoreSummary.failedMethodCount
                    if (totalTargetMethods > 0) {
                        val progress = (processedMethods.toFloat() / totalTargetMethods.toFloat())
                            .coerceIn(0f, 1f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape),
                            )
                            Text(
                                text = "$processedMethods / $totalTargetMethods",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricText(
    label: String,
    value: String,
    highlight: Boolean = false,
    isError: Boolean = false,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = when {
                isError -> MaterialTheme.colorScheme.error
                highlight -> MaterialTheme.colorScheme.primary
                else -> MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

/**
 * 实时断点续跑游标条 (checkpoint.json)。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CheckpointCursorStrip(checkpoint: TaskCheckpoint) {
    Surface(
        shape = 10.dp.roundedShape,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${checkpoint.stage}/${checkpoint.phase}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (checkpoint.discoveryRound > 0) {
                    Text(
                        text = TaskStrings.CheckpointDiscoverRound.asString(checkpoint.discoveryRound),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                if (checkpoint.dexId.isNotBlank()) {
                    Text(
                        text = "DEX #${checkpoint.dexId}",
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (checkpoint.classCursor > 0 || checkpoint.methodCursor > 0) {
                    Text(
                        text = TaskStrings.CheckpointRestoreCursor.asString(
                            checkpoint.classCursor,
                            checkpoint.methodCursor,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                if (checkpoint.pendingRecoveryCount > 0) {
                    Text(
                        text = TaskStrings.CheckpointPending.asString(checkpoint.pendingRecoveryCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                Text(
                    text = TaskStrings.CheckpointAttempt.asString(checkpoint.attempt),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f),
                )
            }
        }
    }
}

/**
 * 顶层 `manifest.reason` 与 `quality_flags` 诊断横幅。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DiagnosticReasonBanner(
    reasonCode: String,
    qualityFlags: List<String>,
) {
    val reasonInfo = remember(reasonCode) { ReasonCatalog.resolve(reasonCode) }
    val isErrorSeverity = reasonInfo.severity == ReasonCatalog.Severity.ENVIRONMENT ||
        reasonInfo.severity == ReasonCatalog.Severity.CONFIGURATION

    val containerColor = if (isErrorSeverity) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
    }
    val contentColor = if (isErrorSeverity) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onTertiaryContainer
    }

    Surface(
        shape = 10.dp.roundedShape,
        color = containerColor,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (reasonCode.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = if (isErrorSeverity) BmIcons.Error else BmIcons.Warning,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = reasonCode,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = contentColor,
                    )
                }
                Text(
                    text = reasonInfo.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor,
                )
                if (reasonInfo.suggestion.isNotBlank()) {
                    Text(
                        text = TaskStrings.Suggestion.asString(reasonInfo.suggestion),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = contentColor.copy(alpha = 0.9f),
                    )
                }
            }

            if (qualityFlags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    qualityFlags.forEach { flag ->
                        Surface(
                            shape = 6.dp.roundedShape,
                            color = contentColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = flag,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = contentColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 任务生命周期状态徽标（自适应深浅色主题，消除刺眼硬编码浅色背景）。
 */
@Composable
private fun StatusBadge(
    status: ManifestStatus,
    isProcessAlive: Boolean,
    isTerminal: Boolean,
    isStoppedByUser: Boolean,
    hasManifest: Boolean,
) {
    val scheme = MaterialTheme.colorScheme
    val (label, containerColor, contentColor, icon, showSpinner) = when {
        isStoppedByUser && !isTerminal -> StatusVisual(
            label = TaskStrings.StatusStoppedByUser.asString(),
            containerColor = scheme.errorContainer,
            contentColor = scheme.onErrorContainer,
            icon = BmIcons.Stop,
            showSpinner = false,
        )

        status == ManifestStatus.COMPLETED -> StatusVisual(
            label = TaskStrings.StatusCompleted.asString(),
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            icon = BmIcons.CheckCircle,
            showSpinner = false,
        )

        status == ManifestStatus.FAILED -> StatusVisual(
            label = TaskStrings.StatusFailed.asString(),
            containerColor = scheme.errorContainer,
            contentColor = scheme.onErrorContainer,
            icon = BmIcons.Error,
            showSpinner = false,
        )

        status == ManifestStatus.PAUSED -> StatusVisual(
            label = TaskStrings.StatusPaused.asString(),
            containerColor = scheme.tertiaryContainer,
            contentColor = scheme.onTertiaryContainer,
            icon = BmIcons.Pause,
            showSpinner = false,
        )

        status == ManifestStatus.RUNNING && !isProcessAlive && hasManifest -> StatusVisual(
            label = TaskStrings.StatusProcessExited.asString(),
            containerColor = scheme.tertiaryContainer,
            contentColor = scheme.onTertiaryContainer,
            icon = BmIcons.Warning,
            showSpinner = false,
        )

        status == ManifestStatus.RUNNING || isProcessAlive -> StatusVisual(
            label = TaskStrings.StatusRunning.asString(),
            containerColor = scheme.primaryContainer,
            contentColor = scheme.onPrimaryContainer,
            icon = null,
            showSpinner = true,
        )

        else -> StatusVisual(
            label = TaskStrings.StatusUnknown.asString(),
            containerColor = scheme.surfaceContainerHighest,
            contentColor = scheme.onSurfaceVariant,
            icon = null,
            showSpinner = false,
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        if (showSpinner) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
            Spacer(modifier = Modifier.width(6.dp))
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(13.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = contentColor,
        )
    }
}

@Composable
private fun StagePill(activeStage: ManifestActiveStage) {
    val label = when (activeStage) {
        ManifestActiveStage.STARTING -> TaskStrings.StageStarting.asString()
        ManifestActiveStage.DISCOVERING -> TaskStrings.StageDiscovering.asString()
        ManifestActiveStage.FROZEN -> TaskStrings.StageFrozen.asString()
        ManifestActiveStage.RESTORING -> TaskStrings.StageRestoring.asString()
        ManifestActiveStage.PUBLISHING -> TaskStrings.StagePublishing.asString()
        ManifestActiveStage.DONE -> TaskStrings.StageDone.asString()
        ManifestActiveStage.UNKNOWN -> TaskStrings.StageUnknown.asString()
    }

    Surface(
        shape = 8.dp.roundedShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun OutcomePill(outcome: ManifestOutcome) {
    val scheme = MaterialTheme.colorScheme
    val (label, bg, fg) = when (outcome) {
        ManifestOutcome.COMPLETE -> Triple(
            TaskStrings.OutcomeComplete.asString(),
            scheme.primaryContainer,
            scheme.onPrimaryContainer,
        )
        ManifestOutcome.PARTIAL -> Triple(
            TaskStrings.OutcomePartial.asString(),
            scheme.tertiaryContainer,
            scheme.onTertiaryContainer,
        )
        ManifestOutcome.FAILED -> Triple(
            TaskStrings.OutcomeFailed.asString(),
            scheme.errorContainer,
            scheme.onErrorContainer,
        )
        else -> return
    }

    Surface(
        shape = 8.dp.roundedShape,
        color = bg,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun PidBadge(pid: Int?) {
    val isAlive = pid != null
    Surface(
        shape = 8.dp.roundedShape,
        color = if (isAlive) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        },
    ) {
        Text(
            text = if (pid != null) {
                TaskStrings.ProcessPid.asString(pid)
            } else {
                TaskStrings.ProcessStopped.asString()
            },
            style = MaterialTheme.typography.labelSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            color = if (isAlive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onErrorContainer
            },
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

/**
 * 运行时捕获的 DEX 文件映射列表。
 */
@Composable
internal fun DexProjectionList(
    dexes: List<DexRecord>,
    activeRestoreDexId: String?,
    onCopyDexInfo: (DexRecord) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (dexes.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = BmIcons.Code,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = TaskStrings.NoDexCaptured.asString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = TaskStrings.NoDexCapturedHint.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items = dexes, key = { it.dexId }) { dex ->
                DexRecordCard(
                    dex = dex,
                    isCurrentlyRestoring = dex.dexId == activeRestoreDexId,
                    onCopy = { onCopyDexInfo(dex) },
                )
            }
        }
    }
}

/**
 * 单个 DEX 映射记录卡片（完整呈现 Protocol V1 DexRecord 与 DexInventory 字段）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DexRecordCard(
    dex: DexRecord,
    isCurrentlyRestoring: Boolean,
    onCopy: () -> Unit,
) {
    val borderColor = if (isCurrentlyRestoring) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
    }

    Surface(
        shape = 14.dp.roundedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = if (isCurrentlyRestoring) 1.5.dp else 0.8.dp,
            color = borderColor,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(14.dp.roundedShape)
            .clickable(onClick = onCopy),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 第一行：DEX ID + 格式类型 (DEX/CDEX) + 文件大小 + 状态徽标
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "DEX #${dex.dexId}",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                    )
                    DexTagPill(
                        text = dex.kind.uppercase(),
                        containerColor = if (dex.kind.equals(DexRecord.KIND_CDEX, ignoreCase = true)) {
                            MaterialTheme.colorScheme.tertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        contentColor = if (dex.kind.equals(DexRecord.KIND_CDEX, ignoreCase = true)) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    )
                    Text(
                        text = formatByteSize(dex.byteSize),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Icon(
                    imageVector = BmIcons.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
            }

            // 第二行：状态与来源标签（Canonical / Repaired / Available / Complete + SourceMask）
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (dex.canonical) {
                    DexTagPill(
                        text = TaskStrings.DexCanonical.asString(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (dex.repaired) {
                    DexTagPill(
                        text = TaskStrings.DexRepaired.asString(),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (dex.available) {
                    DexTagPill(
                        text = TaskStrings.DexAvailable.asString(),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
                if (dex.inventory.complete) {
                    DexTagPill(
                        text = TaskStrings.DexComplete.asString(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // 解析 source_mask 来源位掩码
                if ((dex.sourceMask and DexRecord.SOURCE_EARLY_IN_MEMORY) != 0) {
                    DexTagPill(
                        text = TaskStrings.DexSourceEarlyMemory.asString(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if ((dex.sourceMask and DexRecord.SOURCE_DEX_CACHE) != 0) {
                    DexTagPill(
                        text = TaskStrings.DexSourceDexCache.asString(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if ((dex.sourceMask and DexRecord.SOURCE_CLASS_LOADER_COOKIE) != 0) {
                    DexTagPill(
                        text = TaskStrings.DexSourceCookie.asString(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 第三行：DEX 原始加载路径 (location) 与产物相对路径
            if (dex.location.isNotBlank()) {
                Text(
                    text = dex.location,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (dex.sha256.isNotBlank()) {
                Text(
                    text = "SHA-256: ${dex.sha256.take(16)}…",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                )
            }

            HorizontalDivider(
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            // 第四行：Inventory 类与方法细分指标
            val inv = dex.inventory
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = TaskStrings.DexStatClasses.asString(inv.classCount),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = TaskStrings.DexStatMethods.asString(inv.methodIdCount),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (inv.codedMethodCount > 0) {
                    Text(
                        text = TaskStrings.DexStatCoded.asString(inv.codedMethodCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (inv.stubMethodCount > 0) {
                    Text(
                        text = TaskStrings.DexStatStubs.asString(inv.stubMethodCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
                if (inv.nativeMethodCount > 0) {
                    Text(
                        text = TaskStrings.DexStatNative.asString(inv.nativeMethodCount),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DexTagPill(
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
 * 诊断事件实时滚动终端控制台（支持智能底部跟随与一键复制全部日志）。
 */
@Composable
internal fun EventsTerminalView(
    events: List<TaskEvent>,
    onCopyAllLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var lastAutoScrolledCount by remember { mutableIntStateOf(0) }

    val isAtBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            if (totalItems == 0) {
                true
            } else {
                val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisibleIndex >= totalItems - 3
            }
        }
    }

    // 仅当用户处于底部附近（或首次加载）时自动平滑滚动到最新事件，不打断用户向上翻阅历史日志
    LaunchedEffect(events.size) {
        if (events.isNotEmpty() && events.size != lastAutoScrolledCount) {
            if (lastAutoScrolledCount == 0 || isAtBottom) {
                listState.animateScrollToItem(events.size - 1)
            }
            lastAutoScrolledCount = events.size
        }
    }

    if (events.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = BmIcons.Terminal,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.size(36.dp),
                )
                Text(
                    text = TaskStrings.NoEvents.asString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = TaskStrings.NoEventsHint.asString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF16181D)),
        ) {
            // 终端顶部工具栏：实时跟随状态 / 回到底部 + 复制全部日志
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF20232A))
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "events.jsonl (${events.size})",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = Color(0xFF9AA0A6),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!isAtBottom) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    listState.animateScrollToItem(events.size - 1)
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Icon(
                                imageVector = BmIcons.ArrowDownward,
                                contentDescription = null,
                                tint = Color(0xFF64B5F6),
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = TaskStrings.ScrollToBottom.asString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF64B5F6),
                            )
                        }
                    }

                    TextButton(
                        onClick = onCopyAllLogs,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.ContentCopy,
                            contentDescription = null,
                            tint = Color(0xFFE0E0E0),
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TaskStrings.CopyAllLogs.asString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE0E0E0),
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = events,
                    key = { "${it.runId}_${it.sequence}_${it.attempt}" },
                ) { event ->
                    EventLogItem(event = event)
                }
            }
        }
    }
}

/**
 * 单条事件日志渲染行（包含序列号、尝试轮次、关联实体、原因解释与处置建议）。
 */
@Composable
private fun EventLogItem(event: TaskEvent) {
    val reasonInfo = remember(event.reason) { ReasonCatalog.resolve(event.reason) }
    val color = when {
        event.statusEnum == ManifestStatus.FAILED ||
            reasonInfo.severity == ReasonCatalog.Severity.ENVIRONMENT -> Color(0xFFFF6B6B)
        reasonInfo.severity == ReasonCatalog.Severity.INSPECT -> Color(0xFFFFB74D)
        reasonInfo.severity == ReasonCatalog.Severity.RESUME -> Color(0xFF64B5F6)
        reasonInfo.severity == ReasonCatalog.Severity.CONFIGURATION -> Color(0xFFE040FB)
        event.statusEnum == ManifestStatus.COMPLETED -> Color(0xFF81C784)
        else -> Color(0xFFE8EAED)
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
    val timeStr = remember(event.occurredAtMs) {
        if (event.occurredAtMs > 0) timeFormat.format(Date(event.occurredAtMs)) else "--:--:--.---"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(8.dp.roundedShape)
            .background(Color(0xFF1E222A))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "[$timeStr]",
                    color = Color(0xFF8A9099),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = "${event.stage}/${event.event}",
                    color = color,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                )
                if (event.entityId.isNotBlank()) {
                    val entityLabel = if (event.entityType.isNotBlank()) {
                        "${event.entityType}:${event.entityId}"
                    } else {
                        event.entityId
                    }
                    Surface(
                        shape = 4.dp.roundedShape,
                        color = Color(0xFF2C313C),
                    ) {
                        Text(
                            text = entityLabel,
                            color = Color(0xFF90CAF9),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }

            Text(
                text = "#${event.sequence}·A${event.attempt}",
                color = Color(0xFF70757A),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
            )
        }

        if (event.reason.isNotBlank()) {
            Text(
                text = "reason: ${event.reason} — ${reasonInfo.description}",
                color = Color(0xFFBDC1C6),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
        }

        if (reasonInfo.suggestion.isNotBlank()) {
            Text(
                text = TaskStrings.Suggestion.asString(reasonInfo.suggestion),
                color = Color(0xFF81C784),
                fontSize = 11.sp,
            )
        }
    }
}

/**
 * 底部自适应操作工具栏。
 *
 * - 运行中：展示「停止任务」+「导出产物 DEX」
 * - 暂停态 / 进程退出 / 已结束：展示「继续任务 / 重新拉起」+（若未到终态且未手动清理）「停止任务」+「导出产物 DEX」
 */
@Composable
internal fun TaskBottomActionBar(
    isStopping: Boolean,
    isResuming: Boolean,
    isExporting: Boolean,
    isTerminal: Boolean,
    isStoppedByUser: Boolean,
    canResumeOrRelaunch: Boolean,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isAnyBusy = isStopping || isResuming || isExporting

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 1. 当任务尚未进入终态且尚未被用户手动停止清理时，提供「停止任务」按钮
        if (!isTerminal && !isStoppedByUser) {
            if (canResumeOrRelaunch) {
                OutlinedButton(
                    onClick = onStop,
                    enabled = !isAnyBusy,
                    shape = 12.dp.roundedShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                    ),
                    modifier = Modifier
                        .weight(0.85f)
                        .height(46.dp),
                ) {
                    if (isStopping) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Icon(
                            imageVector = BmIcons.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TaskStrings.StopTask.asString(),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            } else {
                Button(
                    onClick = onStop,
                    enabled = !isAnyBusy,
                    shape = 12.dp.roundedShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                ) {
                    if (isStopping) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(TaskStrings.StoppingTask.asString())
                    } else {
                        Icon(
                            imageVector = BmIcons.Stop,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = TaskStrings.StopTask.asString(),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // 2. 当任务处于 PAUSED、进程退出或已结束时，提供「继续任务 / 重新拉起」按钮
        if (canResumeOrRelaunch) {
            OutlinedButton(
                onClick = onResume,
                enabled = !isAnyBusy,
                shape = 12.dp.roundedShape,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
            ) {
                if (isResuming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = TaskStrings.ResumingTask.asString(),
                        maxLines = 1,
                    )
                } else {
                    Icon(
                        imageVector = BmIcons.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isTerminal || isStoppedByUser) {
                            TaskStrings.RelaunchTask.asString()
                        } else {
                            TaskStrings.ResumeTask.asString()
                        },
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }

        // 3. 导出产物 DEX 按钮（终态时升级为主 Button，运行中为 FilledTonalButton）
        if (isTerminal || isStoppedByUser) {
            Button(
                onClick = onExport,
                enabled = !isAnyBusy,
                shape = 12.dp.roundedShape,
                modifier = Modifier
                    .weight(1.25f)
                    .height(46.dp),
            ) {
                ExportButtonContent(isExporting = isExporting, onPrimary = true)
            }
        } else {
            FilledTonalButton(
                onClick = onExport,
                enabled = !isAnyBusy,
                shape = 12.dp.roundedShape,
                modifier = Modifier
                    .weight(1.15f)
                    .height(46.dp),
            ) {
                ExportButtonContent(isExporting = isExporting, onPrimary = false)
            }
        }
    }
}

@Composable
private fun ExportButtonContent(
    isExporting: Boolean,
    onPrimary: Boolean,
) {
    if (isExporting) {
        CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            strokeWidth = 2.dp,
            color = if (onPrimary) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = TaskStrings.ExportingArtifacts.asString(),
            maxLines = 1,
        )
    } else {
        Icon(
            imageVector = BmIcons.Download,
            contentDescription = null,
            modifier = Modifier.size(17.dp),
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = TaskStrings.ExportArtifacts.asString(),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

private fun formatByteSize(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    if (kb < 1.0) return "$bytes B"
    val mb = kb / 1024.0
    return if (mb >= 1.0) {
        String.format(Locale.US, "%.2f MB", mb)
    } else {
        String.format(Locale.US, "%.1f KB", kb)
    }
}

private data class StatusVisual(
    val label: String,
    val containerColor: Color,
    val contentColor: Color,
    val icon: ImageVector?,
    val showSpinner: Boolean,
)
