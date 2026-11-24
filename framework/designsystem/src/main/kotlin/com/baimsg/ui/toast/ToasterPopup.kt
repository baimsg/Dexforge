package com.baimsg.ui.toast

import android.annotation.SuppressLint
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.view.inspector.WindowInspector
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.MutableRect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInteropFilter
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import java.lang.reflect.Field

/**
 * Create by Baimsg on 2024/11/5
 *
 * Toast 悬浮弹出层容器（Toaster Popup）。
 *
 * ## 核心机制说明
 * 1. **为何使用 Compose 原生 [Popup] + `.fillMaxSize()` 全屏画布**：
 *    - Compose 的 [Popup] 创建的是 `WindowManager.LayoutParams.TYPE_APPLICATION_PANEL` (1000) 依附型子面板窗口，
 *      Android 系统的 `DisplayPolicy` 不会将其作为系统栏（状态栏/手势导航栏）的背景控制窗口，因此**不会破坏沉浸式状态栏与手势栏颜色**。
 *    - 若 [Popup] 大小随内部 Toast 数量增减或进出场动画动态改变，底层 `WindowManager.updateViewLayout()` 会触发窗口位置跳变，
 *      且下拉关闭手势（`dragY`）或卡片阴影超出窗口边界时会被截断。因此内部使用 `.fillMaxSize()` 构建固定全屏画布，
 *      所有位移动画、堆叠缩放与拖拽手势均在画布内完成。
 *
 * 2. **为何动态探测最顶层宿主窗口（[findTopmostHostWindowView]）并覆盖 [LocalView]**：
 *    - [Popup] 子窗口的 Z 轴层级受限于其绑定的宿主 `LocalView.current.applicationWindowToken`。
 *    - 当界面打开 `ModalBottomSheet` 或 `AlertDialog`（独立的 `TYPE_APPLICATION` Dialog 顶层窗口）时，
 *      若 `UiMessageToaster` 声明在主界面（Activity 作用域），默认的 `LocalView.current` 是 Activity 的根视图，
 *      创建出的 [Popup] 层级低于 Dialog 窗口，会被 `ModalBottomSheet` 及其黑色遮罩（Scrim）挡住。
 *    - 通过查询当前进程内 Z-Order 最顶层的应用级窗口根视图（`DecorView`）并通过 `CompositionLocalProvider(LocalView provides currentHostView)`
 *      注入给 [Popup]，使 [Popup] 始终挂载在当前最顶层活跃窗口（如正在展示的 `ModalBottomSheet`）之上。
 *
 * 3. **背景触摸事件穿透与卸载期重入崩溃防护**：
 *    - 由于画布为 `.fillMaxSize()`，通过 [pointerInteropFilter] 判断触摸点是否落在 Toast 实际内容矩形（`contentBounds`）内：
 *      - 落在 `contentBounds` 内的 `ACTION_DOWN` 由 Toast 自身消费（支持拖拽关闭与按钮点击）；
 *      - 落在 `contentBounds` 外的触摸事件，经过屏幕坐标换算后调用 `currentHostView.dispatchTouchEvent(it)` 透传给下层宿主窗口。
 *    - **关键防崩保护**：当 `ModalBottomSheet` 关闭、`hostView` 切换导致旧 [Popup] 在 `CompositionImpl.applyChangesInLocked` 期间卸载时，
 *      Compose 的 `LayoutNode.detach` 会触发 `PointerInteropFilter.onCancel()`，通过 `emptyCancelMotionEventScope(nowMillis)`
 *      合成一个 `downTime == eventTime` 的 `ACTION_CANCEL` 事件。此时主组合树正处于锁定状态，必须直接拦截丢弃，
 *      严禁同步转发给 `dispatchTouchEvent`，否则会触发宿主 `AndroidComposeView` 重入 `measureAndLayout` / `subcompose` 导致 `ComposeRuntimeError`。
 *
 * @param alignment Toast 在屏幕内的对齐位置（如 [Alignment.BottomCenter]）
 * @param modifier 外部修饰符
 * @param offset 相对于对齐基准位置的像素偏移量
 * @param content Toast 列表渲染内容
 */
