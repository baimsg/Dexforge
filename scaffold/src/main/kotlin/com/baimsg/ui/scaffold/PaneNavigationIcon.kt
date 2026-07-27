package com.baimsg.scaffold

import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.baimsg.common.strings.CommonStrings
import com.baimsg.ui.icon.DebuggingIcons
import com.baimsg.ui.theme.DexforgeTheme

/**
 * pane 顶栏使用的基础返回/关闭图标按钮
 *
 * [showCloseButton] 为 true 时显示关闭图标，适合多窗格详情页；否则显示返回图标，适合普通
 * 单页或层级返回该组件使用标准 [IconButton]，通常放在普通 TopAppBar 的 navigationIcon
 * 插槽中
 *
 * @param showCloseButton 是否显示关闭语义
 * @param onNavigateUp 点击后的导航回调
 */
@Composable
public fun AppPaneNavigationIcon(
    showCloseButton: Boolean,
    onNavigateUp: () -> Unit,
) {
    IconButton(onClick = onNavigateUp) {
        Icon(
            imageVector = if (showCloseButton) DebuggingIcons.Clear else DebuggingIcons.ArrowBack,
            contentDescription =
                if (showCloseButton) CommonStrings.Cancel.asString() else CommonStrings.Back.asString(),
        )
    }
}

/**
 * 带半透明背景的 pane 返回/关闭按钮
 *
 * 与 [AppPaneNavigationIcon] 相比，该组件使用 [FilledTonalIconButton] 和固定 36dp 尺寸，
 * 更适合叠加在图片、详情头图或自定义 toolbar 上图标语义仍由 [showCloseButton] 决定
 *
 * @param showCloseButton 是否显示关闭语义
 * @param onNavigateUp 点击后的导航回调
 * @param modifier 外层修饰符
 */
@Composable
public fun AppPaneUpButton(
    showCloseButton: Boolean,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalIconButton(
        onClick = onNavigateUp,
        modifier = modifier.size(36.dp),
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = DexforgeTheme.colorScheme.background1.copy(alpha = 0.4f),
            contentColor = DexforgeTheme.colorScheme.text,
        ),
    ) {
        Icon(
            imageVector = if (showCloseButton) DebuggingIcons.Clear else DebuggingIcons.ArrowBack,
            contentDescription =
                if (showCloseButton) CommonStrings.Cancel.asString() else CommonStrings.Back.asString(),
        )
    }
}
