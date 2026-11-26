package com.baimsg.ui.tasks.monitor

import android.content.ClipData
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.baimsg.model.task.ManifestStatus
import com.baimsg.model.task.ReasonCatalog
import com.baimsg.ui.UiMessage
import com.baimsg.ui.UiMessageToaster
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.routing.TaskMonitorScreen
import com.baimsg.ui.tasks.monitor.composable.DexProjectionList
import com.baimsg.ui.tasks.monitor.composable.EventsTerminalView
import com.baimsg.ui.tasks.monitor.composable.TaskBottomActionBar
import com.baimsg.ui.tasks.monitor.composable.TaskHeaderCard
import com.baimsg.ui.tasks.monitor.strings.TaskStrings
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

/**
 * 脱壳与代码还原任务实时监控视图（Task Monitor UI）。
 *
 * ## 界面架构与交互能力
 * 1. **权威状态与阶段汇总看板**：直观呈现任务生命周期状态、目标 PID、Discover / Restore 双阶段统计指标、
 *    `checkpoint.json` 实时恢复游标以及 `manifest.reason` / `qualityFlags` 诊断横幅；
 * 2. **DEX 映射清单 (Projections)**：完整展示 DEX/CDEX 格式、捕获来源掩码、权威/已修复/可导出徽标、
 *    类与方法细分统计（含抽取桩方法数 `stub_method_count`）、可读文件大小及一键复制；
 * 3. **诊断事件日志终端 (Events Console)**：展示序列号、尝试次数、触发实体、本地化错误解释与处置建议，
 *    支持智能跟随滚动与一键复制全部日志；
 * 4. **自适应动作底栏**：根据运行态、暂停/进程退出态、终态动态提供「停止任务」、「继续任务 / 重新拉起」与「导出产物 DEX」。
 */
