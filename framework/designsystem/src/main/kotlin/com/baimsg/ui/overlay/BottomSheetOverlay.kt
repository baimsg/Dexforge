package com.baimsg.ui.overlay

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.SheetValue
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.unit.Dp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import kotlinx.coroutines.launch

/**
 * 使用 Material [ModalBottomSheet] 承载 [content] 的 overlay 实现
 *
 * 这个 overlay 遵循 Circuit x 的 request/result 模型：[OverlayHost.show] 会在 sheet 显示期间
 * 挂起，并且只在 sheet 到达 [SheetValue.Hidden] 后才恢复并返回 [Result]这样可以避免隐藏动画
 * 尚未结束时就把结果返回给调用方
 *
 * 完成流程会刻意收敛到单一路径：
 * - 内容通过 [OverlayNavigator.finish] 提交结果
 * - 当允许 dismiss 时，系统返回或点击外部区域会调用 [onDismiss]
 * - 结果先保存为 `pendingResult`，随后启动
 *   [sheetState.hide][androidx.compose.material3.SheetState.hide]，最后由 hidden 状态收集器调用
 *   真正的 overlay navigator
 *
 * 如果 [onDismiss] 为 `null`，sheet 无法通过外部点击或返回手势关闭，只能由 [content] 主动结束
 * 如果语义上就是不可关闭 sheet，优先使用 [NonDismissibleBottomSheetOverlay] 表达意图
 *
 * @param model 传递给 [content] 的状态对象
 * @param onDismiss 外部点击和系统返回使用的结果工厂`null` 表示除 [content] 外不可 dismiss
 * @param tonalElevation 传递给 [ModalBottomSheet] 的 tonal elevation
 * @param scrimColor 蒙层颜色；[Color.Unspecified] 表示使用 Material 默认值
 * @param containerColor sheet 容器颜色；[Color.Unspecified] 表示使用 Material 默认值
 * @param contentColor sheet 内容颜色；[Color.Unspecified] 会根据 [containerColor] 推导
 * @param skipPartiallyExpanded 是否跳过半展开状态
 * @param dragHandle 可选的拖拽手柄内容
 * @param properties [ModalBottomSheet] 的平台/window 属性
 * @param contentWindowInsets sheet 内容消费的窗口 insets
 * @param content sheet 内容调用传入的 [OverlayNavigator] 以 [Result] 结束 overlay
 */
@OptIn(ExperimentalMaterial3Api::class)
public class BottomSheetOverlay<Model : Any, Result : Any>(
    private val model: Model,
    private val onDismiss: (() -> Result)?,
    private val tonalElevation: Dp = BottomSheetDefaults.Elevation,
    private val scrimColor: Color = Color.Unspecified,
    private val containerColor: Color = Color.Unspecified,
    private val contentColor: Color = Color.Unspecified,
    private val skipPartiallyExpanded: Boolean = false,
    private val dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    private val properties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
    private val contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    private val content: @Composable (Model, OverlayNavigator<Result>) -> Unit,
) : Overlay<Result> {

    @Composable
    override fun Content(navigator: OverlayNavigator<Result>) {
        var hasShown by remember { mutableStateOf(false) }
        var hasFinished by remember { mutableStateOf(false) }
        var pendingResult by remember { mutableStateOf<Result?>(null) }
        val sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = skipPartiallyExpanded,
            confirmValueChange = { newValue ->
                if (hasShown && newValue == SheetValue.Hidden) {
                    onDismiss != null
                } else {
                    true
                }
            },
        )
        val coroutineScope = rememberCoroutineScope()

        if (sheetState.isVisible && onDismiss != null) {
            NavigationBackHandler(
                state = rememberNavigationEventState(NavigationEventInfo.None),
                isBackEnabled = true,
            ) {
                coroutineScope.launch {
                    if (!hasFinished) {
                        pendingResult = onDismiss.invoke()
                        sheetState.hide()
                    }
                }
            }
        }

        ModalBottomSheet(
            dragHandle = dragHandle,
            tonalElevation = tonalElevation,
            scrimColor = if (scrimColor.isSpecified) scrimColor else BottomSheetDefaults.ScrimColor,
            containerColor = if (containerColor.isSpecified) containerColor else BottomSheetDefaults.ContainerColor,
            contentColor = if (contentColor.isSpecified) {
                contentColor
            } else {
                contentColorFor(
                    if (containerColor.isSpecified) {
                        containerColor
                    } else {
                        BottomSheetDefaults.ContainerColor
                    }
                )
            },
            sheetState = sheetState,
            properties = properties,
            contentWindowInsets = contentWindowInsets,
            onDismissRequest = {
                val dismissResult = checkNotNull(onDismiss) {
                    "onDismiss must be provided when this bottom sheet can be dismissed."
                }
                coroutineScope.launch {
                    if (!hasFinished) {
                        pendingResult = dismissResult.invoke()
                        sheetState.hide()
                    }
                }
            },
            content = {
                content(model) { result ->
                    coroutineScope.launch {
                        if (!hasFinished) {
                            pendingResult = result
                            sheetState.hide()
                        }
                    }
                }
            })

        LaunchedEffect(model, onDismiss) {
            snapshotFlow { sheetState.currentValue }
                .collect { newValue ->
                    if (hasShown && newValue == SheetValue.Hidden && !hasFinished) {
                        hasFinished = true
                        val result = pendingResult
                            ?: onDismiss?.invoke()
                            ?: error("BottomSheetOverlay finished without a result.")
                        navigator.finish(result)
                    }
                }
        }
        LaunchedEffect(model, onDismiss) {
            hasShown = true
            sheetState.show()
        }

    }

}

