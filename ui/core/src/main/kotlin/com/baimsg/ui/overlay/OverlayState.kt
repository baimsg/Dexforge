package com.baimsg.ui.overlay

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf

/** 
 * [ProvidableCompositionLocal] 用于在组合树中暴露当前的 [OverlayState] 
 * 默认值为 [OverlayState.UNAVAILABLE]
 */
public val LocalOverlayState: ProvidableCompositionLocal<OverlayState> = compositionLocalOf {
    OverlayState.UNAVAILABLE
}

/** 
 * 表示 [OverlayHost] 的当前生命周期状态
 * 
 * 用于协调主内容与覆盖层之间的动画或交互
 */
public enum class OverlayState {
    /** 
     * 表示覆盖层系统不可用
     * 这通常意味着在组合树的上层没有找到 [ContentWithOverlays]
     */
    UNAVAILABLE,

    /** 
     * 表示覆盖层系统可用，但当前没有任何覆盖层正在显示
     * 主内容应处于完全可见状态
     */
    HIDDEN,

    /** 
     * 表示当前正在显示一个或多个覆盖层
     * 主内容可能会根据此状态执行淡出、缩放或其它协同转场动画
     */
    SHOWING,
}