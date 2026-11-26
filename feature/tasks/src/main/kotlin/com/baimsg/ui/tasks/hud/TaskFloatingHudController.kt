package com.baimsg.ui.tasks.hud

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.baimsg.common.ktx.log.logE
import com.baimsg.common.ktx.log.logI
import com.baimsg.data.environment.EnvironmentRepository
import com.baimsg.data.task.DexforgePaths
import com.baimsg.data.task.TaskCoordinator
import com.baimsg.data.task.TaskExecutionSnapshot
import com.baimsg.data.task.TaskObserver
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 全局脱壳任务悬浮监控小窗控制器（Task Floating HUD Controller）。
 *
 * ## 核心职责
 * 1. **Root 静默开启悬浮窗权限**：当检测到尚未授予 `SYSTEM_ALERT_WINDOW` 权限时，
 *    自动调用 [TaskCoordinator.ensureOverlayPermission] 执行 `appops set <pkg> SYSTEM_ALERT_WINDOW allow` 静默授权；
 * 2. **跨应用顶层 HUD 挂载**：通过系统 [WindowManager] 创建 `TYPE_APPLICATION_OVERLAY` 类型的 [ComposeView] 悬浮窗，
 *    在目标脱壳应用被拉起到前台时实时悬浮展示阶段、DEX 发现数与指令还原进度；
 * 3. **两态交互与直接控制**：支持迷你胶囊态与展开控制面板态平滑切换、手指任意位置拖拽，
 *    并可在悬浮窗内直接停止任务、断点续跑、导出产物或一键跳回 DexForge 主界面。
 */
