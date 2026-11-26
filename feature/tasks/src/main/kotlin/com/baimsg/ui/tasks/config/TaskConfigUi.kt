package com.baimsg.ui.tasks.config

import android.content.ClipData
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.baimsg.ui.UiMessage
import com.baimsg.ui.UiMessageToaster
import com.baimsg.ui.icon.BmIcons
import com.baimsg.ui.ktx.layout.roundedShape
import com.baimsg.ui.ktx.modifier.scroll.overScrollVertical
import com.baimsg.ui.ktx.modifier.scroll.parabolaScrollEasing
import com.baimsg.ui.preview.MultiThemePreviews
import com.baimsg.ui.routing.TaskConfigScreen
import com.baimsg.ui.tasks.config.composable.CompactNumberParameterRow
import com.baimsg.ui.tasks.config.composable.ConfigSectionCard
import com.baimsg.ui.tasks.config.composable.DetailedSwitchRow
import com.baimsg.ui.tasks.config.composable.ProtocolJsonPreviewCard
import com.baimsg.ui.tasks.config.composable.ProtocolKeyBadge
import com.baimsg.ui.tasks.config.composable.SelectableOptionPill
import com.baimsg.ui.tasks.config.composable.StageOptionCard
import com.baimsg.ui.tasks.config.composable.TargetAppAndPolicyHeaderCard
import com.baimsg.ui.tasks.config.strings.TaskConfigStrings
import com.baimsg.ui.theme.DexforgePreviewTheme
import com.slack.circuit.codegen.annotations.CircuitInject
import dev.zacsweers.metro.AppScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

private const val DEFAULT_DISCOVER_RUNTIME_SEC = 260
private const val DEFAULT_RESTORE_RUNTIME_SEC = 600
private const val DEFAULT_FIRST_SCAN_DELAY_SEC = 10
private const val DEFAULT_EARLY_CAPTURE_MIN_SEC = 10
private const val DEFAULT_ACTIVE_SCAN_INTERVAL_SEC = 3
private const val DEFAULT_IDLE_SCAN_INTERVAL_SEC = 3
private const val DEFAULT_FINISH_IDLE_ROUNDS = 1
private const val DEFAULT_COOKIE_MAX_ATTEMPTS = 2
private const val DEFAULT_MAX_DEX_RECORDS = 256
private const val DEFAULT_STALL_TIMEOUT_SEC = 0

private val PrettyTaskJson = Json {
    prettyPrint = true
    encodeDefaults = true
}

/**
 * 脱壳与代码还原任务独立配置页（Task Configuration Screen UI）。
 *
 */
