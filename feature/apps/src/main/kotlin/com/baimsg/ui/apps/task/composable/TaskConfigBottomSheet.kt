package com.baimsg.ui.apps.task.composable

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.baimsg.data.apps.PackInfoCache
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
import com.baimsg.ui.apps.task.strings.TaskStrings
import com.baimsg.ui.ktx.painter.toPainter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 脱壳与代码还原任务启动前置配置底部弹窗（Task Configuration Bottom Sheet）。
 *
 * ## 业务与架构定位
 * 当用户在应用管理列表（AppsScreen）中选中某个目标应用时弹出本组件。
 * 本组件负责：
 * 1. 展现目标应用的核心元数据（应用名称、包名、UID 等）；
 * 2. 引导用户选择脱壳阶段：
 *    - **Discover 模式**：内存 DEX 发现与转储，适用于抽取壳的前期分析或通用内存抓取；
 *    - **Restore 模式**：指令级还原，深入拦截 CodeItem 恢复抽取函数；
 * 3. 策略前置配置：是否将目标应用写入系统免预编译白名单（`no-dexopt`），确保 ART 钩子不被编译器优化失效；
 * 4. 构造符合 DexForge Protocol V1 规范的不可变 [TaskConfig] 实体，并回调业务 Presenter。
 *
 * @param app 当前选中的目标应用元数据
 * @param onDismissRequest 用户点击遮罩或拖拽关闭弹窗的回调
 * @param onStartTask 用户点击启动任务时的回调，回传生成的 [TaskConfig] 及是否自动启用 `no-dexopt`
 * @param modifier 外部修饰符
 * @param sheetState 底部面板状态
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun TaskConfigBottomSheet(
    app: AppInfo,
    onDismissRequest: () -> Unit,
    onStartTask: (TaskConfig, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // 状态配置
    var selectedStage by remember { mutableStateOf(TaskConfig.STAGE_DISCOVER) }
    var autoNoDexopt by remember { mutableStateOf(true) }
    var maxRuntimeSec by remember { mutableIntStateOf(180) } // 默认 180 秒
    var candidateMode by remember { mutableStateOf(RestoreSelection.MODE_DECLARED_ALL) }

    // 异步加载应用图标
    val icon by produceState<Drawable?>(initialValue = null, key1 = app.packageName) {
        value = withContext(Dispatchers.IO) {
            PackInfoCache[app.packageName]?.applicationInfo?.loadIcon(context.packageManager)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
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
                text = TaskStrings.ConfigTitle.asString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 应用基础信息卡片
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = icon.toPainter(),
                        contentDescription = app.packageLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(MaterialTheme.shapes.medium),
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.packageLabel.ifBlank { app.packageName },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "UID: ${app.uid}  |  Version: ${app.versionName.ifBlank { "—" }}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 编译策略：no-dexopt 免编译开关
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = TaskStrings.NoDexoptToggle.asString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = TaskStrings.NoDexoptDesc.asString(),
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

            // 脱壳模式选择 (Discover vs Restore)
            Text(
                text = TaskStrings.ActiveStage.asString(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(8.dp))

            // 选项 1: Discover
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selectedStage == TaskConfig.STAGE_DISCOVER,
                        onClick = { selectedStage = TaskConfig.STAGE_DISCOVER },
                        role = Role.RadioButton,
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selectedStage == TaskConfig.STAGE_DISCOVER,
                    onClick = null,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = TaskStrings.StageDiscover.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = TaskStrings.StageDiscoverDesc.asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 选项 2: Restore
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = selectedStage == TaskConfig.STAGE_RESTORE,
                        onClick = { selectedStage = TaskConfig.STAGE_RESTORE },
                        role = Role.RadioButton,
                    )
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = selectedStage == TaskConfig.STAGE_RESTORE,
                    onClick = null,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = TaskStrings.StageRestore.asString(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = TaskStrings.StageRestoreDesc.asString(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 运行超时设置
            OutlinedTextField(
                value = maxRuntimeSec.toString(),
                onValueChange = { input ->
                    maxRuntimeSec = input.filter { it.isDigit() }.toIntOrNull() ?: 180
                },
                label = { Text(TaskStrings.MaxRuntimeSec.asString()) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 操作按钮组
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismissRequest,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(TaskStrings.Cancel.asString())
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
                                // libart 约束：限定 process 时不能同时包含子进程。
                                includeChildProcesses = false,
                            ),
                            // /data/local/tmp 为 shell_data_file，应用进程无法创建文件；
                            // 改用应用私有目录，由 ART 运行时自行创建子目录。
                            output = TaskOutput(root = DexforgePaths.outputRoot(app.packageName)),
                            stages = selectedStage,
                            discover = DiscoverConfig(
                                maxRuntimeMs = maxRuntimeSec * 1000,
                            ),
                            restore = if (selectedStage == TaskConfig.STAGE_RESTORE) {
                                RestoreConfig(
                                    selection = RestoreSelection(candidateMode = candidateMode),
                                    execution = RestoreExecution(maxRuntimeMs = maxRuntimeSec * 1000),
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
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(TaskStrings.StartTask.asString())
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