@OptIn(ExperimentalComposeUiApi::class)
@SuppressLint("ClickableViewAccessibility")
@Composable
internal fun ToasterPopup(
    alignment: Alignment,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset.Zero,
    content: @Composable () -> Unit,
) {
    // 默认回退宿主视图（即声明 UiMessageToaster 所在的窗口视图，通常为 Activity 的 ComposeView）
    val fallbackView = LocalView.current

    // 当前进程中处于 Z-Order 最顶层的应用级窗口根视图（若有 ModalBottomSheet / Dialog 打开，则指向该弹窗的 DecorView）
    var hostView by remember(fallbackView) {
        mutableStateOf(findTopmostHostWindowView(fallbackView))
    }

    // 监听窗口焦点变化与当前顶层弹窗视图的挂载/卸载事件：
    // - 当新打开 ModalBottomSheet 时，窗口焦点变化触发重新探测，hostView 切换至弹窗 DecorView；
    // - 当关闭 ModalBottomSheet 时，弹窗视图脱离窗口或焦点交还 Activity，hostView 自动切回 Activity 视图。
    DisposableEffect(fallbackView, hostView) {
        val focusListener = ViewTreeObserver.OnWindowFocusChangeListener {
            hostView = findTopmostHostWindowView(fallbackView)
        }
        val attachListener = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                hostView = findTopmostHostWindowView(fallbackView)
            }

            override fun onViewDetachedFromWindow(v: View) {
                hostView = findTopmostHostWindowView(fallbackView)
            }
        }

        fallbackView.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
        if (hostView !== fallbackView) {
            hostView.viewTreeObserver.addOnWindowFocusChangeListener(focusListener)
            hostView.addOnAttachStateChangeListener(attachListener)
        }

        onDispose {
            if (fallbackView.viewTreeObserver.isAlive) {
                fallbackView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
            }
            if (hostView !== fallbackView) {
                if (hostView.viewTreeObserver.isAlive) {
                    hostView.viewTreeObserver.removeOnWindowFocusChangeListener(focusListener)
                }
                hostView.removeOnAttachStateChangeListener(attachListener)
            }
        }
    }

    // 固定当前组合批次的宿主视图快照，避免旧 Popup 在卸载回调中读取到已突变的新 hostView
    val currentHostView = hostView
    key(currentHostView) {
        // 将 LocalView 替换为最顶层宿主窗口视图，使 Popup 绑定到最顶层窗口的 applicationWindowToken
        CompositionLocalProvider(LocalView provides currentHostView) {
            Popup(alignment = alignment) {
                // Popup 内部自身的 PopupLayout 视图实例
                val innerView = LocalView.current

                // 记录 Toast 实际卡片内容在 Popup 内的矩形边界（仅在非 Composable 手势回调中读写，使用 MutableRect 避免 Snapshot 状态开销）
                val contentBounds = remember { MutableRect(0f, 0f, 0f, 0f) }
                // 复用屏幕坐标缓存数组，避免在 120Hz 触摸滑动热路径中每帧重复分配 IntArray(2)
                val outerLocation = remember { IntArray(2) }
                val innerLocation = remember { IntArray(2) }

                Box(
                    modifier = modifier
                        // 保持 Popup 为全屏固定尺寸画布，防止 Toast 数量变化或进出场动画期间因窗口尺寸改变引起布局跳变
                        .fillMaxSize()
                        .pointerInteropFilter {
                            // 【防重入崩溃守卫】
                            // 1. hostView !== currentHostView：说明顶层宿主窗口已发生切换，当前属于正在被卸载的旧 Popup；
                            // 2. !innerView.isAttachedToWindow || !currentHostView.isAttachedToWindow：视图已脱离窗口；
                            // 3. it.action == ACTION_CANCEL && it.downTime == it.eventTime：
                            //    此为 Compose 在 LayoutNode.detach -> PointerInteropFilter.onCancel() 时通过
                            //    emptyCancelMotionEventScope(nowMillis) 合成的卸载取消事件。
                            // 上述任一情况均处于或可能处于 CompositionImpl.applyChangesInLocked 锁定阶段，
                            // 必须立即返回 false 终止转发，防止同步调用 dispatchTouchEvent 引起主组合树重入崩溃。
                            if (
                                hostView !== currentHostView ||
                                !innerView.isAttachedToWindow ||
                                !currentHostView.isAttachedToWindow ||
                                (it.action == MotionEvent.ACTION_CANCEL && it.downTime == it.eventTime)
                            ) {
                                return@pointerInteropFilter false
                            }

                            // 若手指按下的位置在 Toast 卡片区域内，交由 Toast 内部的 Compose 手势（如滑动关闭、点击按钮）处理
                            val isTouchOnContent = contentBounds.contains(Offset(it.x, it.y))
                            if (isTouchOnContent && it.action == MotionEvent.ACTION_DOWN) {
                                return@pointerInteropFilter false
                            }

                            // 若触摸点在 Toast 外部空白区域，计算 Popup 视图与宿主窗口在屏幕上的坐标差，
                            // 将触摸事件坐标转换到宿主窗口坐标系后，透传给宿主窗口（如底下的 ModalBottomSheet 或 Activity）
                            currentHostView.getLocationOnScreen(outerLocation)
                            innerView.getLocationOnScreen(innerLocation)
                            val offsetX = innerLocation[0] - outerLocation[0]
                            val offsetY = innerLocation[1] - outerLocation[1]

                            it.offsetLocation(offsetX.toFloat(), offsetY.toFloat())

                            // 将外部触摸事件派发给后台宿主窗口
                            currentHostView.dispatchTouchEvent(it)
                        }
                        .offset { offset },
                    contentAlignment = alignment,
                ) {
                    Box(
                        modifier = Modifier.onGloballyPositioned { coordinates ->
                            // 实时原地更新 Toast 实际渲染内容在 Popup 根节点中的坐标与尺寸范围（零对象分配）
                            val pos = coordinates.positionInRoot()
                            val size = coordinates.size
                            contentBounds.set(
                                left = pos.x,
                                top = pos.y,
                                right = pos.x + size.width,
                                bottom = pos.y + size.height,
                            )
                        },
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * 查找当前进程中处于 Z-Order 最顶层的应用级宿主窗口根视图（Activity 或 Dialog / ModalBottomSheet 的 `DecorView`）。
 *
 * - Android 10 (API 29) 及以上优先使用官方公开的 [WindowInspector.getGlobalWindowViews] 获取按 Z-Order 排序的全局窗口视图列表；
 * - 仅筛选已挂载、可见且窗口类型处于 [WindowManager.LayoutParams.FIRST_APPLICATION_WINDOW] (`1`) 到
 *   [WindowManager.LayoutParams.LAST_APPLICATION_WINDOW] (`99`) 之间的顶层应用/对话框窗口，
 *   自动排除 `TYPE_APPLICATION_PANEL` (`1000+`) 等 [Popup] 子面板窗口自身。
 */
private fun findTopmostHostWindowView(fallbackView: View): View {
    val windowViews: List<View> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching { WindowInspector.getGlobalWindowViews() }.getOrDefault(emptyList())
    } else {
        WindowManagerGlobalReflection.getViews()
    }

    val topHostView = windowViews.lastOrNull { view ->
        if (!view.isAttachedToWindow || view.visibility != View.VISIBLE) {
            return@lastOrNull false
        }
        if (view.applicationWindowToken == null) {
            return@lastOrNull false
        }
        val lp = view.layoutParams as? WindowManager.LayoutParams ?: return@lastOrNull false
        lp.type in WindowManager.LayoutParams.FIRST_APPLICATION_WINDOW..WindowManager.LayoutParams.LAST_APPLICATION_WINDOW
    } ?: fallbackView

    if (topHostView !== fallbackView) {
        ensureViewTreeOwners(target = topHostView, fallback = fallbackView)
    }
    return topHostView
}

/**
 * 确保目标宿主窗口根视图挂载了 Compose [Popup] 所需的 Lifecycle / ViewModelStore / SavedStateRegistry Owner。
 *
 * 标准 `ComponentDialog`（如 `ModalBottomSheetDialog`）默认已挂载；若遇到自定义原生 `Dialog` 未设置时，从 `fallback` 视图兜底继承。
 */
private fun ensureViewTreeOwners(target: View, fallback: View) {
    if (target.findViewTreeLifecycleOwner() == null) {
        target.setViewTreeLifecycleOwner(fallback.findViewTreeLifecycleOwner())
    }
    if (target.findViewTreeViewModelStoreOwner() == null) {
        target.setViewTreeViewModelStoreOwner(fallback.findViewTreeViewModelStoreOwner())
    }
    if (target.findViewTreeSavedStateRegistryOwner() == null) {
        target.setViewTreeSavedStateRegistryOwner(fallback.findViewTreeSavedStateRegistryOwner())
    }
}

/**
 * Android 9 (API 28) 下惰性缓存 `WindowManagerGlobal` 反射句柄的兼容兜底实现。
 */
@SuppressLint("PrivateApi", "DiscouragedPrivateApi")
private object WindowManagerGlobalReflection {
    private val instance: Any? by lazy(LazyThreadSafetyMode.NONE) {
        runCatching {
            Class.forName("android.view.WindowManagerGlobal")
                .getMethod("getInstance")
                .invoke(null)
        }.getOrNull()
    }

    private val viewsField: Field? by lazy(LazyThreadSafetyMode.NONE) {
        runCatching {
            Class.forName("android.view.WindowManagerGlobal")
                .getDeclaredField("mViews")
                .apply { isAccessible = true }
        }.getOrNull()
    }

    fun getViews(): List<View> = runCatching {
        val wmg = instance ?: return emptyList()
        val field = viewsField ?: return emptyList()
        @Suppress("UNCHECKED_CAST")
        (field.get(wmg) as? List<View>).orEmpty()
    }.getOrDefault(emptyList())
}