@Inject
@SingleIn(AppScope::class)
public class TaskFloatingHudController(
    private val application: Application,
    private val coordinator: TaskCoordinator,
    private val observer: TaskObserver,
    private val environmentRepository: EnvironmentRepository,
) {
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val windowManager: WindowManager by lazy {
        application.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    private var overlayView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var observeJob: Job? = null

    private val _isShowing = MutableStateFlow(false)
    public val isShowing: StateFlow<Boolean> = _isShowing.asStateFlow()

    private val _packageName = MutableStateFlow("")
    private val _packageLabel = MutableStateFlow("")
    private val _taskId = MutableStateFlow("")
    private val _taskDir = MutableStateFlow("")
    private val _snapshot = MutableStateFlow<TaskExecutionSnapshot?>(null)
    private val _expanded = MutableStateFlow(false)
    private val _isStopping = MutableStateFlow(false)
    private val _isResuming = MutableStateFlow(false)
    private val _isExporting = MutableStateFlow(false)
    private val _isStoppedByUser = MutableStateFlow(false)
    private val _statusHint = MutableStateFlow<String?>(null)

    /**
     * 启动或更新全局悬浮监控小窗。
     *
     * @param packageName 目标应用包名
     * @param packageLabel 目标应用展示名
     * @param taskId 任务唯一标识
     * @param taskDir 任务输出目录
     * @param startExpanded 是否默认以展开控制面板态展示（默认 false 以迷你胶囊态启动，不遮挡目标应用）
     */
    public fun show(
        packageName: String,
        packageLabel: String,
        taskId: String,
        taskDir: String,
        startExpanded: Boolean = false,
    ) {
        mainScope.launch {
            if (!ensureCanDrawOverlays()) {
                logE("TaskFloatingHudController: Overlay permission not available")
                return@launch
            }

            val isNewTask = _taskId.value != taskId || _packageName.value != packageName
            _packageName.value = packageName
            _packageLabel.value = packageLabel.ifBlank { packageName }
            _taskId.value = taskId
            _taskDir.value = taskDir
            if (isNewTask) {
                _snapshot.value = null
                _isStoppedByUser.value = false
                _statusHint.value = null
                _expanded.value = startExpanded
            }

            attachWindowIfNeeded()
            startObservingTask(taskDir = taskDir, packageName = packageName)
        }
    }

    /**
     * 关闭并移除全局悬浮监控小窗。
     */
    public fun dismiss() {
        mainScope.launch {
            observeJob?.cancel()
            observeJob = null

            overlayView?.let { view ->
                runCatching { windowManager.removeViewImmediate(view) }
            }
            overlayView = null
            layoutParams = null

            lifecycleOwner?.destroy()
            lifecycleOwner = null
            _isShowing.value = false
        }
    }

    private suspend fun ensureCanDrawOverlays(): Boolean {
        if (Settings.canDrawOverlays(application)) {
            return true
        }
        coordinator.ensureOverlayPermission(application.packageName)
        return Settings.canDrawOverlays(application)
    }

    private fun startObservingTask(
        taskDir: String,
        packageName: String,
    ) {
        observeJob?.cancel()
        observeJob = mainScope.launch {
            observer.observe(
                taskDir = taskDir,
                targetPackage = packageName,
            ).collect { latest ->
                _snapshot.value = latest
            }
        }
    }

    private fun attachWindowIfNeeded() {
        if (overlayView != null) {
            _isShowing.value = true
            return
        }

        val density = application.resources.displayMetrics.density
        val screenWidth = application.resources.displayMetrics.widthPixels

        val windowType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenWidth - (230 * density).roundToInt()).coerceAtLeast((12 * density).roundToInt())
            y = (68 * density).roundToInt()
        }

        val owner = OverlayLifecycleOwner().apply { createAndResume() }
        val composeView = ComposeView(application).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                val pkg by _packageName.collectAsState()
                val label by _packageLabel.collectAsState()
                val taskId by _taskId.collectAsState()
                val snapshot by _snapshot.collectAsState()
                val expanded by _expanded.collectAsState()
                val isStopping by _isStopping.collectAsState()
                val isResuming by _isResuming.collectAsState()
                val isExporting by _isExporting.collectAsState()
                val isStoppedByUser by _isStoppedByUser.collectAsState()
                val statusHint by _statusHint.collectAsState()

                TaskFloatingHudUi(
                    packageName = pkg,
                    packageLabel = label,
                    taskId = taskId,
                    snapshot = snapshot,
                    expanded = expanded,
                    isStopping = isStopping,
                    isResuming = isResuming,
                    isExporting = isExporting,
                    isStoppedByUser = isStoppedByUser,
                    statusHint = statusHint,
                    onToggleExpanded = {
                        _expanded.value = !_expanded.value
                    },
                    onDrag = { dx, dy ->
                        updatePosition(dx, dy)
                    },
                    onStopTask = {
                        handleStopTask()
                    },
                    onResumeTask = {
                        handleResumeTask()
                    },
                    onExportArtifacts = {
                        handleExportArtifacts()
                    },
                    onReturnToApp = {
                        bringHostAppToFront()
                    },
                    onDismiss = {
                        dismiss()
                    },
                )
            }
        }

        runCatching {
            windowManager.addView(composeView, params)
            overlayView = composeView
            layoutParams = params
            lifecycleOwner = owner
            _isShowing.value = true
            logI("TaskFloatingHudController: Floating HUD attached for ${_packageName.value}")
        }.onFailure { err ->
            owner.destroy()
            logE("TaskFloatingHudController: Failed to attach floating HUD", err)
        }
    }

    private fun updatePosition(dx: Float, dy: Float) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val metrics = application.resources.displayMetrics
        val maxX = (metrics.widthPixels - view.width.coerceAtLeast(120)).coerceAtLeast(0)
        val maxY = (metrics.heightPixels - view.height.coerceAtLeast(60)).coerceAtLeast(0)

        params.x = (params.x + dx.roundToInt()).coerceIn(0, maxX)
        params.y = (params.y + dy.roundToInt()).coerceIn(0, maxY)
        runCatching {
            windowManager.updateViewLayout(view, params)
        }
    }

    private fun handleStopTask() {
        val pkg = _packageName.value
        if (pkg.isBlank() || _isStopping.value) return
        _isStopping.value = true
        mainScope.launch {
            try {
                coordinator.stopTask(pkg)
                    .onSuccess {
                        _isStoppedByUser.value = true
                        _statusHint.value = "已停止进程并清理沙箱配置"
                        launch { runCatching { environmentRepository.refreshRuntimeStats() } }
                    }
                    .onFailure { err ->
                        _statusHint.value = "停止失败: ${err.message ?: err.javaClass.simpleName}"
                    }
            } finally {
                _isStopping.value = false
            }
        }
    }

    private fun handleResumeTask() {
        val pkg = _packageName.value
        val dir = _taskDir.value
        if (pkg.isBlank() || _isResuming.value) return
        _isResuming.value = true
        mainScope.launch {
            try {
                coordinator.resumeTask(pkg)
                    .onSuccess {
                        _isStoppedByUser.value = false
                        _statusHint.value = "已重新拉起目标进程继续执行"
                        startObservingTask(taskDir = dir, packageName = pkg)
                    }
                    .onFailure { err ->
                        _statusHint.value = "拉起失败: ${err.message ?: err.javaClass.simpleName}"
                    }
            } finally {
                _isResuming.value = false
            }
        }
    }

    private fun handleExportArtifacts() {
        val taskId = _taskId.value
        val dir = _taskDir.value
        if (taskId.isBlank() || dir.isBlank() || _isExporting.value) return
        _isExporting.value = true
        mainScope.launch {
            try {
                val targetDir = DexforgePaths.exportDir(taskId)
                coordinator.exportArtifacts(
                    taskDir = dir,
                    destinationDir = targetDir,
                ).onSuccess { files ->
                    _statusHint.value = if (files.isNotEmpty()) {
                        "✓ 已导出 ${files.size} 个 DEX 至 Download/Dexforge/$taskId"
                    } else {
                        "暂未发现可导出的 DEX 产物"
                    }
                }.onFailure { err ->
                    _statusHint.value = "导出失败: ${err.message ?: err.javaClass.simpleName}"
                }
            } finally {
                _isExporting.value = false
            }
        }
    }

    private fun bringHostAppToFront() {
        runCatching {
            val launchIntent = application.packageManager
                .getLaunchIntentForPackage(application.packageName)
                ?.apply {
                    addFlags(
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                            Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
                    )
                }
            if (launchIntent != null) {
                application.startActivity(launchIntent)
            }
        }
    }
}

/**
 * 为挂载在 [WindowManager] 上的 [ComposeView] 提供完整的 Lifecycle / ViewModelStore / SavedStateRegistry 宿主。
 */
private class OverlayLifecycleOwner :
    SavedStateRegistryOwner,
    ViewModelStoreOwner {

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle
        field = LifecycleRegistry(this)

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override val viewModelStore: ViewModelStore
        get() = store

    fun createAndResume() {
        savedStateRegistryController.performRestore(null)
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun destroy() {
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycle.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}
