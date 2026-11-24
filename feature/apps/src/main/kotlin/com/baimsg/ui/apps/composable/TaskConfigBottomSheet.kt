package com.baimsg.ui.apps.composable

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.data.task.DexforgePaths
import com.baimsg.model.AppInfo
import com.baimsg.model.task.DiscoverConfig
import com.baimsg.model.task.RestoreConfig
import com.baimsg.model.task.RestoreExecution
import com.baimsg.model.task.RestoreProtection
import com.baimsg.model.task.RestoreSelection
import com.baimsg.model.task.TaskConfig
import com.baimsg.model.task.TaskIdentity
import com.baimsg.model.task.TaskOutput
import com.baimsg.model.task.TaskTarget
import com.baimsg.ui.apps.strings.AppsStrings
import com.baimsg.ui.composable.BottomSheetDefaults
import com.baimsg.ui.composable.CoverImage
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape

/**
 * 脱壳与代码还原任务启动前置配置底部弹窗（Task Configuration Bottom Sheet）。
 *
 * @param app 当前选中的目标应用元数据
 * @param isAlreadyNoDexopt 当前应用是否已处于系统 `no-dexopt` 免编译名单中
 * @param onCopyPackageName 点击包名复制时的回调
 * @param onDismissRequest 用户点击遮罩或拖拽关闭弹窗的回调
 * @param onStartTask 用户点击启动任务时的回调，回传生成的 [TaskConfig] 及是否自动启用 `no-dexopt`
 * @param modifier 外部修饰符
 * @param sheetState 底部面板状态
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun TaskConfigBottomSheet(
    app: AppInfo,
    isAlreadyNoDexopt: Boolean = false,
    onCopyPackageName: (String) -> Unit = {},
    onDismissRequest: () -> Unit,
    onStartTask: (TaskConfig, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val scrollState = rememberScrollState()

    // 状态配置
    var selectedStage by remember { mutableStateOf(TaskConfig.STAGE_DISCOVER) }
    var autoNoDexopt by remember { mutableStateOf(true) }
    var maxRuntimeSec by remember { mutableIntStateOf(180) }
    var earlyInMemoryCapture by remember { mutableStateOf(true) }
    var candidateMode by remember { mutableStateOf(RestoreSelection.MODE_DECLARED_ALL) }
    var includeConstructors by remember { mutableStateOf(true) }
    var initializeClasses by remember { mutableStateOf(true) }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        dragHandle = { BottomSheetDefaults.DragHandle() },
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .navigationBarsPadding(),
        ) {
            // 标题栏
            Text(
                text = AppsStrings.ConfigTitle.asString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 应用基础信息卡片
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
                shape = 16.dp.roundedShape,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CoverImage(
                        data = app,
                        size = 52.dp,
                        shape = 12.dp.roundedShape,
                        contentDescription = app.packageName,
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = app.packageLabel.ifBlank { app.packageName },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onCopyPackageName(app.packageName) },
                        ) {
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Icon(
                                imageVector = BmIcons.ContentCopy,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                        Text(
                            text = "UID ${app.uid} · API ${app.targetSdkVersion} · v${app.versionName.ifBlank { "—" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 编译策略：no-dexopt 免编译开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = AppsStrings.NoDexoptToggle.asString(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                        )
                        if (isAlreadyNoDexopt) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = AppsStrings.NoDexoptActive.asString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = AppsStrings.NoDexoptDesc.asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = autoNoDexopt,
                    onCheckedChange = { autoNoDexopt = it },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(16.dp))

            // 脱壳模式选择 (Discover vs Restore 卡片)
            Text(
                text = AppsStrings.ActiveStage.asString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(10.dp))

            StageOptionCard(
                title = AppsStrings.StageDiscover.asString(),
                description = AppsStrings.StageDiscoverDesc.asString(),
                selected = selectedStage == TaskConfig.STAGE_DISCOVER,
                onClick = { selectedStage = TaskConfig.STAGE_DISCOVER },
            )

            Spacer(modifier = Modifier.height(8.dp))

            StageOptionCard(
                title = AppsStrings.StageRestore.asString(),
                description = AppsStrings.StageRestoreDesc.asString(),
                selected = selectedStage == TaskConfig.STAGE_RESTORE,
                onClick = { selectedStage = TaskConfig.STAGE_RESTORE },
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 阶段专属配置项
            if (selectedStage == TaskConfig.STAGE_DISCOVER) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = AppsStrings.DiscoverEarlyCapture.asString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = AppsStrings.DiscoverEarlyCaptureDesc.asString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = earlyInMemoryCapture,
                        onCheckedChange = { earlyInMemoryCapture = it },
                    )
                }
            } else {
                Text(
                    text = AppsStrings.RestoreCandidateMode.asString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    FilterChip(
                        selected = candidateMode == RestoreSelection.MODE_DECLARED_ALL,
                        onClick = { candidateMode = RestoreSelection.MODE_DECLARED_ALL },
                        label = { Text(AppsStrings.RestoreModeDeclaredAll.asString()) },
                    )
                    FilterChip(
                        selected = candidateMode == RestoreSelection.MODE_STUB,
                        onClick = { candidateMode = RestoreSelection.MODE_STUB },
                        label = { Text(AppsStrings.RestoreModeStub.asString()) },
                    )
                }
                Text(
                    text = if (candidateMode == RestoreSelection.MODE_DECLARED_ALL) {
                        AppsStrings.RestoreModeDeclaredAllDesc.asString()
                    } else {
                        AppsStrings.RestoreModeStubDesc.asString()
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(10.dp))

                CompactSwitchRow(
                    label = AppsStrings.RestoreIncludeConstructors.asString(),
                    checked = includeConstructors,
                    onCheckedChange = { includeConstructors = it },
                )
                CompactSwitchRow(
                    label = AppsStrings.RestoreInitializeClasses.asString(),
                    checked = initializeClasses,
                    onCheckedChange = { initializeClasses = it },
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 运行超时设置 + 快捷预设 Chips
            val runtimePresets = listOf(60, 180, 300, 600)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                runtimePresets.forEach { presetSec ->
                    FilterChip(
                        selected = maxRuntimeSec == presetSec,
                        onClick = { maxRuntimeSec = presetSec },
                        label = { Text("${presetSec}s") },
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = maxRuntimeSec.toString(),
                onValueChange = { input ->
                    maxRuntimeSec = input.filter { it.isDigit() }.toIntOrNull() ?: 180
                },
                label = { Text(AppsStrings.MaxRuntimeSec.asString()) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(22.dp))

            // 操作按钮组
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(AppsStrings.Cancel.asString())
                }

                Button(
                    onClick = {
                        val taskId = "task_${System.currentTimeMillis()}"
                        val taskConfig = TaskConfig(
                            schemaVersion = 1,
                            task = TaskIdentity(
                                id = taskId,
                                skipIfCompleted = false,
                            ),
                            target = TaskTarget(
                                process = app.packageName,
                                includeChildProcesses = false,
                            ),
                            output = TaskOutput(root = DexforgePaths.outputRoot(app.packageName)),
                            stages = selectedStage,
                            discover = DiscoverConfig(
                                earlyInMemoryCapture = earlyInMemoryCapture,
                                maxRuntimeMs = maxRuntimeSec * 1000,
                            ),
                            restore = if (selectedStage == TaskConfig.STAGE_RESTORE) {
                                RestoreConfig(
                                    selection = RestoreSelection(
                                        candidateMode = candidateMode,
                                        stubKinds = if (candidateMode == RestoreSelection.MODE_STUB) {
                                            RestoreSelection.DEFAULT_STUB_KINDS
                                        } else {
                                            null
                                        },
                                    ),
                                    execution = RestoreExecution(
                                        includeConstructors = includeConstructors,
                                        initializeClasses = initializeClasses,
                                        maxRuntimeMs = maxRuntimeSec * 1000,
                                    ),
                                    protection = RestoreProtection(),
                                )
                            } else {
                                null
                            },
                        )
                        onStartTask(taskConfig, autoNoDexopt)
                    },
                    modifier = Modifier.weight(1.5f),
                ) {
                    Icon(
                        imageVector = BmIcons.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(AppsStrings.StartTask.asString())
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun StageOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = 12.dp.roundedShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(12.dp.roundedShape)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun CompactSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
