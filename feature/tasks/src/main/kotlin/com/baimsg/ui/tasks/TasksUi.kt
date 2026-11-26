package com.baimsg.ui.tasks

import android.content.ClipData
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.model.task.ManifestStatus
import com.baimsg.ui.UiMessage
import com.baimsg.ui.UiMessageToaster
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.routing.TasksScreen
import com.baimsg.ui.tasks.composable.ArmedInjectedConfigCard
import com.baimsg.ui.tasks.composable.TaskCenterEmptyState
import com.baimsg.ui.tasks.composable.TaskCenterFilterRow
import com.baimsg.ui.tasks.composable.TaskCenterOverviewCard
import com.baimsg.ui.tasks.composable.TaskCenterSearchBar
import com.baimsg.ui.tasks.composable.TaskRecordCard
import com.baimsg.ui.tasks.composable.TaskSectionHeader
import com.baimsg.ui.tasks.strings.TasksStrings
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch

/**
 * 任务中心主界面（Tasks Center UI）。
 *
 * 汇总展示全设备所有已注入的待命配置（`config.json`）与历史/运行中脱壳任务记录（`tasks/task_*`），
 * 支持状态分类筛选、关键词检索、批量清理，以及卡片级一键启动/停止/断点续跑/导出 DEX/改配置/删除。
 */
