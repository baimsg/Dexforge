package com.baimsg.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation3.runtime.NavEntryDecorator
import com.baimsg.ui.overlay.ContentWithOverlays

/**
 * 为单个 NavEntry 提供独立的 overlay host
 *
 * 与 Circuit 原始“根级 overlay host”不同，本项目的 pane 布局由 shell/pane 模块统一
 * 持有，业务 entry 不能自由决定 overlay 的物理边界如果 overlay host 放在根部，
 * 横屏双栏/三栏时 Secondary 内触发的弹层会覆盖 Primary，破坏 pane 内聚性
 *
 * 因此 overlay host 放在 NavEntry decorator 中：
 *
 * - 普通 single scene：overlay 覆盖当前页面 entry
 * - pane scene：entry 被 pane layout 裁剪在自己的 pane 内，overlay 也跟着限制在该 pane 内
 * - shared element navigation scope 不在这里处理，避免 overlay 边界和页面转场职责耦合
 */
@Composable
public fun <T : Any> rememberEntryOverlayNavEntryDecorator(): NavEntryDecorator<T> {
    return remember {
        EntryOverlayNavEntryDecorator()
    }
}

/**
 * Entry 级 overlay decorator 的具体实现
 *
 * 它只负责把 [ContentWithOverlays] 包在 entry 内容外层，不修改 entry metadata、不参与
 * Nav3 scene 选择，也不注册共享元素动画作用域
 */
public class EntryOverlayNavEntryDecorator<T : Any> : NavEntryDecorator<T>(
    onPop = {},
    decorate = { entry ->
        ContentWithOverlays {
            entry.Content()
        }
    },
)
