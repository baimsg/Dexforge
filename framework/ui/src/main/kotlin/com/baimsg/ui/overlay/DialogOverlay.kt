package com.baimsg.ui.overlay

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import com.baimsg.ui.composable.AnimateDialog
import kotlinx.coroutines.launch

/**
 * [DialogOverlay] 是 [Overlay] 的一个实现，它在对话框中显示内容
 * 它使用 [AnimateDialog] 来提供带动画效果的模态对话框
 *
 * @param Model 传递给内容的可组合项的模型类型
 * @param Result 覆盖层完成时返回的结果类型
 * @property model 要传递给 [content] 的数据模型
 * @property onDismiss 当对话框被取消（例如点击外部或按下返回键）时调用的回调，返回默认结果
 * @property content 用于渲染对话框内容的可组合函数
 */
public class DialogOverlay<Model : Any, Result : Any>(
    private val model: Model,
    private val onDismiss: () -> Result,
    private val content: @Composable (Model, OverlayNavigator<Result>) -> Unit,
) : Overlay<Result> {
    
    /**
     * 渲染对话框的内容
     *
     * @param navigator 用于向 [OverlayHost] 发送结果并关闭对话框的导航器
     */
    @Composable
    override fun Content(navigator: OverlayNavigator<Result>) {
        val coroutineScope = rememberCoroutineScope()
        AnimateDialog(
            showDialog = true,
            onDismissRequest = { navigator.finish(onDismiss()) }
        ) {
            // 渲染实际内容
            content(model) { result ->
                // 当内容发出结果时，结束导航
                coroutineScope.launch {
                    navigator.finish(result)
                }
            }
        }
    }
}

/**
 * 在对话框中显示内容
 * 这是一个便捷函数，它创建一个 [DialogOverlay] 并通过 [OverlayHost] 显示
 *
 * @param content 要在对话框中显示的 UI 内容
 */
public suspend fun OverlayHost.showInDialog(
    content: @Composable (OverlayNavigator<Unit>) -> Unit,
): Unit = show(
    DialogOverlay(model = Unit, onDismiss = {}) { _, navigator ->
        content(navigator)
    }
)