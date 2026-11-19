package com.baimsg.ui.apps.task

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.baimsg.model.task.DexRecord
import com.baimsg.model.task.ManifestActiveStage
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.ReasonCatalog
import com.baimsg.model.task.TaskEvent
import com.baimsg.ui.apps.task.strings.TaskStrings
import com.baimsg.ui.routing.TaskMonitorScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 脱壳与代码还原任务实时监控视图（Task Monitor UI）。
 *
 * ## 界面架构与交互能力
 * 1. **权威状态指示牌**：直观呈现任务生命周期状态（RUNNING, COMPLETED, FAILED, PAUSED 等）与目标 PID；
 * 2. **阶段进度与游标**：解析展示当前活跃阶段（Discovering / Restoring / Done）以及恢复游标进度；
 * 3. **DEX 映射列表 (Projections)**：以卡片形式枚举运行时所发现与还原的所有 DEX 结构（含 canonical 权威状态、方法数等）；
 * 4. **诊断事件终端 (Events Console)**：实时滚动展示 `events.jsonl` 追加事件，结合 [ReasonCatalog] 给出本地化错误解释与处置建议；
 * 5. **特权动作底栏**：提供一键强制停止（Stop）与成果一键导出（Export Artifacts）。
 *
 * @param state 由 [TaskMonitorPresenter] 驱动发射的不可变状态快照
 * @param modifier 外部修饰符
 */