@CircuitInject(TaskConfigScreen::class, AppScope::class)
@Composable
public fun TaskConfigUi(
    state: TaskConfigUiState,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboard.current
    val scrollState = rememberScrollState()

    val packageCopiedTemplate = TaskConfigStrings.PackageCopied.asString("%s")
    val jsonCopiedMessage = TaskConfigStrings.JsonCopied.asString()


    val copyToClipboard: suspend (String, String) -> Unit = { text, toastMsg ->
        clipboard.setClipEntry(clipEntry = ClipEntry(ClipData.newPlainText("DexforgeConfig", text)))
        state.eventSink(TaskConfigUiEvent.ShowMessage(UiMessage.Success(message = toastMsg)))
    }

    // 记录已同步的远端配置版本，防止屏幕旋转时覆盖用户未保存的本地编辑
    var appliedLoadVersion by rememberSaveable { mutableIntStateOf(0) }

    // 1. 执行阶段与双阶段独立超时预算 (Discover 260s / Restore 600s)
    var selectedStage by rememberSaveable { mutableStateOf(TaskConfig.STAGE_DISCOVER) }
    var discoverRuntimeInput by rememberSaveable { mutableStateOf(DEFAULT_DISCOVER_RUNTIME_SEC.toString()) }
    var restoreRuntimeInput by rememberSaveable { mutableStateOf(DEFAULT_RESTORE_RUNTIME_SEC.toString()) }

    // 2. Target 进程范围与 Task 身份标识
    var targetProcessInput by rememberSaveable(state.packageName) { mutableStateOf(state.packageName) }
    var includeChildProcesses by rememberSaveable { mutableStateOf(false) }
    var customTaskIdInput by rememberSaveable { mutableStateOf("task_${System.currentTimeMillis()}") }
    var taskIdManuallyEdited by rememberSaveable { mutableStateOf(false) }
    var skipIfCompleted by rememberSaveable { mutableStateOf(false) }

    // 3. Discover 全部 9 项参数
    var earlyInMemoryCapture by rememberSaveable { mutableStateOf(true) }
    var earlyCaptureMinInput by rememberSaveable { mutableStateOf(DEFAULT_EARLY_CAPTURE_MIN_SEC.toString()) }
    var firstScanDelayInput by rememberSaveable { mutableStateOf(DEFAULT_FIRST_SCAN_DELAY_SEC.toString()) }
    var activeScanIntervalInput by rememberSaveable { mutableStateOf(DEFAULT_ACTIVE_SCAN_INTERVAL_SEC.toString()) }
    var idleScanIntervalInput by rememberSaveable { mutableStateOf(DEFAULT_IDLE_SCAN_INTERVAL_SEC.toString()) }
    var finishIdleRoundsInput by rememberSaveable { mutableStateOf(DEFAULT_FINISH_IDLE_ROUNDS.toString()) }
    var cookieMaxAttemptsInput by rememberSaveable { mutableStateOf(DEFAULT_COOKIE_MAX_ATTEMPTS.toString()) }
    var maxDexRecordsInput by rememberSaveable { mutableStateOf(DEFAULT_MAX_DEX_RECORDS.toString()) }

    // 4. Restore 全部 9 项参数（selection + execution + protection）
    var candidateMode by rememberSaveable { mutableStateOf(RestoreSelection.MODE_DECLARED_ALL) }
    var selectedStubKinds by rememberSaveable { mutableStateOf(RestoreSelection.DEFAULT_STUB_KINDS) }
    var dexIdsInput by rememberSaveable { mutableStateOf("") }
    var includeConstructors by rememberSaveable { mutableStateOf(true) }
    var initializeClasses by rememberSaveable { mutableStateOf(true) }
    var stallTimeoutInput by rememberSaveable { mutableStateOf(DEFAULT_STALL_TIMEOUT_SEC.toString()) }
    var protectJavaTermination by rememberSaveable { mutableStateOf(true) }
    var protectUncaughtException by rememberSaveable { mutableStateOf(true) }

    // 5. 折叠面板状态
    var advancedExpanded by rememberSaveable { mutableStateOf(false) }
    var jsonPreviewExpanded by rememberSaveable { mutableStateOf(false) }

    // 当进入界面读取到目标应用已有的 config.json 时，自动回填并刷新全部表单项
    LaunchedEffect(state.configLoadVersion, state.loadedConfig) {
        val existing = state.loadedConfig
        if (existing != null && state.configLoadVersion > appliedLoadVersion) {
            appliedLoadVersion = state.configLoadVersion

            selectedStage = existing.stages
            customTaskIdInput = existing.task.id
            taskIdManuallyEdited = false
            skipIfCompleted = existing.task.skipIfCompleted
            targetProcessInput = existing.target.process.orEmpty()
            includeChildProcesses = existing.target.includeChildProcesses

            val disc = existing.discover
            earlyInMemoryCapture = disc.earlyInMemoryCapture
            firstScanDelayInput = (disc.firstScanDelayMs / 1000).toString()
            earlyCaptureMinInput = (disc.earlyInMemoryCaptureMinMs / 1000).toString()
            activeScanIntervalInput = (disc.activeScanIntervalMs / 1000).toString()
            idleScanIntervalInput = (disc.idleScanIntervalMs / 1000).toString()
            finishIdleRoundsInput = disc.finishIdleRounds.toString()
            cookieMaxAttemptsInput = disc.cookieMaxAttempts.toString()
            maxDexRecordsInput = disc.maxDexRecords.toString()
            discoverRuntimeInput = (disc.maxRuntimeMs / 1000).toString()

            existing.restore?.let { rest ->
                candidateMode = rest.selection.candidateMode
                selectedStubKinds = rest.selection.stubKinds?.ifEmpty {
                    RestoreSelection.DEFAULT_STUB_KINDS
                } ?: RestoreSelection.DEFAULT_STUB_KINDS
                dexIdsInput = rest.selection.dexIds.joinToString(", ")

                includeConstructors = rest.execution.includeConstructors
                initializeClasses = rest.execution.initializeClasses
                restoreRuntimeInput = (rest.execution.maxRuntimeMs / 1000).toString()
                stallTimeoutInput = (rest.execution.stallTimeoutMs / 1000).toString()

                protectJavaTermination = rest.protection.javaTermination
                protectUncaughtException = rest.protection.uncaughtException
            }
        }
    }

    // 解析数值并构建实时 TaskConfig
    val resolvedDiscoverRuntimeSec = discoverRuntimeInput.toIntOrNull()?.coerceAtLeast(10) ?: DEFAULT_DISCOVER_RUNTIME_SEC
    val resolvedRestoreRuntimeSec = restoreRuntimeInput.toIntOrNull()?.coerceAtLeast(10) ?: DEFAULT_RESTORE_RUNTIME_SEC
    val resolvedFirstScanDelaySec = firstScanDelayInput.toIntOrNull()?.coerceAtLeast(0) ?: DEFAULT_FIRST_SCAN_DELAY_SEC
    val resolvedEarlyCaptureMinSec = earlyCaptureMinInput.toIntOrNull()?.coerceAtLeast(0) ?: DEFAULT_EARLY_CAPTURE_MIN_SEC
    val resolvedActiveIntervalSec = activeScanIntervalInput.toIntOrNull()?.coerceAtLeast(1) ?: DEFAULT_ACTIVE_SCAN_INTERVAL_SEC
    val resolvedIdleIntervalSec = idleScanIntervalInput.toIntOrNull()?.coerceAtLeast(1) ?: DEFAULT_IDLE_SCAN_INTERVAL_SEC
    val resolvedFinishIdleRounds = finishIdleRoundsInput.toIntOrNull()?.coerceAtLeast(1) ?: DEFAULT_FINISH_IDLE_ROUNDS
    val resolvedCookieAttempts = cookieMaxAttemptsInput.toIntOrNull()?.coerceAtLeast(1) ?: DEFAULT_COOKIE_MAX_ATTEMPTS
    val resolvedMaxDexRecords = maxDexRecordsInput.toIntOrNull()?.coerceAtLeast(1) ?: DEFAULT_MAX_DEX_RECORDS
    val resolvedStallTimeoutSec = stallTimeoutInput.toIntOrNull()?.coerceAtLeast(0) ?: DEFAULT_STALL_TIMEOUT_SEC
    val parsedDexIds = remember(dexIdsInput) {
        dexIdsInput.split(",", "，", " ")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    val currentTaskConfig = remember(
        state.packageName,
        customTaskIdInput,
        skipIfCompleted,
        targetProcessInput,
        includeChildProcesses,
        selectedStage,
        earlyInMemoryCapture,
        resolvedFirstScanDelaySec,
        resolvedEarlyCaptureMinSec,
        resolvedActiveIntervalSec,
        resolvedIdleIntervalSec,
        resolvedFinishIdleRounds,
        resolvedCookieAttempts,
        resolvedMaxDexRecords,
        resolvedDiscoverRuntimeSec,
        candidateMode,
        selectedStubKinds,
        parsedDexIds,
        includeConstructors,
        initializeClasses,
        resolvedRestoreRuntimeSec,
        resolvedStallTimeoutSec,
        protectJavaTermination,
        protectUncaughtException,
    ) {
        val resolvedTaskId = customTaskIdInput.trim().ifBlank { "task_${System.currentTimeMillis()}" }
        val resolvedProcess = targetProcessInput.trim().ifBlank { null }
        val resolvedOutputRoot = state.loadedConfig?.output?.root?.takeIf { it.isNotBlank() }
            ?: DexforgePaths.outputRoot(state.packageName)

        TaskConfig(
            schemaVersion = 1,
            task = TaskIdentity(
                id = resolvedTaskId,
                skipIfCompleted = skipIfCompleted,
            ),
            target = TaskTarget(
                process = resolvedProcess,
                includeChildProcesses = includeChildProcesses,
            ),
            output = TaskOutput(root = resolvedOutputRoot),
            stages = selectedStage,
            discover = DiscoverConfig(
                earlyInMemoryCapture = earlyInMemoryCapture,
                firstScanDelayMs = resolvedFirstScanDelaySec * 1000,
                activeScanIntervalMs = resolvedActiveIntervalSec * 1000,
                idleScanIntervalMs = resolvedIdleIntervalSec * 1000,
                finishIdleRounds = resolvedFinishIdleRounds,
                earlyInMemoryCaptureMinMs = resolvedEarlyCaptureMinSec * 1000,
                maxRuntimeMs = resolvedDiscoverRuntimeSec * 1000,
                cookieMaxAttempts = resolvedCookieAttempts,
                maxDexRecords = resolvedMaxDexRecords,
            ),
            restore = if (selectedStage == TaskConfig.STAGE_RESTORE) {
                RestoreConfig(
                    selection = RestoreSelection(
                        candidateMode = candidateMode,
                        stubKinds = if (candidateMode == RestoreSelection.MODE_STUB) {
                            selectedStubKinds.ifEmpty { RestoreSelection.DEFAULT_STUB_KINDS }
                        } else {
                            null
                        },
                        dexIds = parsedDexIds,
                    ),
                    execution = RestoreExecution(
                        includeConstructors = includeConstructors,
                        initializeClasses = initializeClasses,
                        maxRuntimeMs = resolvedRestoreRuntimeSec * 1000,
                        stallTimeoutMs = resolvedStallTimeoutSec * 1000,
                    ),
                    protection = RestoreProtection(
                        javaTermination = protectJavaTermination,
                        uncaughtException = protectUncaughtException,
                    ),
                )
            } else {
                null
            },
        )
    }

    val isBusy = state.isSavingConfig || state.isCleaningConfig || state.isStartingTask
    val isFormReady = state.isConfigLoaded &&
            (state.loadedConfig == null || appliedLoadVersion >= state.configLoadVersion)

    // 统计高级协议面板中已偏离默认值的参数项数
    val customizedAdvancedCount = remember(
        includeChildProcesses,
        targetProcessInput,
        state.packageName,
        skipIfCompleted,
        resolvedFirstScanDelaySec,
        earlyInMemoryCapture,
        resolvedEarlyCaptureMinSec,
        resolvedActiveIntervalSec,
        resolvedIdleIntervalSec,
        resolvedFinishIdleRounds,
        resolvedCookieAttempts,
        resolvedMaxDexRecords,
        selectedStage,
        resolvedStallTimeoutSec,
        parsedDexIds,
    ) {
        var count = 0
        if (includeChildProcesses) count++
        if (targetProcessInput.trim() != state.packageName) count++
        if (skipIfCompleted) count++
        if (resolvedFirstScanDelaySec != DEFAULT_FIRST_SCAN_DELAY_SEC) count++
        if (earlyInMemoryCapture && resolvedEarlyCaptureMinSec != DEFAULT_EARLY_CAPTURE_MIN_SEC) count++
        if (resolvedActiveIntervalSec != DEFAULT_ACTIVE_SCAN_INTERVAL_SEC) count++
        if (resolvedIdleIntervalSec != DEFAULT_IDLE_SCAN_INTERVAL_SEC) count++
        if (resolvedFinishIdleRounds != DEFAULT_FINISH_IDLE_ROUNDS) count++
        if (resolvedCookieAttempts != DEFAULT_COOKIE_MAX_ATTEMPTS) count++
        if (resolvedMaxDexRecords != DEFAULT_MAX_DEX_RECORDS) count++
        if (selectedStage == TaskConfig.STAGE_RESTORE) {
            if (resolvedStallTimeoutSec != DEFAULT_STALL_TIMEOUT_SEC) count++
            if (parsedDexIds.isNotEmpty()) count++
        }
        count
    }

    val resetAllToDefaults: () -> Unit = {
        focusManager.clearFocus()
        selectedStage = TaskConfig.STAGE_DISCOVER
        discoverRuntimeInput = DEFAULT_DISCOVER_RUNTIME_SEC.toString()
        restoreRuntimeInput = DEFAULT_RESTORE_RUNTIME_SEC.toString()
        targetProcessInput = state.packageName
        includeChildProcesses = false
        customTaskIdInput = "task_${System.currentTimeMillis()}"
        taskIdManuallyEdited = false
        skipIfCompleted = false
        earlyInMemoryCapture = true
        earlyCaptureMinInput = DEFAULT_EARLY_CAPTURE_MIN_SEC.toString()
        firstScanDelayInput = DEFAULT_FIRST_SCAN_DELAY_SEC.toString()
        activeScanIntervalInput = DEFAULT_ACTIVE_SCAN_INTERVAL_SEC.toString()
        idleScanIntervalInput = DEFAULT_IDLE_SCAN_INTERVAL_SEC.toString()
        finishIdleRoundsInput = DEFAULT_FINISH_IDLE_ROUNDS.toString()
        cookieMaxAttemptsInput = DEFAULT_COOKIE_MAX_ATTEMPTS.toString()
        maxDexRecordsInput = DEFAULT_MAX_DEX_RECORDS.toString()
        candidateMode = RestoreSelection.MODE_DECLARED_ALL
        selectedStubKinds = RestoreSelection.DEFAULT_STUB_KINDS
        dexIdsInput = ""
        includeConstructors = true
        initializeClasses = true
        stallTimeoutInput = DEFAULT_STALL_TIMEOUT_SEC.toString()
        protectJavaTermination = true
        protectUncaughtException = true
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        enabled = !isBusy,
                        onClick = { state.eventSink(TaskConfigUiEvent.Back) },
                    ) {
                        Icon(
                            imageVector = BmIcons.ArrowBack,
                            contentDescription = TaskConfigStrings.Back.asString(),
                        )
                    }
                },
                title = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = TaskConfigStrings.ConfigTitle.asString(),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = 5.dp.roundedShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = TaskConfigStrings.ConfigSubtitle.asString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                            if (state.loadedConfig != null) {
                                Text(
                                    text = TaskConfigStrings.ConfigLoadedBadge.asString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                },
                actions = {
                    FilledTonalButton(
                        enabled = !isBusy && isFormReady,
                        onClick = {
                            focusManager.clearFocus()
                            state.eventSink(TaskConfigUiEvent.SaveConfig(currentTaskConfig))
                        },
                        shape = 10.dp.roundedShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(36.dp),
                    ) {
                        if (state.isSavingConfig) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = TaskConfigStrings.SavingConfig.asString(),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        } else {
                            Icon(
                                imageVector = BmIcons.SaveAs,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = TaskConfigStrings.SaveConfig.asString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding(),
                ) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    )

                    Button(
                        enabled = !isBusy && isFormReady,
                        onClick = {
                            focusManager.clearFocus()
                            // 若当前回填了旧配置且用户未手动指定 task.id，在「保存并启动」时自动刷新 task.id 避免复用已完成的旧目录
                            val configToLaunch = if (
                                state.loadedConfig != null &&
                                !taskIdManuallyEdited &&
                                customTaskIdInput.trim() == state.loadedConfig.task.id
                            ) {
                                val freshTaskId = "task_${System.currentTimeMillis()}"
                                customTaskIdInput = freshTaskId
                                currentTaskConfig.copy(
                                    task = currentTaskConfig.task.copy(id = freshTaskId),
                                )
                            } else {
                                currentTaskConfig
                            }
                            state.eventSink(TaskConfigUiEvent.StartTask(configToLaunch))
                        },
                        shape = 12.dp.roundedShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(48.dp),
                    ) {
                        if (state.isStartingTask) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = TaskConfigStrings.StartingTask.asString(),
                                fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Icon(
                                imageVector = BmIcons.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = TaskConfigStrings.SaveAndStartTask.asString(),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            if (isFormReady) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .overScrollVertical(
                            scrollEasing = { x1, x2 ->
                                parabolaScrollEasing(
                                    currentOffset = x1,
                                    newOffset = x2,
                                    density = density.density,
                                )
                            },
                        )
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // 1. 顶部一体式「目标应用详情 + no-dexopt 实时免编译策略 + 重置/清除操作栏」卡片
                    TargetAppAndPolicyHeaderCard(
                        packageName = state.packageName,
                        app = state.app,
                        isAlreadyNoDexopt = state.isAlreadyNoDexopt,
                        hasLoadedConfig = state.loadedConfig != null,
                        isCleaningConfig = state.isCleaningConfig,
                        actionsEnabled = !isBusy,
                        onCopyContent = { pkg ->
                            scope.launch {
                                copyToClipboard(pkg, packageCopiedTemplate.replace("%s", pkg))
                            }
                        },
                        onToggleNoDexopt = { enabled ->
                            state.eventSink(TaskConfigUiEvent.ToggleNoDexopt(enabled))
                        },
                        onResetDefaults = resetAllToDefaults,
                        onCleanConfig = {
                            focusManager.clearFocus()
                            state.eventSink(TaskConfigUiEvent.CleanConfig)
                        },
                    )

                    // 2. 执行阶段与超时预算卡片（Discover 与 Restore 两个阶段的 max_runtime_ms 独立可控）
                    ConfigSectionCard(
                        title = TaskConfigStrings.ActiveStage.asString(),
                        icon = BmIcons.Memory,
                        protocolTag = "stages",
                    ) {
                        StageOptionCard(
                            title = TaskConfigStrings.StageDiscover.asString(),
                            description = TaskConfigStrings.StageDiscoverDesc.asString(),
                            icon = BmIcons.Memory,
                            protocolValue = TaskConfig.STAGE_DISCOVER,
                            selected = selectedStage == TaskConfig.STAGE_DISCOVER,
                            onClick = { selectedStage = TaskConfig.STAGE_DISCOVER },
                        )

                        StageOptionCard(
                            title = TaskConfigStrings.StageRestore.asString(),
                            description = TaskConfigStrings.StageRestoreDesc.asString(),
                            icon = BmIcons.Security,
                            protocolValue = TaskConfig.STAGE_RESTORE,
                            selected = selectedStage == TaskConfig.STAGE_RESTORE,
                            onClick = { selectedStage = TaskConfig.STAGE_RESTORE },
                        )

                        HorizontalDivider(
                            thickness = 0.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        )

                        // Discover 阶段独立超时预算 (discover.max_runtime_ms)
                        CompactNumberParameterRow(
                            label = TaskConfigStrings.DiscoverMaxRuntimeSec.asString(),
                            protocolKey = "discover.max_runtime_ms",
                            inputValue = discoverRuntimeInput,
                            defaultVal = DEFAULT_DISCOVER_RUNTIME_SEC,
                            unitSuffix = "s",
                            presets = listOf(60, 180, 260, 600),
                            onInputChange = { discoverRuntimeInput = it },
                        )

                        // Restore 阶段独立超时预算 (restore.execution.max_runtime_ms)
                        AnimatedVisibility(
                            visible = selectedStage == TaskConfig.STAGE_RESTORE,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                HorizontalDivider(
                                    thickness = 0.5.dp,
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                )
                                CompactNumberParameterRow(
                                    label = TaskConfigStrings.RestoreMaxRuntimeSec.asString(),
                                    protocolKey = "restore.execution.max_runtime_ms",
                                    inputValue = restoreRuntimeInput,
                                    defaultVal = DEFAULT_RESTORE_RUNTIME_SEC,
                                    unitSuffix = "s",
                                    presets = listOf(180, 300, 600, 1200),
                                    onInputChange = { restoreRuntimeInput = it },
                                )
                            }
                        }
                    }

                    // 3. Discover 核心策略卡片
                    ConfigSectionCard(
                        title = TaskConfigStrings.DiscoverCoreSection.asString(),
                        icon = BmIcons.Memory,
                        protocolTag = "discover",
                    ) {
                        DetailedSwitchRow(
                            title = TaskConfigStrings.DiscoverEarlyCapture.asString(),
                            description = TaskConfigStrings.DiscoverEarlyCaptureDesc.asString(),
                            protocolKey = "discover.early_in_memory_capture",
                            checked = earlyInMemoryCapture,
                            onCheckedChange = { earlyInMemoryCapture = it },
                        )
                    }

                    // 4. Restore 核心策略与运行时保护卡片（选中 Restore 时平滑展开）
                    AnimatedVisibility(
                        visible = selectedStage == TaskConfig.STAGE_RESTORE,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        ConfigSectionCard(
                            title = TaskConfigStrings.RestoreCoreSection.asString(),
                            icon = BmIcons.Security,
                            protocolTag = "restore",
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = TaskConfigStrings.RestoreCandidateMode.asString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                ProtocolKeyBadge(keyName = "restore.selection.candidate_mode")
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SelectableOptionPill(
                                    label = TaskConfigStrings.RestoreModeDeclaredAll.asString(),
                                    selected = candidateMode == RestoreSelection.MODE_DECLARED_ALL,
                                    onClick = { candidateMode = RestoreSelection.MODE_DECLARED_ALL },
                                )
                                SelectableOptionPill(
                                    label = TaskConfigStrings.RestoreModeStub.asString(),
                                    selected = candidateMode == RestoreSelection.MODE_STUB,
                                    onClick = { candidateMode = RestoreSelection.MODE_STUB },
                                )
                            }

                            Text(
                                text = if (candidateMode == RestoreSelection.MODE_DECLARED_ALL) {
                                    TaskConfigStrings.RestoreModeDeclaredAllDesc.asString()
                                } else {
                                    TaskConfigStrings.RestoreModeStubDesc.asString()
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            // 当选择 stub 模式时，允许细粒度多选 stubKinds（nop / goto / return）
                            AnimatedVisibility(
                                visible = candidateMode == RestoreSelection.MODE_STUB,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(top = 2.dp),
                                ) {
                                    Text(
                                        text = TaskConfigStrings.RestoreStubKinds.asString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        RestoreSelection.DEFAULT_STUB_KINDS.forEach { kind ->
                                            val isKindSelected = kind in selectedStubKinds
                                            SelectableOptionPill(
                                                label = kind,
                                                selected = isKindSelected,
                                                monospace = true,
                                                onClick = {
                                                    selectedStubKinds = if (isKindSelected) {
                                                        if (selectedStubKinds.size > 1) {
                                                            selectedStubKinds - kind
                                                        } else {
                                                            selectedStubKinds
                                                        }
                                                    } else {
                                                        selectedStubKinds + kind
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )

                            DetailedSwitchRow(
                                title = TaskConfigStrings.RestoreIncludeConstructors.asString(),
                                description = TaskConfigStrings.RestoreIncludeConstructorsDesc.asString(),
                                protocolKey = "restore.execution.include_constructors",
                                checked = includeConstructors,
                                onCheckedChange = { includeConstructors = it },
                            )

                            DetailedSwitchRow(
                                title = TaskConfigStrings.RestoreInitializeClasses.asString(),
                                description = TaskConfigStrings.RestoreInitializeClassesDesc.asString(),
                                protocolKey = "restore.execution.initialize_classes",
                                checked = initializeClasses,
                                onCheckedChange = { initializeClasses = it },
                            )

                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )

                            Text(
                                text = TaskConfigStrings.RestoreProtectionSection.asString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            DetailedSwitchRow(
                                title = TaskConfigStrings.RestoreProtectJavaTermination.asString(),
                                description = TaskConfigStrings.RestoreProtectJavaTerminationDesc.asString(),
                                protocolKey = "restore.protection.java_termination",
                                checked = protectJavaTermination,
                                onCheckedChange = { protectJavaTermination = it },
                            )

                            DetailedSwitchRow(
                                title = TaskConfigStrings.RestoreProtectUncaughtException.asString(),
                                description = TaskConfigStrings.RestoreProtectUncaughtExceptionDesc.asString(),
                                protocolKey = "restore.protection.uncaught_exception",
                                checked = protectUncaughtException,
                                onCheckedChange = { protectUncaughtException = it },
                            )
                        }
                    }

                    // 5. 可折叠「高级协议参数」面板（100% 覆盖剩余全部协议字段）
                    FullAdvancedOptionsCard(
                        expanded = advancedExpanded,
                        onToggleExpanded = { advancedExpanded = !advancedExpanded },
                        customizedCount = customizedAdvancedCount,
                        packageName = state.packageName,
                        selectedStage = selectedStage,
                        earlyInMemoryCapture = earlyInMemoryCapture,
                        targetProcessInput = targetProcessInput,
                        onTargetProcessChange = { targetProcessInput = it },
                        includeChildProcesses = includeChildProcesses,
                        onIncludeChildProcessesChange = { includeChildProcesses = it },
                        customTaskIdInput = customTaskIdInput,
                        onCustomTaskIdChange = {
                            customTaskIdInput = it
                            taskIdManuallyEdited = true
                        },
                        onGenerateNewTaskId = {
                            customTaskIdInput = "task_${System.currentTimeMillis()}"
                            taskIdManuallyEdited = true
                        },
                        skipIfCompleted = skipIfCompleted,
                        onSkipIfCompletedChange = { skipIfCompleted = it },
                        firstScanDelayInput = firstScanDelayInput,
                        onFirstScanDelayChange = { firstScanDelayInput = it },
                        earlyCaptureMinInput = earlyCaptureMinInput,
                        onEarlyCaptureMinChange = { earlyCaptureMinInput = it },
                        activeScanIntervalInput = activeScanIntervalInput,
                        onActiveScanIntervalChange = { activeScanIntervalInput = it },
                        idleScanIntervalInput = idleScanIntervalInput,
                        onIdleScanIntervalChange = { idleScanIntervalInput = it },
                        finishIdleRoundsInput = finishIdleRoundsInput,
                        onFinishIdleRoundsChange = { finishIdleRoundsInput = it },
                        cookieMaxAttemptsInput = cookieMaxAttemptsInput,
                        onCookieMaxAttemptsChange = { cookieMaxAttemptsInput = it },
                        maxDexRecordsInput = maxDexRecordsInput,
                        onMaxDexRecordsChange = { maxDexRecordsInput = it },
                        stallTimeoutInput = stallTimeoutInput,
                        onStallTimeoutChange = { stallTimeoutInput = it },
                        dexIdsInput = dexIdsInput,
                        onDexIdsChange = { dexIdsInput = it },
                    )

                    // 6. 可折叠「协议 JSON 实时预览 (task.json)」面板（仅展开或复制时按需序列化）
                    val formattedJson = remember(currentTaskConfig, jsonPreviewExpanded) {
                        if (jsonPreviewExpanded) {
                            PrettyTaskJson.encodeToString(TaskConfig.serializer(), currentTaskConfig)
                        } else {
                            ""
                        }
                    }
                    ProtocolJsonPreviewCard(
                        expanded = jsonPreviewExpanded,
                        onToggleExpanded = { jsonPreviewExpanded = !jsonPreviewExpanded },
                        jsonText = formattedJson,
                        onCopyJson = {
                            scope.launch {
                                val jsonToCopy = formattedJson.ifEmpty {
                                    PrettyTaskJson.encodeToString(TaskConfig.serializer(), currentTaskConfig)
                                }
                                copyToClipboard(jsonToCopy, jsonCopiedMessage)
                            }
                        },
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // 统一使用项目自有的 Sonner 风格 UiMessageToaster
            UiMessageToaster(
                messages = state.messages,
                darkTheme = isSystemInDarkTheme(),
                onRemoveMessage = { id ->
                    state.eventSink(TaskConfigUiEvent.RemoveMessage(id))
                },
            )
        }
    }
}

@Composable
private fun FullAdvancedOptionsCard(
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    customizedCount: Int,
    packageName: String,
    selectedStage: String,
    earlyInMemoryCapture: Boolean,
    targetProcessInput: String,
    onTargetProcessChange: (String) -> Unit,
    includeChildProcesses: Boolean,
    onIncludeChildProcessesChange: (Boolean) -> Unit,
    customTaskIdInput: String,
    onCustomTaskIdChange: (String) -> Unit,
    onGenerateNewTaskId: () -> Unit,
    skipIfCompleted: Boolean,
    onSkipIfCompletedChange: (Boolean) -> Unit,
    firstScanDelayInput: String,
    onFirstScanDelayChange: (String) -> Unit,
    earlyCaptureMinInput: String,
    onEarlyCaptureMinChange: (String) -> Unit,
    activeScanIntervalInput: String,
    onActiveScanIntervalChange: (String) -> Unit,
    idleScanIntervalInput: String,
    onIdleScanIntervalChange: (String) -> Unit,
    finishIdleRoundsInput: String,
    onFinishIdleRoundsChange: (String) -> Unit,
    cookieMaxAttemptsInput: String,
    onCookieMaxAttemptsChange: (String) -> Unit,
    maxDexRecordsInput: String,
    onMaxDexRecordsChange: (String) -> Unit,
    stallTimeoutInput: String,
    onStallTimeoutChange: (String) -> Unit,
    dexIdsInput: String,
    onDexIdsChange: (String) -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val arrowRotation by animateFloatAsState(
        targetValue = if (expanded) 0f else 180f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "AdvancedArrowRotation",
    )

    Surface(
        shape = 16.dp.roundedShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 0.8.dp,
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(16.dp.roundedShape)
                    .clickable(onClick = onToggleExpanded)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = BmIcons.Settings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = TaskConfigStrings.AdvancedOptions.asString(),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (customizedCount > 0) {
                                Surface(
                                    shape = 6.dp.roundedShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = TaskConfigStrings.CustomizedCountBadge.asString(customizedCount),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = TaskConfigStrings.AdvancedOptionsDesc.asString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    imageVector = BmIcons.KeyboardArrowUp,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            rotationZ = arrowRotation
                        },
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    // 分组一：进程目标与任务标识 (target & task)
                    Text(
                        text = TaskConfigStrings.AdvancedTargetAndTaskSection.asString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    DetailedSwitchRow(
                        title = TaskConfigStrings.TargetIncludeChildProcesses.asString(),
                        description = TaskConfigStrings.TargetIncludeChildProcessesDesc.asString(),
                        protocolKey = "target.include_child_processes",
                        checked = includeChildProcesses,
                        onCheckedChange = onIncludeChildProcessesChange,
                    )

                    // target.process 限定进程名输入 + 快捷切换胶囊
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text(
                                    text = TaskConfigStrings.TargetProcessName.asString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                ProtocolKeyBadge(keyName = "target.process")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SelectableOptionPill(
                                    label = TaskConfigStrings.TargetProcessMain.asString(),
                                    selected = targetProcessInput.trim() == packageName,
                                    onClick = {
                                        focusManager.clearFocus()
                                        onTargetProcessChange(packageName)
                                    },
                                )
                                SelectableOptionPill(
                                    label = TaskConfigStrings.TargetProcessAny.asString(),
                                    selected = targetProcessInput.isBlank(),
                                    onClick = {
                                        focusManager.clearFocus()
                                        onTargetProcessChange("")
                                    },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = targetProcessInput,
                            onValueChange = onTargetProcessChange,
                            placeholder = { Text(TaskConfigStrings.TargetProcessPlaceholder.asString()) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            shape = 10.dp.roundedShape,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // task.id 与 task.skip_if_completed
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = TaskConfigStrings.TaskIdLabel.asString(),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        OutlinedTextField(
                            value = customTaskIdInput,
                            onValueChange = onCustomTaskIdChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        focusManager.clearFocus()
                                        onGenerateNewTaskId()
                                    },
                                ) {
                                    Icon(
                                        imageVector = BmIcons.Refresh,
                                        contentDescription = TaskConfigStrings.GenerateNewTaskId.asString(),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            },
                            shape = 10.dp.roundedShape,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    DetailedSwitchRow(
                        title = TaskConfigStrings.TaskSkipIfCompleted.asString(),
                        description = TaskConfigStrings.TaskSkipIfCompletedDesc.asString(),
                        protocolKey = "task.skip_if_completed",
                        checked = skipIfCompleted,
                        onCheckedChange = onSkipIfCompletedChange,
                    )

                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    )

                    // 分组二：Discover 扫描时序与容量（独立覆盖全部 7 项扫描与容量参数）
                    Text(
                        text = TaskConfigStrings.DiscoverTimingSection.asString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    CompactNumberParameterRow(
                        label = TaskConfigStrings.DiscoverFirstScanDelaySec.asString(),
                        protocolKey = "discover.first_scan_delay_ms",
                        inputValue = firstScanDelayInput,
                        defaultVal = DEFAULT_FIRST_SCAN_DELAY_SEC,
                        unitSuffix = "s",
                        presets = listOf(5, 10, 15, 30),
                        onInputChange = onFirstScanDelayChange,
                    )

                    AnimatedVisibility(
                        visible = earlyInMemoryCapture,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        CompactNumberParameterRow(
                            label = TaskConfigStrings.DiscoverEarlyCaptureMinSec.asString(),
                            protocolKey = "discover.early_in_memory_capture_min_ms",
                            inputValue = earlyCaptureMinInput,
                            defaultVal = DEFAULT_EARLY_CAPTURE_MIN_SEC,
                            unitSuffix = "s",
                            presets = listOf(5, 10, 15, 30),
                            onInputChange = onEarlyCaptureMinChange,
                        )
                    }

                    CompactNumberParameterRow(
                        label = TaskConfigStrings.DiscoverActiveScanIntervalSec.asString(),
                        protocolKey = "discover.active_scan_interval_ms",
                        inputValue = activeScanIntervalInput,
                        defaultVal = DEFAULT_ACTIVE_SCAN_INTERVAL_SEC,
                        unitSuffix = "s",
                        presets = listOf(1, 3, 5, 10),
                        onInputChange = onActiveScanIntervalChange,
                    )

                    CompactNumberParameterRow(
                        label = TaskConfigStrings.DiscoverIdleScanIntervalSec.asString(),
                        protocolKey = "discover.idle_scan_interval_ms",
                        inputValue = idleScanIntervalInput,
                        defaultVal = DEFAULT_IDLE_SCAN_INTERVAL_SEC,
                        unitSuffix = "s",
                        presets = listOf(1, 3, 5, 10),
                        onInputChange = onIdleScanIntervalChange,
                    )

                    CompactNumberParameterRow(
                        label = TaskConfigStrings.DiscoverFinishIdleRounds.asString(),
                        protocolKey = "discover.finish_idle_rounds",
                        inputValue = finishIdleRoundsInput,
                        defaultVal = DEFAULT_FINISH_IDLE_ROUNDS,
                        unitSuffix = "",
                        presets = listOf(1, 2, 3, 5),
                        onInputChange = onFinishIdleRoundsChange,
                    )

                    CompactNumberParameterRow(
                        label = TaskConfigStrings.DiscoverCookieMaxAttempts.asString(),
                        protocolKey = "discover.cookie_max_attempts",
                        inputValue = cookieMaxAttemptsInput,
                        defaultVal = DEFAULT_COOKIE_MAX_ATTEMPTS,
                        unitSuffix = "",
                        presets = listOf(1, 2, 3, 5),
                        onInputChange = onCookieMaxAttemptsChange,
                    )

                    CompactNumberParameterRow(
                        label = TaskConfigStrings.DiscoverMaxDexRecords.asString(),
                        protocolKey = "discover.max_dex_records",
                        inputValue = maxDexRecordsInput,
                        defaultVal = DEFAULT_MAX_DEX_RECORDS,
                        unitSuffix = "",
                        presets = listOf(64, 128, 256, 512),
                        onInputChange = onMaxDexRecordsChange,
                    )

                    // 分组三：Restore 看门狗与目标 DEX 过滤 (stall_timeout_ms & dex_ids)
                    AnimatedVisibility(
                        visible = selectedStage == TaskConfig.STAGE_RESTORE,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            )

                            Text(
                                text = TaskConfigStrings.RestoreAdvancedSection.asString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )

                            val stallDisabledLabel = TaskConfigStrings.RestoreStallDisabled.asString()
                            CompactNumberParameterRow(
                                label = TaskConfigStrings.RestoreStallTimeoutSec.asString(),
                                protocolKey = "restore.execution.stall_timeout_ms",
                                inputValue = stallTimeoutInput,
                                defaultVal = DEFAULT_STALL_TIMEOUT_SEC,
                                unitSuffix = "s",
                                presets = listOf(0, 15, 30, 60),
                                onInputChange = onStallTimeoutChange,
                                presetLabelFormatter = { preset ->
                                    if (preset == 0) stallDisabledLabel else "${preset}s"
                                },
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = TaskConfigStrings.RestoreDexIdsLabel.asString(),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                                ProtocolKeyBadge(keyName = "restore.selection.dex_ids")
                                OutlinedTextField(
                                    value = dexIdsInput,
                                    onValueChange = onDexIdsChange,
                                    placeholder = { Text(TaskConfigStrings.RestoreDexIdsPlaceholder.asString()) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                                    shape = 10.dp.roundedShape,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Text(
                                    text = TaskConfigStrings.RestoreDexIdsDesc.asString(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@MultiThemePreviews
@Composable
private fun TaskConfigUiPreview() {
    DexforgePreviewTheme {
        TaskConfigUi(
            state = TaskConfigUiState(
                packageName = AppInfo.PREVIEW.packageName,
                app = AppInfo.PREVIEW,
                isConfigLoaded = true,
                isAlreadyNoDexopt = true,
                eventSink = {},
            ),
        )
    }
}