@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(TaskMonitorScreen::class, AppScope::class)
@Composable
public fun TaskMonitorUi(
    state: TaskMonitorUiState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }

    val taskIdCopiedTemplate = TaskStrings.TaskIdCopied.asString("%s")
    val taskDirCopiedTemplate = TaskStrings.TaskDirCopied.asString("%s")
    val dexInfoCopiedTemplate = TaskStrings.DexInfoCopied.asString("%s")
    val logsCopiedTemplate = TaskStrings.LogsCopied.asString(0)

    val copyToClipboard: (String, String) -> Unit = { text, toastMsg ->
        scope.launch {
            clipboard.setClipEntry(clipEntry = ClipEntry(ClipData.newPlainText("DexforgeMonitor", text)))
            state.eventSink(TaskMonitorUiEvent.ShowMessage(UiMessage.Success(message = toastMsg)))
        }
    }

    val snapshot = state.snapshot
    val manifest = snapshot?.manifest
    val rawStatus = manifest?.statusEnum ?: ManifestStatus.UNKNOWN
    val isTerminal = snapshot?.isTerminal ?: false
    val isProcessAlive = snapshot?.processPid != null
    val canResumeOrRelaunch = !isProcessAlive ||
        rawStatus == ManifestStatus.PAUSED ||
        isTerminal ||
        state.isStoppedByUser

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { state.eventSink(TaskMonitorUiEvent.Back) }) {
                        Icon(
                            imageVector = BmIcons.ArrowBack,
                            contentDescription = TaskStrings.Back.asString(),
                        )
                    }
                },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.packageLabel.ifBlank { state.packageName },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable {
                                    copyToClipboard(
                                        state.taskId,
                                        taskIdCopiedTemplate.replace("%s", state.taskId),
                                    )
                                },
                        ) {
                            Text(
                                text = state.taskId,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = BmIcons.ContentCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(11.dp),
                            )
                        }
                    }
                },
                actions = {
                    FilledTonalButton(
                        onClick = { state.eventSink(TaskMonitorUiEvent.ToggleFloatingHud) },
                        shape = 10.dp.roundedShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .height(34.dp),
                    ) {
                        Icon(
                            imageVector = if (state.isFloatingHudShowing) {
                                BmIcons.CloseFullscreen
                            } else {
                                BmIcons.OpenInFull
                            },
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (state.isFloatingHudShowing) {
                                TaskStrings.HideFloatingHud.asString()
                            } else {
                                TaskStrings.ShowFloatingHud.asString()
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    FilledTonalButton(
                        onClick = { state.eventSink(TaskMonitorUiEvent.OpenConfig) },
                        shape = 10.dp.roundedShape,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(34.dp),
                    ) {
                        Icon(
                            imageVector = BmIcons.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = TaskStrings.OpenTaskConfig.asString(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )
                    TaskBottomActionBar(
                        isStopping = state.isStopping,
                        isResuming = state.isResuming,
                        isExporting = state.isExporting,
                        isTerminal = isTerminal,
                        isStoppedByUser = state.isStoppedByUser,
                        canResumeOrRelaunch = canResumeOrRelaunch,
                        onStop = { state.eventSink(TaskMonitorUiEvent.StopTask) },
                        onResume = { state.eventSink(TaskMonitorUiEvent.ResumeTask) },
                        onExport = { state.eventSink(TaskMonitorUiEvent.ExportArtifacts) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                // 1. 顶部权威状态、双阶段汇总、断点游标与诊断看板
                TaskHeaderCard(
                    packageName = state.packageName,
                    taskDir = state.taskDir,
                    snapshot = snapshot,
                    isStoppedByUser = state.isStoppedByUser,
                    onCopyTaskDir = {
                        copyToClipboard(
                            state.taskDir,
                            taskDirCopiedTemplate.replace("%s", state.taskDir),
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )

                // 2. 选项卡切换：DEX 映射清单 vs 诊断事件终端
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
                                    imageVector = BmIcons.Code,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val dexCount = manifest?.dexes?.size ?: 0
                                Text(
                                    text = "${TaskStrings.DexProjection.asString()} ($dexCount)",
                                    fontWeight = if (selectedTabIndex == 0) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        },
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = BmIcons.Terminal,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                val eventCount = snapshot?.events?.size ?: 0
                                Text(
                                    text = "${TaskStrings.EventLogs.asString()} ($eventCount)",
                                    fontWeight = if (selectedTabIndex == 1) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        },
                    )
                }

                // 3. 视图主体内容
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (selectedTabIndex == 0) {
                        DexProjectionList(
                            dexes = manifest?.dexes ?: emptyList(),
                            activeRestoreDexId = snapshot?.checkpoint?.dexId?.takeIf { it.isNotBlank() },
                            onCopyDexInfo = { dex ->
                                val summary = buildString {
                                    append("dex_id=${dex.dexId}")
                                    if (dex.location.isNotBlank()) append(", location=${dex.location}")
                                    if (dex.artifactPath.isNotBlank()) append(", artifact=${dex.artifactPath}")
                                    if (dex.sha256.isNotBlank()) append(", sha256=${dex.sha256}")
                                }
                                copyToClipboard(
                                    summary,
                                    dexInfoCopiedTemplate.replace("%s", dex.dexId),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        val events = snapshot?.events ?: emptyList()
                        EventsTerminalView(
                            events = events,
                            onCopyAllLogs = {
                                val fullLogText = events.joinToString("\n") { ev ->
                                    val info = ReasonCatalog.resolve(ev.reason)
                                    val entityPart = if (ev.entityId.isNotBlank()) " [${ev.entityType}:${ev.entityId}]" else ""
                                    "#${ev.sequence} (attempt=${ev.attempt}) ${ev.stage}/${ev.event} status=${ev.status}$entityPart reason=${ev.reason.ifBlank { "OK" }} - ${info.description}"
                                }
                                copyToClipboard(
                                    fullLogText,
                                    logsCopiedTemplate.replaceFirst("0", events.size.toString()),
                                )
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // 4. 统一使用项目自有的 Sonner 风格 UiMessageToaster
            UiMessageToaster(
                messages = state.messages,
                darkTheme = isSystemInDarkTheme(),
                onRemoveMessage = { id ->
                    state.eventSink(TaskMonitorUiEvent.RemoveMessage(id))
                },
            )
        }
    }
}
