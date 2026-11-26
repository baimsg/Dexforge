package com.baimsg.ui.tasks.hud

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baimsg.data.task.TaskExecutionSnapshot
import com.baimsg.model.task.ManifestActiveStage
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.ReasonCatalog
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.tasks.monitor.strings.TaskStrings

private val HudDarkScheme = darkColorScheme(
    primary = Color(0xFF64B5F6),
    onPrimary = Color(0xFF062038),
    primaryContainer = Color(0xFF153759),
    onPrimaryContainer = Color(0xFFD1E9FF),
    secondaryContainer = Color(0xFF28303D),
    onSecondaryContainer = Color(0xFFD6E2F0),
    tertiaryContainer = Color(0xFF4A3714),
    onTertiaryContainer = Color(0xFFFFDEA3),
    error = Color(0xFFFF6B6B),
    errorContainer = Color(0xFF521C1C),
    onErrorContainer = Color(0xFFFFDAD6),
    surface = Color(0xF215181E),
    onSurface = Color(0xFFECEFF4),
    onSurfaceVariant = Color(0xFFA5B0C0),
    outlineVariant = Color(0xFF343B48),
)

/**
 * 脱壳与代码还原任务全局两态悬浮 HUD 视图（迷你胶囊态 <-> 展开控制面板态）。
 */
@Composable
internal fun TaskFloatingHudUi(
    packageName: String,
    packageLabel: String,
    taskId: String,
    snapshot: TaskExecutionSnapshot?,
    expanded: Boolean,
    isStopping: Boolean,
    isResuming: Boolean,
    isExporting: Boolean,
    isStoppedByUser: Boolean,
    statusHint: String?,
    onToggleExpanded: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onStopTask: () -> Unit,
    onResumeTask: () -> Unit,
    onExportArtifacts: () -> Unit,
    onReturnToApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    MaterialTheme(colorScheme = HudDarkScheme) {
        Box(
            modifier = Modifier.pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            },
        ) {
            AnimatedContent(
                targetState = expanded,
                transitionSpec = {
                    fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
                },
                label = "HudExpandCollapse",
            ) { isExpanded ->
                if (!isExpanded) {
                    CollapsedHudPill(
                        packageLabel = packageLabel.ifBlank { packageName },
                        snapshot = snapshot,
                        isStoppedByUser = isStoppedByUser,
                        onExpand = onToggleExpanded,
                        onDismiss = onDismiss,
                    )
                } else {
                    ExpandedHudPanel(
                        packageName = packageName,
                        packageLabel = packageLabel.ifBlank { packageName },
                        taskId = taskId,
                        snapshot = snapshot,
                        isStopping = isStopping,
                        isResuming = isResuming,
                        isExporting = isExporting,
                        isStoppedByUser = isStoppedByUser,
                        statusHint = statusHint,
                        onCollapse = onToggleExpanded,
                        onStopTask = onStopTask,
                        onResumeTask = onResumeTask,
                        onExportArtifacts = onExportArtifacts,
                        onReturnToApp = onReturnToApp,
                        onDismiss = onDismiss,
                    )
                }
            }
        }
    }
}

/**
 * 迷你胶囊态：极简紧凑，不遮挡目标应用界面，实时显示阶段、DEX 数与还原进度。
 */