@OptIn(ExperimentalMaterial3Api::class)
@CircuitInject(TasksScreen::class, AppScope::class)
@Composable
public fun TasksUi(
    state: TasksUiState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboard.current
    val copiedTemplate = TasksStrings.ToastCopied.asString("%s")

    val copyToClipboard: (String) -> Unit = { text ->
        scope.launch {
            clipboard.setClipEntry(clipEntry = ClipEntry(ClipData.newPlainText("DexforgeTask", text)))
            state.eventSink(
                TasksUiEvent.ShowMessage(
                    UiMessage.Success(message = copiedTemplate.replace("%s", text)),
                ),
            )
        }
    }

    // 计算四大核心指标计数
    val activeTaskCount = remember(state.taskRecords) {
        state.taskRecords.count { it.isRunning || it.isPausedOrResumable }
    }
    val completedTaskCount = remember(state.taskRecords) {
        state.taskRecords.count { it.status == ManifestStatus.COMPLETED }
    }
    val failedOrExitedTaskCount = remember(state.taskRecords) {
        state.taskRecords.count {
            it.status == ManifestStatus.FAILED ||
                (!it.isTerminal && it.processPid == null && it.status != ManifestStatus.PAUSED)
        }
    }
    val cleanableHistoryCount = remember(state.taskRecords) {
        state.taskRecords.count { it.isTerminal || it.processPid == null }
    }

    // 根据搜索词与筛选标签过滤待命配置与任务记录
    val query = state.searchQuery.trim()
    val filteredArmedConfigs = remember(
        state.injectedConfigs,
        state.selectedFilter,
        query,
        state.appsByPackage,
    ) {
        if (
            state.selectedFilter != TaskListFilter.ALL &&
            state.selectedFilter != TaskListFilter.ACTIVE
        ) {
            emptyList()
        } else {
            state.injectedConfigs.filter { record ->
                if (query.isEmpty()) return@filter true
                val label = state.appsByPackage[record.packageName]?.packageLabel.orEmpty()
                record.packageName.contains(query, ignoreCase = true) ||
                    label.contains(query, ignoreCase = true) ||
                    record.config.task.id.contains(query, ignoreCase = true)
            }
        }
    }

    val filteredTaskRecords = remember(
        state.taskRecords,
        state.selectedFilter,
        query,
        state.appsByPackage,
    ) {
        state.taskRecords.filter { record ->
            val matchesFilter = when (state.selectedFilter) {
                TaskListFilter.ALL -> true
                TaskListFilter.ACTIVE -> record.isRunning || record.isPausedOrResumable
                TaskListFilter.COMPLETED -> record.status == ManifestStatus.COMPLETED
                TaskListFilter.FAILED -> record.status == ManifestStatus.FAILED ||
                    (!record.isTerminal && record.processPid == null && record.status != ManifestStatus.PAUSED)
            }
            if (!matchesFilter) return@filter false

            if (query.isEmpty()) return@filter true
            val label = state.appsByPackage[record.packageName]?.packageLabel.orEmpty()
            record.packageName.contains(query, ignoreCase = true) ||
                label.contains(query, ignoreCase = true) ||
                record.taskId.contains(query, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = TasksStrings.Title.asString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (state.isInitialLoaded) {
                            Text(
                                text = TasksStrings.SubtitleSummary.asString(
                                    state.injectedConfigs.size,
                                    state.taskRecords.size,
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    IconButton(
                        enabled = !state.isRefreshing,
                        onClick = { state.eventSink(TasksUiEvent.Refresh) },
                    ) {
                        if (state.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = BmIcons.Refresh,
                                contentDescription = TasksStrings.Refresh.asString(),
                            )
                        }
                    }
                },
            )
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            if (state.isInitialLoaded) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // 1. 顶部任务态势概览与批量维护卡片
                    item(key = "overview_card") {
                        TaskCenterOverviewCard(
                            activeCount = activeTaskCount,
                            armedConfigCount = state.injectedConfigs.size,
                            completedCount = completedTaskCount,
                            failedCount = failedOrExitedTaskCount,
                            cleanableHistoryCount = cleanableHistoryCount,
                            isBusy = state.isRefreshing || state.busyItemKey != null,
                            onCleanAllConfigs = { state.eventSink(TasksUiEvent.CleanAllConfigs) },
                            onCleanHistory = { state.eventSink(TasksUiEvent.CleanFinishedHistory) },
                        )
                    }

                    // 2. 搜索栏与状态分类筛选胶囊
                    if (state.injectedConfigs.isNotEmpty() || state.taskRecords.isNotEmpty()) {
                        item(key = "search_and_filter") {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                TaskCenterSearchBar(
                                    query = state.searchQuery,
                                    onQueryChange = {
                                        state.eventSink(TasksUiEvent.UpdateSearchQuery(it))
                                    },
                                )
                                TaskCenterFilterRow(
                                    selectedFilter = state.selectedFilter,
                                    totalCount = state.taskRecords.size + state.injectedConfigs.size,
                                    activeCount = activeTaskCount + state.injectedConfigs.size,
                                    completedCount = completedTaskCount,
                                    failedCount = failedOrExitedTaskCount,
                                    onSelectFilter = {
                                        state.eventSink(TasksUiEvent.SelectFilter(it))
                                    },
                                )
                            }
                        }
                    }

                    // 3. 已注入待命配置分组
                    if (filteredArmedConfigs.isNotEmpty()) {
                        item(key = "armed_configs_header") {
                            TaskSectionHeader(
                                title = TasksStrings.ArmedConfigsSectionTitle.asString(),
                                subtitle = TasksStrings.ArmedConfigsSectionDesc.asString(),
                                count = filteredArmedConfigs.size,
                            )
                        }

                        items(
                            items = filteredArmedConfigs,
                            key = { "armed_${it.packageName}" },
                        ) { armedRecord ->
                            ArmedInjectedConfigCard(
                                record = armedRecord,
                                app = state.appsByPackage[armedRecord.packageName],
                                isBusy = state.busyItemKey == "config:${armedRecord.packageName}" || state.isRefreshing,
                                onStartNow = {
                                    state.eventSink(TasksUiEvent.StartArmedConfig(armedRecord))
                                },
                                onEditConfig = {
                                    state.eventSink(TasksUiEvent.OpenConfig(armedRecord.packageName))
                                },
                                onCleanConfig = {
                                    state.eventSink(TasksUiEvent.CleanConfig(armedRecord.packageName))
                                },
                            )
                        }
                    }

                    // 4. 任务执行记录分组
                    if (filteredTaskRecords.isNotEmpty()) {
                        item(key = "task_records_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TaskSectionHeader(
                                    title = TasksStrings.TaskRecordsSectionTitle.asString(),
                                    subtitle = null,
                                    count = filteredTaskRecords.size,
                                )
                            }
                        }

                        items(
                            items = filteredTaskRecords,
                            key = { "task_${it.packageName}_${it.taskId}" },
                        ) { taskRecord ->
                            TaskRecordCard(
                                record = taskRecord,
                                app = state.appsByPackage[taskRecord.packageName],
                                isBusy = state.busyItemKey == taskRecord.taskId || state.isRefreshing,
                                onOpenMonitor = {
                                    state.eventSink(TasksUiEvent.OpenMonitor(taskRecord))
                                },
                                onOpenConfig = {
                                    state.eventSink(TasksUiEvent.OpenConfig(taskRecord.packageName))
                                },
                                onStop = {
                                    state.eventSink(TasksUiEvent.StopTask(taskRecord))
                                },
                                onResume = {
                                    state.eventSink(TasksUiEvent.ResumeTask(taskRecord))
                                },
                                onExport = {
                                    state.eventSink(TasksUiEvent.ExportTaskArtifacts(taskRecord))
                                },
                                onDelete = {
                                    state.eventSink(TasksUiEvent.DeleteTaskRecord(taskRecord))
                                },
                                onCopyText = copyToClipboard,
                            )
                        }
                    }

                    // 5. 空状态（完全无记录 vs 当前筛选无结果）
                    if (filteredArmedConfigs.isEmpty() && filteredTaskRecords.isEmpty()) {
                        item(key = "empty_state") {
                            val hasAnyData = state.injectedConfigs.isNotEmpty() || state.taskRecords.isNotEmpty()
                            TaskCenterEmptyState(
                                isFilteredEmpty = hasAnyData,
                            )
                        }
                    }

                    item(key = "bottom_spacer") {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            // 6. 统一使用项目自有的 Sonner 风格 UiMessageToaster
            UiMessageToaster(
                messages = state.messages,
                darkTheme = isSystemInDarkTheme(),
                onRemoveMessage = { id ->
                    state.eventSink(TasksUiEvent.RemoveMessage(id))
                },
            )
        }
    }
}