/**
 * [BottomSheetOverlay] 的不可 dismiss 变体
 *
 * 这个类会以 `onDismiss = null` 委托给 [BottomSheetOverlay]，并默认关闭系统返回 dismiss
 * 内容必须主动调用 [OverlayNavigator.finish] 才能关闭 sheet
 *
 * 适用于必须完成的选择、阻塞式进度 sheet，或外部点击/返回会让调用方拿不到有效 [Result] 的流程
 */
@OptIn(ExperimentalMaterial3Api::class)
public class NonDismissibleBottomSheetOverlay<Model : Any, Result : Any>(
    private val model: Model,
    private val tonalElevation: Dp = BottomSheetDefaults.Elevation,
    private val scrimColor: Color = Color.Unspecified,
    private val containerColor: Color = Color.Unspecified,
    private val contentColor: Color = Color.Unspecified,
    private val skipPartiallyExpanded: Boolean = false,
    private val dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    private val properties: ModalBottomSheetProperties = ModalBottomSheetProperties(
        shouldDismissOnBackPress = false,
    ),
    private val contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    private val content: @Composable (Model, OverlayNavigator<Result>) -> Unit,
) : Overlay<Result> by BottomSheetOverlay(
    model = model,
    onDismiss = null,
    tonalElevation = tonalElevation,
    scrimColor = scrimColor,
    containerColor = containerColor,
    contentColor = contentColor,
    skipPartiallyExpanded = skipPartiallyExpanded,
    dragHandle = dragHandle,
    properties = properties,
    contentWindowInsets = contentWindowInsets,
    content = content,
)

/**
 * 通过 [OverlayHost] 显示 `Unit` 结果 bottom sheet 的便捷 API
 *
 * 返回的挂起调用只会在 sheet 隐藏完成后结束该 sheet 仍允许通过外部点击或返回键关闭，并在这种
 * 情况下返回 [Unit]
 *
 * @param tonalElevation 传递给 [ModalBottomSheet] 的 tonal elevation
 * @param scrimColor 蒙层颜色；[Color.Unspecified] 表示使用 Material 默认值
 * @param containerColor sheet 容器颜色；[Color.Unspecified] 表示使用 Material 默认值
 * @param contentColor sheet 内容颜色；[Color.Unspecified] 会根据 [containerColor] 推导
 * @param skipPartiallyExpanded 是否跳过半展开状态
 * @param dragHandle 可选的拖拽手柄内容
 * @param properties [ModalBottomSheet] 的平台/window 属性
 * @param contentWindowInsets sheet 内容消费的窗口 insets
 * @param content sheet 内容调用 [OverlayNavigator.finish] 可主动关闭
 */
public suspend fun OverlayHost.showInBottomSheet(
    tonalElevation: Dp = BottomSheetDefaults.Elevation,
    scrimColor: Color = Color.Unspecified,
    containerColor: Color = Color.Unspecified,
    contentColor: Color = Color.Unspecified,
    skipPartiallyExpanded: Boolean = false,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    properties: ModalBottomSheetProperties = ModalBottomSheetProperties(),
    contentWindowInsets: @Composable () -> WindowInsets = { BottomSheetDefaults.modalWindowInsets },
    content: @Composable (OverlayNavigator<Unit>) -> Unit,
): Unit = show(
    BottomSheetOverlay(
        model = Unit,
        tonalElevation = tonalElevation,
        scrimColor = scrimColor,
        containerColor = containerColor,
        contentColor = contentColor,
        dragHandle = dragHandle,
        skipPartiallyExpanded = skipPartiallyExpanded,
        properties = properties,
        contentWindowInsets = contentWindowInsets,
        onDismiss = {},
    ) { _, navigator ->
        content(navigator)
    },
)