@Composable
private fun CollapsedHudPill(
    packageLabel: String,
    snapshot: TaskExecutionSnapshot?,
    isStoppedByUser: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
) {
    val manifest = snapshot?.manifest
    val status = manifest?.statusEnum ?: ManifestStatus.UNKNOWN
    val stage = manifest?.activeStageEnum ?: ManifestActiveStage.STARTING
    val isTerminal = snapshot?.isTerminal ?: false
    val isProcessAlive = snapshot?.processPid != null

    val discDexCount = maxOf(manifest?.discoverSummary?.dexCount ?: 0, manifest?.dexes?.size ?: 0)
    val restSummary = manifest?.restoreSummary
    val restTotal = restSummary?.methodCount ?: 0
    val restDone = (restSummary?.capturedMethodCount ?: 0) +
        (restSummary?.skippedMethodCount ?: 0) +
        (restSummary?.failedMethodCount ?: 0)
    val restoreProgress = if (restTotal > 0) {
        (restDone.toFloat() / restTotal.toFloat()).coerceIn(0f, 1f)
    } else {
        null
    }

    val summaryText = when {
        isStoppedByUser && !isTerminal -> TaskStrings.StatusStoppedByUser.asString()
        status == ManifestStatus.COMPLETED -> "${TaskStrings.StatusCompleted.asString()} · $discDexCount DEX"
        status == ManifestStatus.FAILED -> TaskStrings.StatusFailed.asString()
        status == ManifestStatus.PAUSED -> "${TaskStrings.StatusPaused.asString()} · $discDexCount DEX"
        !isTerminal && !isProcessAlive && manifest != null -> TaskStrings.StatusProcessExited.asString()
        stage == ManifestActiveStage.RESTORING && restTotal > 0 ->
            "Restore ${restSummary?.capturedMethodCount ?: 0}/$restTotal"
        stage == ManifestActiveStage.RESTORING ->
            "Restore · ${restSummary?.capturedMethodCount ?: 0} methods"
        manifest != null ->
            "Discover · $discDexCount DEX · ${manifest.discoverSummary.classCount} cls"
        isProcessAlive -> "PID ${snapshot.processPid} · ${TaskStrings.StageStarting.asString()}"
        else -> TaskStrings.StatusUnknown.asString()
    }

    val borderColor = when {
        isStoppedByUser || status == ManifestStatus.FAILED -> Color(0xFFFF6B6B).copy(alpha = 0.7f)
        status == ManifestStatus.COMPLETED -> Color(0xFF81C784).copy(alpha = 0.75f)
        status == ManifestStatus.PAUSED || (!isTerminal && !isProcessAlive && manifest != null) ->
            Color(0xFFFFB74D).copy(alpha = 0.75f)
        else -> Color(0xFF64B5F6).copy(alpha = 0.7f)
    }

    Surface(
        shape = 22.dp.roundedShape,
        color = Color(0xEE15181E),
        border = BorderStroke(width = 1.2.dp, color = borderColor),
        shadowElevation = 8.dp,
        modifier = Modifier
            .clip(22.dp.roundedShape)
            .clickable(onClick = onExpand),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(start = 11.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
            ) {
                HudStatusDot(
                    status = status,
                    isProcessAlive = isProcessAlive,
                    isTerminal = isTerminal,
                    isStoppedByUser = isStoppedByUser,
                    hasManifest = manifest != null,
                )

                Column(
                    modifier = Modifier.widthIn(max = 175.dp),
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = packageLabel,
                        color = Color(0xFFECEFF4),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = summaryText,
                        color = Color(0xFFB8C4D4),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(22.dp),
                ) {
                    Icon(
                        imageVector = BmIcons.Clear,
                        contentDescription = null,
                        tint = Color(0xFF9AA0A6),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            if (restoreProgress != null && !isTerminal) {
                LinearProgressIndicator(
                    progress = { restoreProgress },
                    color = Color(0xFF64B5F6),
                    trackColor = Color(0xFF28303D),
                    modifier = Modifier
                        .width(210.dp)
                        .height(2.5.dp),
                )
            }
        }
    }
}

/**
 * 展开控制面板态：直接在目标应用上方展示完整阶段进度、游标、诊断提示及「停止/续跑/导出/回主界面」按钮。
 */
@Composable
private fun ExpandedHudPanel(
    packageName: String,
    packageLabel: String,
    taskId: String,
    snapshot: TaskExecutionSnapshot?,
    isStopping: Boolean,
    isResuming: Boolean,
    isExporting: Boolean,
    isStoppedByUser: Boolean,
    statusHint: String?,
    onCollapse: () -> Unit,
    onStopTask: () -> Unit,
    onResumeTask: () -> Unit,
    onExportArtifacts: () -> Unit,
    onReturnToApp: () -> Unit,
    onDismiss: () -> Unit,
) {
    val manifest = snapshot?.manifest
    val checkpoint = snapshot?.checkpoint
    val pid = snapshot?.processPid
    val status = manifest?.statusEnum ?: ManifestStatus.UNKNOWN
    val activeStage = manifest?.activeStageEnum ?: ManifestActiveStage.STARTING
    val isTerminal = snapshot?.isTerminal ?: false
    val isProcessAlive = pid != null
    val canResumeOrRelaunch = !isProcessAlive ||
        status == ManifestStatus.PAUSED ||
        isTerminal ||
        isStoppedByUser
    val isAnyBusy = isStopping || isResuming || isExporting

    val discDexCount = maxOf(manifest?.discoverSummary?.dexCount ?: 0, manifest?.dexes?.size ?: 0)
    val discClassCount = manifest?.discoverSummary?.classCount ?: 0
    val discMethodCount = manifest?.discoverSummary?.methodCount ?: 0

    val restSummary = manifest?.restoreSummary
    val restCaptured = restSummary?.capturedMethodCount ?: 0
    val restSkipped = restSummary?.skippedMethodCount ?: 0
    val restFailed = restSummary?.failedMethodCount ?: 0
    val restTotal = restSummary?.methodCount ?: 0

    Surface(
        shape = 16.dp.roundedShape,
        color = Color(0xF515181E),
        border = BorderStroke(
            width = 1.dp,
            color = Color(0xFF384252),
        ),
        shadowElevation = 12.dp,
        modifier = Modifier.width(276.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. 顶部拖拽与控制栏：状态灯 + 应用名称/PID + 回主应用 / 收起 / 关闭
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    HudStatusDot(
                        status = status,
                        isProcessAlive = isProcessAlive,
                        isTerminal = isTerminal,
                        isStoppedByUser = isStoppedByUser,
                        hasManifest = manifest != null,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = packageLabel,
                            color = Color(0xFFECEFF4),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (pid != null) "PID $pid · $taskId" else "${TaskStrings.ProcessStopped.asString()} · $taskId",
                            color = if (pid != null) Color(0xFF64B5F6) else Color(0xFFFF8A80),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 回 DexForge 主界面
                    IconButton(
                        onClick = onReturnToApp,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Terminal,
                            contentDescription = null,
                            tint = Color(0xFF64B5F6),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    // 收起为迷你胶囊
                    IconButton(
                        onClick = onCollapse,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.CloseFullscreen,
                            contentDescription = null,
                            tint = Color(0xFFB8C4D4),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    // 关闭悬浮窗
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(26.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Clear,
                            contentDescription = null,
                            tint = Color(0xFF9AA0A6),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF2D3542))

            // 2. 当前阶段与 Checkpoint 游标
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = 6.dp.roundedShape,
                    color = Color(0xFF252D3A),
                ) {
                    Text(
                        text = activeStage.value.uppercase(),
                        color = Color(0xFF90CAF9),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }

                val cursorText = when {
                    checkpoint != null && checkpoint.dexId.isNotBlank() ->
                        "DEX #${checkpoint.dexId} · C#${checkpoint.classCursor}/M#${checkpoint.methodCursor}"
                    checkpoint != null && checkpoint.discoveryRound > 0 ->
                        TaskStrings.CheckpointDiscoverRound.asString(checkpoint.discoveryRound)
                    manifest != null && manifest.revision > 0 ->
                        "Rev #${manifest.revision}"
                    else -> packageName
                }
                Text(
                    text = cursorText,
                    color = Color(0xFFA5B0C0),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 3. Discover & Restore 指标面板
            Surface(
                shape = 10.dp.roundedShape,
                color = Color(0xFF1E232D),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        HudMetricItem(label = "DEX", value = discDexCount.toString(), highlight = true)
                        HudMetricItem(label = TaskStrings.SummaryClasses.asString(), value = discClassCount.toString())
                        HudMetricItem(label = TaskStrings.SummaryMethods.asString(), value = discMethodCount.toString())
                    }

                    if (activeStage == ManifestActiveStage.RESTORING || restCaptured > 0 || restTotal > 0) {
                        HorizontalDivider(thickness = 0.5.dp, color = Color(0xFF2E3646))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            HudMetricItem(
                                label = TaskStrings.SummaryRestored.asString(),
                                value = restCaptured.toString(),
                                highlight = true,
                            )
                            HudMetricItem(
                                label = TaskStrings.SummarySkipped.asString(),
                                value = restSkipped.toString(),
                            )
                            HudMetricItem(
                                label = TaskStrings.SummaryFailed.asString(),
                                value = restFailed.toString(),
                                isError = restFailed > 0,
                            )
                        }

                        val processed = restCaptured + restSkipped + restFailed
                        if (restTotal > 0) {
                            val progress = (processed.toFloat() / restTotal.toFloat()).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progress },
                                color = Color(0xFF64B5F6),
                                trackColor = Color(0xFF2D3542),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                }
            }

            // 4. 实时诊断原因或操作结果提示
            val displayHint = statusHint?.takeIf { it.isNotBlank() }
                ?: manifest?.reason?.takeIf { it.isNotBlank() }?.let { code ->
                    val info = remember(code) { ReasonCatalog.resolve(code) }
                    "$code: ${info.description}"
                }
            if (!displayHint.isNullOrBlank()) {
                Text(
                    text = displayHint,
                    color = if (statusHint != null) Color(0xFF81C784) else Color(0xFFFFB74D),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 5. 底部快捷动作按钮
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isTerminal && !isStoppedByUser) {
                    Button(
                        enabled = !isAnyBusy,
                        onClick = onStopTask,
                        shape = 8.dp.roundedShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFD32F2F),
                            contentColor = Color.White,
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(0.9f)
                            .height(32.dp),
                    ) {
                        if (isStopping) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = Color.White,
                            )
                        } else {
                            Icon(
                                imageVector = BmIcons.Stop,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = TaskStrings.StopTask.asString(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                if (canResumeOrRelaunch) {
                    OutlinedButton(
                        enabled = !isAnyBusy,
                        onClick = onResumeTask,
                        shape = 8.dp.roundedShape,
                        border = BorderStroke(1.dp, Color(0xFF64B5F6).copy(alpha = 0.6f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp),
                    ) {
                        if (isResuming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = Color(0xFF64B5F6),
                            )
                        } else {
                            Icon(
                                imageVector = BmIcons.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFF64B5F6),
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = if (isTerminal || isStoppedByUser) {
                                    TaskStrings.RelaunchTask.asString()
                                } else {
                                    TaskStrings.ResumeTask.asString()
                                },
                                color = Color(0xFF64B5F6),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }

                FilledTonalButton(
                    enabled = !isAnyBusy,
                    onClick = onExportArtifacts,
                    shape = 8.dp.roundedShape,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.05f)
                        .height(32.dp),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.8.dp,
                        )
                    } else {
                        Icon(
                            imageVector = BmIcons.Download,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = TaskStrings.ExportArtifacts.asString(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudStatusDot(
    status: ManifestStatus,
    isProcessAlive: Boolean,
    isTerminal: Boolean,
    isStoppedByUser: Boolean,
    hasManifest: Boolean,
) {
    when {
        isStoppedByUser && !isTerminal -> Icon(
            imageVector = BmIcons.Stop,
            contentDescription = null,
            tint = Color(0xFFFF6B6B),
            modifier = Modifier.size(15.dp),
        )
        status == ManifestStatus.COMPLETED -> Icon(
            imageVector = BmIcons.CheckCircle,
            contentDescription = null,
            tint = Color(0xFF81C784),
            modifier = Modifier.size(15.dp),
        )
        status == ManifestStatus.FAILED -> Icon(
            imageVector = BmIcons.Error,
            contentDescription = null,
            tint = Color(0xFFFF6B6B),
            modifier = Modifier.size(15.dp),
        )
        status == ManifestStatus.PAUSED || (!isTerminal && !isProcessAlive && hasManifest) -> Icon(
            imageVector = BmIcons.Pause,
            contentDescription = null,
            tint = Color(0xFFFFB74D),
            modifier = Modifier.size(15.dp),
        )
        status == ManifestStatus.RUNNING || isProcessAlive -> CircularProgressIndicator(
            modifier = Modifier.size(14.dp),
            strokeWidth = 2.dp,
            color = Color(0xFF64B5F6),
        )
        else -> Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(Color(0xFF78909C)),
        )
    }
}

@Composable
private fun HudMetricItem(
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
            color = Color(0xFF9AA0A6),
            fontSize = 10.sp,
        )
        Text(
            text = value,
            color = when {
                isError -> Color(0xFFFF6B6B)
                highlight -> Color(0xFF64B5F6)
                else -> Color(0xFFECEFF4)
            },
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
        )
    }
}
