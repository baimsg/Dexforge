package com.baimsg.ui.tasks.monitor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baimsg.model.task.ManifestActiveStage
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.ReasonCatalog
import com.baimsg.ui.tasks.monitor.composable.DexProjectionList
import com.baimsg.ui.tasks.monitor.composable.EventsTerminalView
import com.baimsg.ui.tasks.monitor.composable.TaskBottomActionBar
import com.baimsg.ui.tasks.monitor.composable.TaskHeaderCard
import com.baimsg.ui.tasks.monitor.strings.TaskStrings
import com.baimsg.ui.routing.TaskMonitorScreen
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope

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

@Composable
private fun TaskMonitorMessage.asString(): String = when (this) {
    is TaskMonitorMessage.Exported -> TaskStrings.ExportSuccess.asString(count, directory)
    TaskMonitorMessage.NothingToExport -> TaskStrings.NothingToExport.asString()
    is TaskMonitorMessage.ExportFailed -> TaskStrings.ExportFailed.asString(reason.orEmpty())
    is TaskMonitorMessage.StopFailed -> TaskStrings.StopFailed.asString(reason.orEmpty())
}