@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(TaskMonitorScreen::class, AppScope::class)
@Composable
public fun TaskMonitorUi(
    state: TaskMonitorUiState,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    // 处理停止与导出结果提示
    state.message?.let { message ->
        val text = message.asString()
        LaunchedEffect(message) {
            snackbarHostState.showSnackbar(text)
            state.eventSink(TaskMonitorUiEvent.MessageShown)
        }
    }

    val snapshot = state.snapshot
    val status = snapshot?.manifest?.statusEnum ?: ManifestStatus.UNKNOWN
    val activeStage = snapshot?.manifest?.activeStageEnum ?: ManifestActiveStage.STARTING

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = state.packageLabel.ifBlank { state.packageName },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = state.taskId,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { state.eventSink(TaskMonitorUiEvent.Back) }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = TaskStrings.Back.asString(),
                        )
                    }
                },
                actions = {
                    if (state.isExporting) {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .size(24.dp)
                                .padding(end = 12.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        IconButton(
                            onClick = { state.eventSink(TaskMonitorUiEvent.ExportArtifacts) },
                        ) {
                            Icon(
                                imageVector = Icons.Default.Download,
                                contentDescription = TaskStrings.ExportArtifacts.asString(),
                            )
                        }
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            // 顶部状态总览看板
            TaskHeaderCard(
                packageName = state.packageName,
                status = status,
                activeStage = activeStage,
                pid = snapshot?.processPid,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            // 选项卡切换：DEX 映射列表 vs 诊断事件日志
            PrimaryTabRow(
                selectedTabIndex = selectedTabIndex,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Tab(
                    selected = selectedTabIndex == 0,
                    onClick = { selectedTabIndex = 0 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Code,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val dexCount = snapshot?.manifest?.dexes?.size ?: 0
                            Text("${TaskStrings.DexProjection.asString()} ($dexCount)")
                        }
                    },
                )
                Tab(
                    selected = selectedTabIndex == 1,
                    onClick = { selectedTabIndex = 1 },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Terminal,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            val eventCount = snapshot?.events?.size ?: 0
                            Text("${TaskStrings.EventLogs.asString()} ($eventCount)")
                        }
                    },
                )
            }

            // 视图主体内容
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (selectedTabIndex == 0) {
                    DexProjectionList(
                        dexes = snapshot?.manifest?.dexes ?: emptyList(),
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    EventsTerminalView(
                        events = snapshot?.events ?: emptyList(),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            HorizontalDivider()

            // 底部操作工具栏
            TaskBottomActionBar(
                isStopping = state.isStopping,
                isExporting = state.isExporting,
                isTerminal = snapshot?.isTerminal ?: false,
                onStop = { state.eventSink(TaskMonitorUiEvent.StopTask) },
                onExport = { state.eventSink(TaskMonitorUiEvent.ExportArtifacts) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            )
        }
    }
}

/**
 * 任务核心状态看板卡片。
 */
@Composable
private fun TaskHeaderCard(
    packageName: String,
    status: ManifestStatus,
    activeStage: ManifestActiveStage,
    pid: Int?,
    modifier: Modifier = Modifier,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        ),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // 状态指示
                StatusBadge(status = status)

                // 阶段标识
                AssistChip(
                    onClick = {},
                    label = {
                        Text(
                            text = when (activeStage) {
                                ManifestActiveStage.STARTING -> "STAGE: STARTING"
                                ManifestActiveStage.DISCOVERING -> "STAGE: DISCOVERING"
                                ManifestActiveStage.FROZEN -> "STAGE: FROZEN"
                                ManifestActiveStage.RESTORING -> "STAGE: RESTORING"
                                ManifestActiveStage.PUBLISHING -> "STAGE: PUBLISHING"
                                ManifestActiveStage.DONE -> "STAGE: DONE"
                                ManifestActiveStage.UNKNOWN -> "STAGE: UNKNOWN"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = packageName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (pid != null) "PID: $pid" else TaskStrings.ProcessStopped.asString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (pid != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

/**
 * 任务生命周期状态标签。
 */
@Composable
private fun StatusBadge(status: ManifestStatus) {
    val (label, containerColor, contentColor, icon) = when (status) {
        ManifestStatus.RUNNING -> Quadruple(
            TaskStrings.StatusRunning.asString(),
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            null,
        )
        ManifestStatus.COMPLETED -> Quadruple(
            TaskStrings.StatusCompleted.asString(),
            Color(0xFFE8F5E9),
            Color(0xFF2E7D32),
            Icons.Default.CheckCircle,
        )
        ManifestStatus.FAILED -> Quadruple(
            TaskStrings.StatusFailed.asString(),
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Default.Error,
        )
        ManifestStatus.PAUSED -> Quadruple(
            TaskStrings.StatusPaused.asString(),
            Color(0xFFFFF8E1),
            Color(0xFFF57F17),
            Icons.Default.Pause,
        )
        ManifestStatus.UNKNOWN -> Quadruple(
            TaskStrings.StatusUnknown.asString(),
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
            null,
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        if (status == ManifestStatus.RUNNING) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 2.dp,
                color = contentColor,
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = contentColor,
        )
    }
}

/**
 * 运行时捕获的 DEX 文件列表。
 */
@Composable
private fun DexProjectionList(
    dexes: List<DexRecord>,
    modifier: Modifier = Modifier,
) {
    if (dexes.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = TaskStrings.NoDexCaptured.asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = dexes, key = { it.dexId }) { dex ->
                DexRecordCard(dex = dex)
            }
        }
    }
}

/**
 * 单个 DEX 映射记录卡片。
 */
@Composable
private fun DexRecordCard(dex: DexRecord) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "DEX #${dex.dexId}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (dex.canonical) {
                        Text(
                            text = "Canonical",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (dex.available) {
                        Text(
                            text = "Available",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF2E7D32),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = dex.location,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = TaskStrings.DexInventory.asString(dex.inventory.methodIdCount, dex.inventory.classCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = TaskStrings.DexByteSize.asString(dex.byteSize),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 诊断事件实时滚动终端控制台。
 */
@Composable
private fun EventsTerminalView(
    events: List<TaskEvent>,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()

    // 新增事件时自动平滑滚动到底部
    LaunchedEffect(events.size) {
        if (events.isNotEmpty()) {
            listState.animateScrollToItem(events.size - 1)
        }
    }

    if (events.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = TaskStrings.NoEvents.asString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(
            state = listState,
            modifier = modifier
                .background(Color(0xFF1E1E1E))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(events) { event ->
                EventLogItem(event = event)
            }
        }
    }
}

/**
 * 单条事件日志渲染行。
 */
@Composable
private fun EventLogItem(event: TaskEvent) {
    val reasonInfo = ReasonCatalog.resolve(event.reason)
    val color = when (reasonInfo.severity) {
        ReasonCatalog.Severity.ENVIRONMENT -> Color(0xFFFF5252)
        ReasonCatalog.Severity.INSPECT -> Color(0xFFFFB74D)
        ReasonCatalog.Severity.RESUME -> Color(0xFF64B5F6)
        ReasonCatalog.Severity.CONFIGURATION -> Color(0xFFE040FB)
        ReasonCatalog.Severity.UNKNOWN -> Color(0xFFE0E0E0)
    }

    val timeFormat = remember { SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault()) }
    val timeStr = remember(event.occurredAtMs) {
        if (event.occurredAtMs > 0) timeFormat.format(Date(event.occurredAtMs)) else "--:--:--"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "[$timeStr]",
                color = Color.Gray,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "${event.stage} / ${event.event} (${event.reason.ifBlank { "OK" }})",
                color = color,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
            )
        }
        if (reasonInfo.description.isNotBlank()) {
            Text(
                text = reasonInfo.description,
                color = Color(0xFFB0BEC5),
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 8.dp, top = 2.dp),
            )
        }
        if (reasonInfo.suggestion.isNotBlank()) {
            Text(
                text = TaskStrings.Suggestion.asString(reasonInfo.suggestion),
                color = Color(0xFF81C784),
                fontSize = 11.sp,
                modifier = Modifier.padding(start = 8.dp, top = 2.dp),
            )
        }
    }
}

/**
 * 底部操作工具栏。
 */
@Composable
private fun TaskBottomActionBar(
    isStopping: Boolean,
    isExporting: Boolean,
    isTerminal: Boolean,
    onStop: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Button(
            onClick = onStop,
            enabled = !isStopping && !isTerminal,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
            ),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Default.Stop,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(TaskStrings.StopTask.asString())
        }

        FilledTonalButton(
            onClick = onExport,
            enabled = !isExporting,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Default.Download,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(TaskStrings.ExportArtifacts.asString())
        }
    }
}

@Composable
private fun TaskMonitorMessage.asString(): String = when (this) {
    is TaskMonitorMessage.Exported -> TaskStrings.ExportSuccess.asString(count, directory)
    TaskMonitorMessage.NothingToExport -> TaskStrings.NothingToExport.asString()
    is TaskMonitorMessage.ExportFailed -> TaskStrings.ExportFailed.asString(reason.orEmpty())
    is TaskMonitorMessage.StopFailed -> TaskStrings.StopFailed.asString(reason.orEmpty())
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
)
