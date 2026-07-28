package com.baimsg.ui.toast

/**
 * Create by Baimsg on 2024/11/5
 *
 * Toast 消失定时器的暂停策略.
 *
 */
public enum class ToastDismissPause {
    /**
     * 永不暂停解除计时器.
     */
    Never,

    /**
     * 当 Toast 不再位于 Toast 堆栈的最前面时，暂停关闭计时器.
     */
    OnNotFront,

    /**
     * 当 Toast 从可见 Toast 堆栈中移出时，暂停关闭计时器.
     */
    OnInvisible,
}