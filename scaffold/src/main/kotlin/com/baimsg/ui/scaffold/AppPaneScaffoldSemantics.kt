package com.baimsg.scaffold

import com.baimsg.ui.pane.layout.AppPane
import com.baimsg.ui.pane.navigation3.canAnimateSecondaryStickyElement
import com.baimsg.ui.pane.navigation3.canAnimatePaneTransition

/**
 * 当前 pane 是否可以作为“主内容或当前焦点内容”参与 UI 决策
 *
 * 许多页面组件只希望在列表端或当前活跃详情端显示操作按钮、共享元素端点或标题装饰
 * 该扩展把这类判断收敛到 scaffold state，避免业务页面重复比较 pane 和 active 状态
 */
public val AppPaneScaffoldState.isPrimaryOrActive: Boolean
    get() = pane == AppPane.Primary || isActive

/**
 * 当前 pane 内容是否应该执行完整 pane 转场
 *
 * 该值会综合 Same/Change/Pop/Swap 等 adaptation 语义，避免内容没有变化时仍触发进入退出动画，
 * 也避免 predictive back 底层目标 pane 重复播放动画
 */
public val AppPaneScaffoldState.canAnimatePaneTransition: Boolean
    get() = adaptations.canAnimatePaneTransition(
        pane = pane,
        isActive = isActive,
        inPredictiveBack = isInPredictiveBack,
    )

/**
 * Secondary pane 中 sticky shared element 是否允许参与 bounds 追踪
 *
 * 典型场景是列表图标和详情图标共存：只有从 Primary 交换到 Secondary 的稳定状态才允许
 * Secondary 端点追踪，否则拖拽返回时容易产生错误匹配
 */
public val AppPaneScaffoldState.canAnimateSecondaryStickyElement: Boolean
    get() = adaptations.canAnimateSecondaryStickyElement(
        inPredictiveBack = isInPredictiveBack,
    )

/**
 * Primary pane 中 sticky shared element 是否允许参与 bounds 追踪
 *
 * predictive back 期间只有活跃 pane 继续追踪，非活跃 Primary 会保持静态，避免和即将露出的
 * 返回目标抢占 shared element 匹配
 */
public val AppPaneScaffoldState.canAnimatePrimaryStickyElement: Boolean
    get() = !isInPredictiveBack || isActive
